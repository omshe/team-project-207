package data_access;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import entity.RunSummary;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import use_case.save_run_card.RunCardException;
import use_case.save_run_card.RunCardRenderer;

/**
 * Renders run cards with the DevMiniTools HTML-to-image API (https://tool.pagee.io.vn/api-docs),
 * which needs no account or key. One render takes three steps:
 *
 * <ol>
 *   <li>POST the card page as JSON. The answer is a queued job and the address of its status.
 *   <li>GET the status, waiting between checks, until the job is completed. The completed
 *       status gives the address of the image.
 *   <li>GET the image once. The answer is the PNG.
 * </ol>
 *
 * <p>The whole render must finish within the deadline in {@link RenderJobLimits}, checking the
 * job at most its poll limit of times. Each request, until the last byte of its answer has
 * arrived, may take at most the per-request timeout or the time left before the deadline,
 * whichever is shorter; a request that runs out of time is cancelled. So an answer whose body
 * stalls never holds up the render past its limits.
 *
 * <p>The card is never submitted twice in one call: a submission that timed out may still have
 * created a job. If a call runs out of time, loses the connection or is interrupted after the
 * service accepted the job, the next call for the same run and background goes back to that job
 * instead of submitting a new one. Any other failure forgets the job, so the next call submits
 * afresh.
 *
 * <p>Status and image addresses are followed only on the same origin (scheme, host and port)
 * as the submission endpoint. An image only counts as a card if it is HTTP 200, says it is
 * {@code image/png}, and is a whole PNG of exactly 1200 x 630 pixels whose image data decodes
 * ({@link RunCardPng}). Anything else fails the render, so it is never saved or kept.
 *
 * <p>Calls must not overlap. The Save Run Card use case runs one save at a time.
 */
public class DevMiniToolsRunCardRenderer implements RunCardRenderer {
    /** DevMiniTools' endpoint that queues an HTML-to-image job. */
    public static final String ENDPOINT = "https://tool.pagee.io.vn/api/html-to-image";

    private static final String JSON = "application/json";
    private static final String PNG = "image/png";
    private static final int HTTP_OK = 200;
    private static final int HTTP_NOT_FOUND = 404;
    private static final int HTTP_GONE = 410;
    private static final int HTTP_TOO_MANY_REQUESTS = 429;
    private static final int HTTP_SERVICE_UNAVAILABLE = 503;
    private static final int HTTPS_PORT = 443;
    private static final int HTTP_PORT = 80;
    private static final int DIAGNOSTIC_CHARS = 200;

    // Job states. Only "processing" and "completed" have been seen from the service; the other
    // spellings are common ones, recognised so that a renamed state is not mistaken for junk.
    private static final String COMPLETED = "completed";
    private static final String EXPIRED = "expired";
    private static final Set<String> PENDING = Set.of("queued", "pending", "processing",
            "running", "waiting", "in_progress", "started");
    private static final Set<String> FAILED = Set.of("failed", "failure", "error", "errored",
            "cancelled", "canceled");

    private static final String BUSY = "The image service is busy right now.";
    private static final String UNREACHABLE = "The image service could not be reached.";
    private static final String TOO_SLOW_TO_ANSWER = "The image service took too long to answer.";
    private static final String UNREADABLE =
            "The image service sent back a reply the game could not read.";
    private static final String REFUSED = "The image service refused the card.";
    private static final String NOT_RENDERED = "The image service could not render the card.";
    private static final String JOB_EXPIRED = "The image service no longer has the card's job.";
    private static final String UNEXPECTED_STATE =
            "The image service reported a job state the game does not recognise.";
    private static final String TOO_SLOW_TO_RENDER = "The card took too long to render.";
    private static final String NOT_DOWNLOADED = "The finished card could not be downloaded.";
    private static final String NOT_PNG = "The image service did not send back a PNG image.";
    private static final String UNUSABLE = "The image service sent back an unusable image.";
    private static final String WRONG_ADDRESS =
            "The image service pointed to an address outside the service.";
    private static final String CANCELLED = "Generating the card was cancelled.";

    private final HttpClient client;
    private final URI endpoint;
    private final RenderJobLimits limits;
    private final Ticker ticker;
    // The accepted job of the last call that ran out of time, and what it renders. Only set
    // while a later call for the same run and background may go back to it.
    private Job pendingJob;
    private RunSummary pendingSummary;
    private byte[] pendingBackground;

    /**
     * Creates the renderer.
     *
     * @param client   sends the requests; should have a connect timeout set and must not
     *                 follow redirects; must not be null
     * @param endpoint where to submit cards, normally {@link #ENDPOINT}; must not be null
     * @param limits   how long a render may take and how often its job is checked; must not
     *                 be null
     */
    public DevMiniToolsRunCardRenderer(HttpClient client, URI endpoint, RenderJobLimits limits) {
        this(client, endpoint, limits, new SystemTicker());
    }

    /**
     * Creates the renderer with its own clock, so tests can poll without waiting.
     *
     * @param client   sends the requests; must not be null
     * @param endpoint where to submit cards; must not be null
     * @param limits   how long a render may take and how often its job is checked; must not
     *                 be null
     * @param ticker   tells the time and waits between checks; must not be null
     */
    DevMiniToolsRunCardRenderer(HttpClient client, URI endpoint, RenderJobLimits limits,
                                Ticker ticker) {
        this.client = client;
        this.endpoint = endpoint;
        this.limits = limits;
        this.ticker = ticker;
    }

    @Override
    public byte[] render(RunSummary summary, byte[] backgroundJpeg) throws RunCardException {
        long deadline = ticker.nanoTime() + limits.getDeadline().toNanos();
        if (!hasPendingJobFor(summary, backgroundJpeg)) {
            forgetPendingJob();
            Job submitted = submit(summary, backgroundJpeg, deadline);
            pendingJob = submitted;
            pendingSummary = summary;
            pendingBackground = Arrays.copyOf(backgroundJpeg, backgroundJpeg.length);
        }
        try {
            byte[] png = download(awaitCompletion(pendingJob, deadline), deadline);
            forgetPendingJob();
            return png;
        } catch (StillPending failure) {
            throw failure;
        } catch (RunCardException failure) {
            forgetPendingJob();
            throw failure;
        }
    }

    private boolean hasPendingJobFor(RunSummary summary, byte[] backgroundJpeg) {
        return pendingJob != null && pendingSummary == summary
                && Arrays.equals(pendingBackground, backgroundJpeg);
    }

    private void forgetPendingJob() {
        pendingJob = null;
        pendingSummary = null;
        pendingBackground = null;
    }

    /** Step 1: submits the card page and returns the job the service queued for it. */
    private Job submit(RunSummary summary, byte[] backgroundJpeg, long deadline)
            throws RunCardException {
        JsonObject body = new JsonObject();
        body.addProperty("html", RunCardHtml.build(summary, backgroundJpeg));
        body.addProperty("type", "png");
        body.addProperty("width", RunCardHtml.WIDTH);
        body.addProperty("height", RunCardHtml.HEIGHT);
        HttpRequest request = HttpRequest.newBuilder(endpoint)
                .header("Content-Type", JSON)
                .header("Accept", JSON)
                .POST(HttpRequest.BodyPublishers.ofString(body.toString(),
                        StandardCharsets.UTF_8))
                .build();
        HttpResponse<byte[]> response;
        try {
            response = send(request, requestTimeout(deadline));
        } catch (HttpTimeoutException error) {
            throw new RunCardException(TOO_SLOW_TO_ANSWER, error);
        } catch (IOException error) {
            throw new RunCardException(UNREACHABLE, error);
        }
        int status = response.statusCode();
        if (status == HTTP_TOO_MANY_REQUESTS || status == HTTP_SERVICE_UNAVAILABLE) {
            throw new RunCardException(BUSY, diagnostic("Submitting", response));
        }
        if (status != HTTP_OK) {
            throw new RunCardException("The image service answered with error " + status + ".",
                    diagnostic("Submitting", response));
        }
        JsonObject reply = parse(response, "Submitting");
        if (!succeeded(reply)) {
            throw new RunCardException(REFUSED, diagnostic("Submitting", response));
        }
        String jobId = text(reply, "job_id");
        if (jobId == null) {
            throw new RunCardException(UNREADABLE, diagnostic("Submitting", response));
        }
        return new Job(jobId, address(reply, "status_url", "status_path", response));
    }

    /** Step 2: checks the job until it is completed and returns the image's address. */
    private URI awaitCompletion(Job job, long deadline) throws RunCardException {
        Duration wait = Duration.ZERO;
        IOException lastProblem = null;
        for (int poll = 0; poll < limits.getMaxPolls(); poll++) {
            pause(wait, deadline, lastProblem);
            wait = limits.getPollInterval();
            HttpResponse<byte[]> response;
            try {
                response = send(get(job.status, JSON), requestTimeout(deadline));
            } catch (IOException error) {
                // The job still exists, so a lost or slow check is simply made again.
                lastProblem = error;
                continue;
            }
            int status = response.statusCode();
            if (status == HTTP_TOO_MANY_REQUESTS || status == HTTP_SERVICE_UNAVAILABLE) {
                wait = longerOf(wait, retryAfter(response));
                lastProblem = diagnostic("Checking the job", response);
                continue;
            }
            if (status == HTTP_NOT_FOUND || status == HTTP_GONE) {
                throw new RunCardException(JOB_EXPIRED, diagnostic("Checking the job", response));
            }
            if (status != HTTP_OK) {
                throw new RunCardException("The image service answered with error " + status
                        + ".", diagnostic("Checking the job", response));
            }
            JsonObject reply = parse(response, "Checking the job");
            String state = text(reply, "status");
            String replyJob = text(reply, "job_id");
            if (!succeeded(reply) || FAILED.contains(lowerCase(state))) {
                throw new RunCardException(NOT_RENDERED, diagnostic("Checking the job", response));
            }
            if (replyJob != null && !replyJob.equals(job.id)) {
                throw new RunCardException(UNREADABLE, diagnostic("Checking the job", response));
            }
            if (COMPLETED.equals(lowerCase(state))) {
                return address(reply, "download_url", "download_path", response);
            }
            if (EXPIRED.equals(lowerCase(state))) {
                throw new RunCardException(JOB_EXPIRED, diagnostic("Checking the job", response));
            }
            if (!PENDING.contains(lowerCase(state))) {
                throw new RunCardException(UNEXPECTED_STATE,
                        diagnostic("Checking the job", response));
            }
            wait = longerOf(wait, retryAfter(response));
        }
        throw new StillPending(TOO_SLOW_TO_RENDER, lastProblem);
    }

    /** Step 3: downloads the finished image and checks that it is a whole run card. */
    private byte[] download(URI address, long deadline) throws RunCardException {
        HttpResponse<byte[]> response;
        try {
            response = send(get(address, PNG), requestTimeout(deadline));
        } catch (IOException error) {
            throw new StillPending(NOT_DOWNLOADED, error);
        }
        if (response.statusCode() != HTTP_OK) {
            throw new RunCardException(NOT_DOWNLOADED, diagnostic("Downloading", response));
        }
        String type = response.headers().firstValue("Content-Type").orElse("");
        if (!type.toLowerCase(Locale.ROOT).startsWith(PNG)) {
            throw new RunCardException(NOT_PNG, diagnostic("Downloading", response));
        }
        byte[] png = response.body();
        if (!RunCardPng.isUsable(png, RunCardHtml.WIDTH, RunCardHtml.HEIGHT)) {
            throw new RunCardException(UNUSABLE, new IOException("Downloaded "
                    + png.length + " bytes that are not a decodable 1200 x 630 PNG"));
        }
        return png;
    }

    private static HttpRequest get(URI address, String accept) {
        return HttpRequest.newBuilder(address)
                .header("Accept", accept)
                .GET()
                .build();
    }

    /**
     * Sends a request and waits for its whole answer, body included, for at most the given
     * time. {@link HttpRequest#timeout} would only cover the wait for the answer's headers, so
     * the limit is enforced here instead, and a request that runs out of time is cancelled.
     *
     * @throws HttpTimeoutException if the whole answer has not arrived in time
     * @throws IOException          if the request could not be sent or its answer not read
     * @throws StillPending         if the thread is interrupted while waiting
     */
    private HttpResponse<byte[]> send(HttpRequest request, Duration limit)
            throws IOException, StillPending {
        CompletableFuture<HttpResponse<byte[]>> exchange =
                client.sendAsync(request, HttpResponse.BodyHandlers.ofByteArray());
        try {
            return exchange.get(limit.toNanos(), TimeUnit.NANOSECONDS);
        } catch (TimeoutException error) {
            exchange.cancel(true);
            throw new HttpTimeoutException("No complete answer from " + request.uri()
                    + " within " + limit.toMillis() + " ms");
        } catch (ExecutionException error) {
            throw new IOException("Requesting " + request.uri() + " failed", error.getCause());
        } catch (InterruptedException error) {
            exchange.cancel(true);
            Thread.currentThread().interrupt();
            throw new StillPending(CANCELLED, error);
        }
    }

    /** Waits before the next check, unless that would pass the deadline. */
    private void pause(Duration wait, long deadline, IOException lastProblem)
            throws StillPending {
        if (ticker.nanoTime() + wait.toNanos() >= deadline) {
            throw new StillPending(TOO_SLOW_TO_RENDER, lastProblem);
        }
        if (wait.isZero()) {
            return;
        }
        try {
            ticker.sleep(wait);
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw new StillPending(CANCELLED, error);
        }
    }

    /** The per-request time limit, shortened so no request outlives the render's deadline. */
    private Duration requestTimeout(long deadline) throws StillPending {
        long remaining = deadline - ticker.nanoTime();
        if (remaining <= 0) {
            throw new StillPending(TOO_SLOW_TO_RENDER, null);
        }
        Duration timeout = limits.getRequestTimeout();
        if (timeout.toNanos() > remaining) {
            return Duration.ofNanos(remaining);
        }
        return timeout;
    }

    /**
     * Reads the address in {@code urlField}, or failing that the path in {@code pathField}
     * resolved against the endpoint, and checks that it stays on the service's origin.
     */
    private URI address(JsonObject reply, String urlField, String pathField,
                        HttpResponse<byte[]> response) throws RunCardException {
        String url = text(reply, urlField);
        String path = text(reply, pathField);
        URI address;
        try {
            if (url != null) {
                address = new URI(url);
            } else if (path != null && path.startsWith("/")) {
                address = endpoint.resolve(new URI(path));
            } else {
                throw new RunCardException(UNREADABLE, diagnostic("Reading", response));
            }
        } catch (URISyntaxException error) {
            throw new RunCardException(UNREADABLE, error);
        }
        if (!sameOrigin(address, endpoint)) {
            throw new RunCardException(WRONG_ADDRESS,
                    new IOException("Refused to follow " + address));
        }
        return address;
    }

    private static boolean sameOrigin(URI address, URI origin) {
        return address.isAbsolute() && address.getHost() != null
                && address.getScheme().equalsIgnoreCase(origin.getScheme())
                && address.getHost().equalsIgnoreCase(origin.getHost())
                && port(address) == port(origin);
    }

    private static int port(URI address) {
        if (address.getPort() != -1) {
            return address.getPort();
        }
        if ("https".equalsIgnoreCase(address.getScheme())) {
            return HTTPS_PORT;
        }
        return HTTP_PORT;
    }

    private static JsonObject parse(HttpResponse<byte[]> response, String step)
            throws RunCardException {
        try {
            JsonElement reply = JsonParser.parseString(
                    new String(response.body(), StandardCharsets.UTF_8));
            if (reply.isJsonObject()) {
                return reply.getAsJsonObject();
            }
        } catch (JsonParseException error) {
            throw new RunCardException(UNREADABLE, diagnostic(step, response));
        }
        throw new RunCardException(UNREADABLE, diagnostic(step, response));
    }

    /** Returns whether the reply says {@code "success": true}. */
    private static boolean succeeded(JsonObject reply) {
        JsonElement success = reply.get("success");
        return success != null && success.isJsonPrimitive()
                && success.getAsJsonPrimitive().isBoolean() && success.getAsBoolean();
    }

    /** Returns a field's text, or {@code null} if it is missing, not a string, or blank. */
    private static String text(JsonObject reply, String field) {
        JsonElement value = reply.get(field);
        if (value == null || !value.isJsonPrimitive()
                || !value.getAsJsonPrimitive().isString()) {
            return null;
        }
        String text = value.getAsString();
        if (text.isBlank()) {
            return null;
        }
        return text;
    }

    private static String lowerCase(String text) {
        if (text == null) {
            return "";
        }
        return text.toLowerCase(Locale.ROOT);
    }

    /** Reads a Retry-After header given in seconds; zero if there is none or it is a date. */
    private static Duration retryAfter(HttpResponse<byte[]> response) {
        String value = response.headers().firstValue("Retry-After").orElse("").trim();
        try {
            return Duration.ofSeconds(Math.max(0, Long.parseLong(value)));
        } catch (NumberFormatException error) {
            return Duration.ZERO;
        }
    }

    private static Duration longerOf(Duration first, Duration second) {
        if (second.compareTo(first) > 0) {
            return second;
        }
        return first;
    }

    /**
     * Describes a response for developers, as the cause of a player-facing error: the step,
     * the HTTP status and the start of the body. The service's replies are short JSON, never
     * the card page that was sent.
     */
    private static IOException diagnostic(String step, HttpResponse<byte[]> response) {
        String body = new String(response.body(), StandardCharsets.UTF_8);
        if (body.length() > DIAGNOSTIC_CHARS) {
            body = body.substring(0, DIAGNOSTIC_CHARS) + "...";
        }
        return new IOException(step + " " + response.uri() + " answered HTTP "
                + response.statusCode() + ": " + body);
    }

    /** Tells the time and waits. Replaced in tests, so polling needs no real waiting. */
    interface Ticker {
        /**
         * Returns the current time, for measuring how long a render has taken.
         *
         * @return nanoseconds since an arbitrary fixed origin
         */
        long nanoTime();

        /**
         * Waits for the given time.
         *
         * @param duration how long to wait; positive
         * @throws InterruptedException if the thread is interrupted while waiting
         */
        void sleep(Duration duration) throws InterruptedException;
    }

    /** The real clock. */
    private static final class SystemTicker implements Ticker {
        @Override
        public long nanoTime() {
            return System.nanoTime();
        }

        @Override
        public void sleep(Duration duration) throws InterruptedException {
            Thread.sleep(duration.toMillis());
        }
    }

    /** A job the service accepted: its ID and where to check on it. */
    private static final class Job {
        private final String id;
        private final URI status;

        private Job(String id, URI status) {
            this.id = id;
            this.status = status;
        }
    }

    /**
     * A failure that leaves the service's job usable (time ran out, the connection was lost,
     * or the render was interrupted), so the next call for the same card goes back to it.
     */
    private static final class StillPending extends RunCardException {
        private static final long serialVersionUID = 1L;

        private StillPending(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
