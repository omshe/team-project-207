package data_access;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import entity.RunSummary;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.save_run_card.RunCardException;

/**
 * Checks the DevMiniTools client against a scripted local server and a fake clock: no real
 * network is used and polling never really waits.
 */
class DevMiniToolsRunCardRendererTest {
    private static final RunSummary SUMMARY = new RunSummary(27, 5, Duration.ofSeconds(222));
    private static final byte[] BACKGROUND = {(byte) 0xFF, (byte) 0xD8, 1, 2};
    private static final String SUBMIT_PATH = "/api/html-to-image";
    private static final String STATUS_PATH = "/api/job-status/";
    private static final String DOWNLOAD_PATH = "/api/download/";
    private static final String JOB = "JOB1";
    private static final String SUBMIT = "POST " + SUBMIT_PATH;
    private static final String CHECK = "GET " + STATUS_PATH + JOB;
    private static final String DOWNLOAD = "GET " + DOWNLOAD_PATH + "render_1.png";
    private static final Duration POLL = Duration.ofMillis(1500);
    private static final RenderJobLimits LIMITS = limits(Duration.ofSeconds(120), 60);
    // A request may take 300 ms, so a reply held back for 3 s is far past its limit.
    private static final RenderJobLimits QUICK = new RenderJobLimits(Duration.ofMillis(300),
            Duration.ofSeconds(120), POLL, 60);
    private static final long STALL_MILLIS = 3000;
    // Well under the stall, so a render that waited for the stalled body fails the check.
    private static final long GAVE_UP_WITHIN_MILLIS = 2000;

    private HttpServer server;
    private ExecutorService serverThreads;
    private final List<String> requests = Collections.synchronizedList(new ArrayList<>());
    private final List<String> submitBodies = Collections.synchronizedList(new ArrayList<>());
    private final Map<String, String> acceptHeaders = new ConcurrentHashMap<>();
    private final Map<String, String> contentTypes = new ConcurrentHashMap<>();
    private final Map<String, Deque<Reply>> replies = new ConcurrentHashMap<>();
    private final FakeTicker ticker = new FakeTicker();

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", this::answer);
        serverThreads = Executors.newCachedThreadPool();
        server.setExecutor(serverThreads);
        server.start();
    }

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
        serverThreads.shutdownNow();
    }

    @Test
    void endpointIsTheDevMiniToolsService() {
        assertEquals("https://tool.pagee.io.vn/api/html-to-image",
                DevMiniToolsRunCardRenderer.ENDPOINT);
    }

    @Test
    void submitsTheCardWaitsForItsJobAndDownloadsThePng() throws Exception {
        byte[] card = TestPng.card();
        script(SUBMIT_PATH, json(200, submitted(JOB)));
        script(STATUS_PATH, json(200, processing(JOB)), json(200, processing(JOB)),
                json(200, completed(JOB)));
        script(DOWNLOAD_PATH, new Reply(200, "image/png", card));

        byte[] result = renderer(LIMITS).render(SUMMARY, BACKGROUND);

        assertArrayEquals(card, result, "the card is the download, not the submission reply");
        assertEquals(List.of(SUBMIT, CHECK, CHECK, CHECK, DOWNLOAD), requests);
        assertEquals(List.of(POLL, POLL), ticker.sleeps);
        assertEquals("application/json", contentTypes.get(SUBMIT));
        assertEquals("application/json", acceptHeaders.get(SUBMIT));
        assertEquals("application/json", acceptHeaders.get(CHECK));
        assertEquals("image/png", acceptHeaders.get(DOWNLOAD));
    }

    @Test
    void submitsOnlyTheHtmlTypeAndSize() throws Exception {
        script(SUBMIT_PATH, json(200, submitted(JOB)));
        script(STATUS_PATH, json(200, completed(JOB)));
        script(DOWNLOAD_PATH, new Reply(200, "image/png", TestPng.card()));

        renderer(LIMITS).render(SUMMARY, BACKGROUND);

        JsonObject body = JsonParser.parseString(submitBodies.get(0)).getAsJsonObject();
        assertEquals(Set.of("html", "type", "width", "height"), body.keySet());
        assertEquals("png", body.get("type").getAsString());
        assertEquals(1200, body.get("width").getAsInt());
        assertEquals(630, body.get("height").getAsInt());
        String html = body.get("html").getAsString();
        assertTrue(html.contains("<h1>Score 770</h1>"));
        assertTrue(html.contains("src=\"data:image/jpeg;base64,/9gBAg==\""));
    }

    @Test
    void followsTheStatusPathWhenNoStatusUrlIsGiven() throws Exception {
        script(SUBMIT_PATH, json(200, "{\"success\":true,\"job_id\":\"" + JOB + "\","
                + "\"status_path\":\"" + STATUS_PATH + JOB + "\"}"));
        script(STATUS_PATH, json(200, "{\"success\":true,\"status\":\"completed\","
                + "\"download_path\":\"" + DOWNLOAD_PATH + "render_1.png\"}"));
        script(DOWNLOAD_PATH, new Reply(200, "image/png", TestPng.card()));

        renderer(LIMITS).render(SUMMARY, BACKGROUND);

        assertEquals(List.of(SUBMIT, CHECK, DOWNLOAD), requests);
    }

    @Test
    void busyServiceIsReportedWithoutPolling() throws Exception {
        script(SUBMIT_PATH, json(503, "{\"message\":\"busy\"}"));

        assertFails("The image service is busy right now.");
        assertEquals(List.of(SUBMIT), requests);
    }

    @Test
    void submissionErrorIsReported() throws Exception {
        script(SUBMIT_PATH, json(500, "oops"));

        assertFails("The image service answered with error 500.");
    }

    @Test
    void refusedSubmissionIsReported() throws Exception {
        script(SUBMIT_PATH, json(200, "{\"success\":false,\"message\":\"Invalid HTML\"}"));

        assertFails("The image service refused the card.");
        assertEquals(List.of(SUBMIT), requests);
    }

    @Test
    void unreadableSubmissionRepliesStopBeforePolling() throws Exception {
        List<String> unreadable = List.of("not json", "[]", "{\"success\":true}",
                "{\"success\":true,\"job_id\":\"" + JOB + "\"}",
                "{\"success\":true,\"job_id\":\" \",\"status_url\":\"" + url(STATUS_PATH + JOB)
                        + "\"}");
        for (String body : unreadable) {
            requests.clear();
            script(SUBMIT_PATH, json(200, body));

            assertFails("The image service sent back a reply the game could not read.");
            assertEquals(List.of(SUBMIT), requests, body);
        }
    }

    @Test
    void submissionReplyIsNeverTakenForTheCard() throws Exception {
        script(SUBMIT_PATH, new Reply(200, "image/png", TestPng.card()));

        assertFails("The image service sent back a reply the game could not read.");
        assertEquals(List.of(SUBMIT), requests);
    }

    @Test
    void statusOnAnotherOriginIsNeverFollowed() throws Exception {
        script(SUBMIT_PATH, json(200, "{\"success\":true,\"job_id\":\"" + JOB + "\","
                + "\"status_url\":\"https://elsewhere.example" + STATUS_PATH + JOB + "\"}"));

        assertFails("The image service pointed to an address outside the service.");
        assertEquals(List.of(SUBMIT), requests);
    }

    @Test
    void downloadOnAnotherOriginIsNeverFollowed() throws Exception {
        script(SUBMIT_PATH, json(200, submitted(JOB)));
        script(STATUS_PATH, json(200, "{\"success\":true,\"status\":\"completed\","
                + "\"download_url\":\"http://127.0.0.2:1" + DOWNLOAD_PATH + "x.png\"}"));

        assertFails("The image service pointed to an address outside the service.");
        assertEquals(List.of(SUBMIT, CHECK), requests);
    }

    @Test
    void failedOrUnsuccessfulJobIsReportedWithoutDownloading() throws Exception {
        List<String> failures = List.of(
                "{\"success\":true,\"status\":\"failed\",\"job_id\":\"" + JOB + "\"}",
                "{\"success\":true,\"status\":\"ERROR\"}",
                "{\"success\":false,\"status\":\"completed\"}",
                "{\"success\":false,\"message\":\"Render crashed\"}");
        for (String body : failures) {
            requests.clear();
            script(SUBMIT_PATH, json(200, submitted(JOB)));
            script(STATUS_PATH, json(200, body));

            assertFails("The image service could not render the card.");
            assertEquals(List.of(SUBMIT, CHECK), requests, body);
        }
    }

    @Test
    void unknownOrMissingStateFailsInsteadOfWaiting() throws Exception {
        for (String body : List.of("{\"success\":true,\"status\":\"paused\"}",
                "{\"success\":true}")) {
            requests.clear();
            script(SUBMIT_PATH, json(200, submitted(JOB)));
            script(STATUS_PATH, json(200, body));

            assertFails("The image service reported a job state the game does not recognise.");
            assertEquals(List.of(SUBMIT, CHECK), requests, body);
        }
    }

    @Test
    void statusOfAnotherJobIsRefused() throws Exception {
        script(SUBMIT_PATH, json(200, submitted(JOB)));
        script(STATUS_PATH, json(200, completed("JOB2")));

        assertFails("The image service sent back a reply the game could not read.");
        assertEquals(List.of(SUBMIT, CHECK), requests);
    }

    @Test
    void completedJobWithoutDownloadAddressIsRefused() throws Exception {
        script(SUBMIT_PATH, json(200, submitted(JOB)));
        script(STATUS_PATH, json(200, "{\"success\":true,\"status\":\"completed\"}"));

        assertFails("The image service sent back a reply the game could not read.");
    }

    @Test
    void missingOrExpiredJobIsReported() throws Exception {
        script(SUBMIT_PATH, json(200, submitted(JOB)));
        script(STATUS_PATH, json(404, "{\"success\":false,\"message\":\"Job not found\"}"));
        assertFails("The image service no longer has the card's job.");

        script(STATUS_PATH, json(200, "{\"success\":true,\"status\":\"expired\"}"));
        assertFails("The image service no longer has the card's job.");
    }

    @Test
    void stopsAfterThePollLimit() throws Exception {
        script(SUBMIT_PATH, json(200, submitted(JOB)));
        script(STATUS_PATH, json(200, processing(JOB)));

        assertFails(limits(Duration.ofSeconds(120), 3), "The card took too long to render.");

        assertEquals(List.of(SUBMIT, CHECK, CHECK, CHECK), requests);
    }

    @Test
    void stopsAtTheDeadlineWithoutWaitingPastIt() throws Exception {
        script(SUBMIT_PATH, json(200, submitted(JOB)));
        script(STATUS_PATH, json(200, processing(JOB)));

        assertFails(limits(Duration.ofSeconds(5), 60), "The card took too long to render.");

        // Checks at 0, 1.5, 3 and 4.5 seconds; the next would start after the deadline.
        assertEquals(List.of(SUBMIT, CHECK, CHECK, CHECK, CHECK), requests);
        assertEquals(List.of(POLL, POLL, POLL), ticker.sleeps);
    }

    @Test
    void waitsAsLongAsRetryAfterAsks() throws Exception {
        script(SUBMIT_PATH, json(200, submitted(JOB)));
        script(STATUS_PATH, json(503, "{}").retryAfter("4"),
                json(200, processing(JOB)).retryAfter("1"), json(200, completed(JOB)));
        script(DOWNLOAD_PATH, new Reply(200, "image/png", TestPng.card()));

        renderer(LIMITS).render(SUMMARY, BACKGROUND);

        assertEquals(List.of(Duration.ofSeconds(4), POLL), ticker.sleeps);
        assertEquals(List.of(SUBMIT, CHECK, CHECK, CHECK, DOWNLOAD), requests);
    }

    @Test
    void retryAfterPastTheDeadlineEndsTheRenderAtOnce() throws Exception {
        script(SUBMIT_PATH, json(200, submitted(JOB)));
        script(STATUS_PATH, json(429, "{}").retryAfter("30"));

        assertFails(limits(Duration.ofSeconds(10), 60), "The card took too long to render.");

        assertTrue(ticker.sleeps.isEmpty());
    }

    @Test
    void slowStatusCheckIsRepeatedOnTheSameJob() throws Exception {
        script(SUBMIT_PATH, json(200, submitted(JOB)));
        script(STATUS_PATH, json(200, processing(JOB)).delayed(2000), json(200, completed(JOB)));
        script(DOWNLOAD_PATH, new Reply(200, "image/png", TestPng.card()));

        renderer(QUICK).render(SUMMARY, BACKGROUND);

        assertEquals(List.of(SUBMIT, CHECK, CHECK, DOWNLOAD), requests);
    }

    @Test
    void statusWhoseBodyStallsIsCheckedAgain() throws Exception {
        script(SUBMIT_PATH, json(200, submitted(JOB)));
        script(STATUS_PATH, json(200, processing(JOB)).stalled(STALL_MILLIS),
                json(200, completed(JOB)));
        script(DOWNLOAD_PATH, new Reply(200, "image/png", TestPng.card()));

        renderer(QUICK).render(SUMMARY, BACKGROUND);

        assertEquals(List.of(SUBMIT, CHECK, CHECK, DOWNLOAD), requests);
    }

    @Test
    void submissionThatTimesOutIsNotRepeated() throws Exception {
        script(SUBMIT_PATH, json(200, submitted(JOB)).delayed(2000));

        assertFails(QUICK, "The image service took too long to answer.");

        assertEquals(List.of(SUBMIT), requests);
    }

    @Test
    void submissionWhoseBodyStallsTimesOutWithoutRepeating() throws Exception {
        script(SUBMIT_PATH, json(200, submitted(JOB)).stalled(STALL_MILLIS));

        long started = System.nanoTime();
        assertFails(QUICK, "The image service took too long to answer.");

        assertGaveUpInTime(started);
        assertEquals(List.of(SUBMIT), requests);
    }

    @Test
    void downloadWhoseBodyStallsTimesOutAndTheRetryKeepsTheJob() throws Exception {
        script(SUBMIT_PATH, json(200, submitted(JOB)));
        script(STATUS_PATH, json(200, completed(JOB)));
        script(DOWNLOAD_PATH, new Reply(200, "image/png", TestPng.card()).stalled(STALL_MILLIS));
        DevMiniToolsRunCardRenderer renderer = renderer(QUICK);

        long started = System.nanoTime();
        RunCardException error = assertThrows(RunCardException.class,
                () -> renderer.render(SUMMARY, BACKGROUND));

        assertGaveUpInTime(started);
        assertEquals("The finished card could not be downloaded.", error.getMessage());
        byte[] card = TestPng.card();
        script(DOWNLOAD_PATH, new Reply(200, "image/png", card));
        assertArrayEquals(card, renderer.render(SUMMARY, BACKGROUND));
        assertEquals(List.of(SUBMIT, CHECK, DOWNLOAD, CHECK, DOWNLOAD), requests);
    }

    @Test
    void stalledBodyCannotOutlastTheWholeRendersDeadline() throws Exception {
        script(SUBMIT_PATH, json(200, submitted(JOB)));
        script(STATUS_PATH, json(200, completed(JOB)));
        script(DOWNLOAD_PATH, new Reply(200, "image/png", TestPng.card()).stalled(STALL_MILLIS));
        // Each request alone may take 30 s, but the whole render only 1 s, on the real clock.
        RenderJobLimits limits = new RenderJobLimits(Duration.ofSeconds(30),
                Duration.ofSeconds(1), POLL, 60);
        DevMiniToolsRunCardRenderer renderer = new DevMiniToolsRunCardRenderer(
                HttpClient.newHttpClient(), endpoint(), limits);

        long started = System.nanoTime();
        RunCardException error = assertThrows(RunCardException.class,
                () -> renderer.render(SUMMARY, BACKGROUND));

        assertGaveUpInTime(started);
        assertEquals("The finished card could not be downloaded.", error.getMessage());
        assertEquals(List.of(SUBMIT, CHECK, DOWNLOAD), requests);
    }

    @Test
    void unreachableServiceIsReported() throws Exception {
        URI endpoint = endpoint();
        server.stop(0);
        server = null;

        RunCardException error = assertThrows(RunCardException.class,
                () -> new DevMiniToolsRunCardRenderer(HttpClient.newHttpClient(), endpoint,
                        LIMITS, ticker).render(SUMMARY, BACKGROUND));

        assertEquals("The image service could not be reached.", error.getMessage());
    }

    @Test
    void downloadThatIsNotWholeCardIsRefused() throws Exception {
        byte[] card = TestPng.card();
        byte[] corrupt = TestPng.card();
        corrupt[corrupt.length - 17] ^= 1;
        assertDownloadFails(json(404, "{\"success\":false,\"message\":\"File not found\"}"),
                "The finished card could not be downloaded.");
        assertDownloadFails(json(200, "{\"success\":false}"),
                "The image service did not send back a PNG image.");
        assertDownloadFails(new Reply(200, "image/png", Arrays.copyOf(card, card.length - 5)),
                "The image service sent back an unusable image.");
        assertDownloadFails(new Reply(200, "image/png", corrupt),
                "The image service sent back an unusable image.");
        assertDownloadFails(new Reply(200, "image/png", TestPng.png(800, 600)),
                "The image service sent back an unusable image.");
        assertDownloadFails(new Reply(200, "image/png", new byte[0]),
                "The image service sent back an unusable image.");
        assertDownloadFails(new Reply(200, "image/png", TestPng.withImageData(
                TestPng.CARD_WIDTH, TestPng.CARD_HEIGHT, TestPng.NOT_ZLIB)),
                "The image service sent back an unusable image.");
    }

    @Test
    void undecodableCardIsNeverReturnedAndTheRetryRendersAgain() throws Exception {
        script(SUBMIT_PATH, json(200, submitted(JOB)));
        script(STATUS_PATH, json(200, completed(JOB)));
        script(DOWNLOAD_PATH, new Reply(200, "image/png", TestPng.withImageData(
                TestPng.CARD_WIDTH, TestPng.CARD_HEIGHT, TestPng.NOT_ZLIB)));
        DevMiniToolsRunCardRenderer renderer = renderer(LIMITS);
        RunCardException error = assertThrows(RunCardException.class,
                () -> renderer.render(SUMMARY, BACKGROUND));
        assertEquals("The image service sent back an unusable image.", error.getMessage());

        byte[] card = TestPng.card();
        script(DOWNLOAD_PATH, new Reply(200, "image/png", card));

        assertArrayEquals(card, renderer.render(SUMMARY, BACKGROUND));
        assertEquals(List.of(SUBMIT, CHECK, DOWNLOAD, SUBMIT, CHECK, DOWNLOAD), requests);
    }

    @Test
    void retryAfterRunningOutOfTimeGoesBackToTheSameJob() throws Exception {
        script(SUBMIT_PATH, json(200, submitted(JOB)));
        script(STATUS_PATH, json(200, processing(JOB)));
        DevMiniToolsRunCardRenderer renderer = renderer(limits(Duration.ofSeconds(120), 2));
        assertThrows(RunCardException.class, () -> renderer.render(SUMMARY, BACKGROUND));

        script(STATUS_PATH, json(200, completed(JOB)));
        script(DOWNLOAD_PATH, new Reply(200, "image/png", TestPng.card()));
        renderer.render(SUMMARY, BACKGROUND.clone());

        assertEquals(List.of(SUBMIT, CHECK, CHECK, CHECK, DOWNLOAD), requests);
    }

    @Test
    void retryAfterRefusedDownloadSubmitsAgain() throws Exception {
        script(SUBMIT_PATH, json(200, submitted(JOB)));
        script(STATUS_PATH, json(200, completed(JOB)));
        script(DOWNLOAD_PATH, new Reply(200, "image/png", TestPng.png(800, 600)));
        DevMiniToolsRunCardRenderer renderer = renderer(LIMITS);
        assertThrows(RunCardException.class, () -> renderer.render(SUMMARY, BACKGROUND));

        script(DOWNLOAD_PATH, new Reply(200, "image/png", TestPng.card()));
        renderer.render(SUMMARY, BACKGROUND);

        assertEquals(List.of(SUBMIT, CHECK, DOWNLOAD, SUBMIT, CHECK, DOWNLOAD), requests);
    }

    @Test
    void anotherRunOrBackgroundIsSubmittedAfresh() throws Exception {
        script(SUBMIT_PATH, json(200, submitted(JOB)));
        script(STATUS_PATH, json(200, processing(JOB)));
        DevMiniToolsRunCardRenderer renderer = renderer(limits(Duration.ofSeconds(120), 1));
        assertThrows(RunCardException.class, () -> renderer.render(SUMMARY, BACKGROUND));

        assertThrows(RunCardException.class, () -> renderer.render(
                new RunSummary(1, 0, Duration.ofSeconds(4)), BACKGROUND));
        assertThrows(RunCardException.class, () -> renderer.render(SUMMARY, new byte[] {7}));

        assertEquals(List.of(SUBMIT, CHECK, SUBMIT, CHECK, SUBMIT, CHECK), requests);
    }

    @Test
    void expiredJobIsForgottenSoTheRetrySubmitsAgain() throws Exception {
        script(SUBMIT_PATH, json(200, submitted(JOB)));
        script(STATUS_PATH, json(404, "{\"success\":false,\"message\":\"Job not found\"}"));
        DevMiniToolsRunCardRenderer renderer = renderer(LIMITS);
        assertThrows(RunCardException.class, () -> renderer.render(SUMMARY, BACKGROUND));

        script(STATUS_PATH, json(200, completed(JOB)));
        script(DOWNLOAD_PATH, new Reply(200, "image/png", TestPng.card()));
        renderer.render(SUMMARY, BACKGROUND);

        assertEquals(List.of(SUBMIT, CHECK, SUBMIT, CHECK, DOWNLOAD), requests);
    }

    @Test
    void interruptionStopsPollingAtOnce() throws Exception {
        script(SUBMIT_PATH, json(200, submitted(JOB)));
        script(STATUS_PATH, json(200, processing(JOB)));
        ticker.interruptSleeps = true;

        try {
            assertFails("Generating the card was cancelled.");
            assertTrue(Thread.currentThread().isInterrupted(), "the interrupt is kept");
        } finally {
            Thread.interrupted();
        }
        assertEquals(List.of(SUBMIT, CHECK), requests);
    }

    private void assertDownloadFails(Reply download, String message) throws Exception {
        requests.clear();
        script(SUBMIT_PATH, json(200, submitted(JOB)));
        script(STATUS_PATH, json(200, completed(JOB)));
        script(DOWNLOAD_PATH, download);

        assertFails(message);
        assertEquals(List.of(SUBMIT, CHECK, DOWNLOAD), requests, message);
    }

    private void assertFails(String message) {
        assertFails(LIMITS, message);
    }

    private void assertFails(RenderJobLimits limits, String message) {
        RunCardException error = assertThrows(RunCardException.class,
                () -> renderer(limits).render(SUMMARY, BACKGROUND));
        assertEquals(message, error.getMessage());
    }

    private static void assertGaveUpInTime(long startedNanos) {
        long tookMillis = Duration.ofNanos(System.nanoTime() - startedNanos).toMillis();
        assertTrue(tookMillis < GAVE_UP_WITHIN_MILLIS,
                "gave up after " + tookMillis + " ms, not before the stalled body finished");
    }

    private DevMiniToolsRunCardRenderer renderer(RenderJobLimits limits) {
        return new DevMiniToolsRunCardRenderer(HttpClient.newHttpClient(), endpoint(), limits,
                ticker);
    }

    private static RenderJobLimits limits(Duration deadline, int maxPolls) {
        return new RenderJobLimits(Duration.ofSeconds(5), deadline, POLL, maxPolls);
    }

    /** Scripts the replies to one path; the last reply repeats once the others are used. */
    private void script(String path, Reply... scripted) {
        replies.put(path, new ArrayDeque<>(List.of(scripted)));
    }

    private void answer(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        String request = exchange.getRequestMethod() + " " + path;
        requests.add(request);
        acceptHeaders.put(request, String.valueOf(exchange.getRequestHeaders()
                .getFirst("Accept")));
        contentTypes.put(request, String.valueOf(exchange.getRequestHeaders()
                .getFirst("Content-Type")));
        byte[] body = exchange.getRequestBody().readAllBytes();
        if (path.equals(SUBMIT_PATH)) {
            submitBodies.add(new String(body, StandardCharsets.UTF_8));
        }
        Reply reply = nextReply(path);
        reply.waitBeforeAnswering();
        exchange.getResponseHeaders().add("Content-Type", reply.type);
        if (reply.retryAfter != null) {
            exchange.getResponseHeaders().add("Retry-After", reply.retryAfter);
        }
        exchange.sendResponseHeaders(reply.status, reply.body.length);
        try (OutputStream out = exchange.getResponseBody()) {
            if (reply.stallMillis > 0) {
                // The headers and the first byte go out at once; the rest is held back.
                out.write(reply.body, 0, 1);
                out.flush();
                pause(reply.stallMillis);
                out.write(reply.body, 1, reply.body.length - 1);
            } else {
                out.write(reply.body);
            }
        } catch (IOException error) {
            // The client gave up waiting (the timeout tests); nothing to do.
        }
    }

    private Reply nextReply(String path) {
        for (Map.Entry<String, Deque<Reply>> entry : replies.entrySet()) {
            if (path.startsWith(entry.getKey())) {
                Deque<Reply> queue = entry.getValue();
                synchronized (queue) {
                    if (queue.size() > 1) {
                        return queue.poll();
                    }
                    return queue.peek();
                }
            }
        }
        return json(500, "{\"message\":\"no scripted reply\"}");
    }

    private URI endpoint() {
        return URI.create(url(SUBMIT_PATH));
    }

    private String url(String path) {
        return "http://127.0.0.1:" + server.getAddress().getPort() + path;
    }

    private String submitted(String job) {
        return "{\"success\":true,\"job_id\":\"" + job + "\","
                + "\"message\":\"Render job queued successfully\","
                + "\"status_path\":\"" + STATUS_PATH + job + "\","
                + "\"status_url\":\"" + url(STATUS_PATH + job) + "\"}";
    }

    private static String processing(String job) {
        return "{\"success\":true,\"status\":\"processing\",\"job_id\":\"" + job + "\"}";
    }

    private String completed(String job) {
        return "{\"success\":true,\"status\":\"completed\",\"job_id\":\"" + job + "\","
                + "\"file\":\"render_1.png\","
                + "\"download_path\":\"" + DOWNLOAD_PATH + "render_1.png\","
                + "\"download_url\":\"" + url(DOWNLOAD_PATH + "render_1.png") + "\","
                + "\"expires_in_seconds\":3600,\"mime_type\":\"image/png\"}";
    }

    private static Reply json(int status, String body) {
        return new Reply(status, "application/json", body.getBytes(StandardCharsets.UTF_8));
    }

    /** One scripted HTTP answer. */
    private static final class Reply {
        private final int status;
        private final String type;
        private final byte[] body;
        private String retryAfter;
        private long delayMillis;
        private long stallMillis;

        private Reply(int status, String type, byte[] body) {
            this.status = status;
            this.type = type;
            this.body = body;
        }

        private Reply retryAfter(String seconds) {
            retryAfter = seconds;
            return this;
        }

        private Reply delayed(long millis) {
            delayMillis = millis;
            return this;
        }

        /** Sends the headers and first byte at once, then holds the rest back this long. */
        private Reply stalled(long millis) {
            stallMillis = millis;
            return this;
        }

        private void waitBeforeAnswering() {
            pause(delayMillis);
        }
    }

    private static void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
        }
    }

    /** A clock that only moves when the renderer waits, and records each wait. */
    private static final class FakeTicker implements DevMiniToolsRunCardRenderer.Ticker {
        private final List<Duration> sleeps = Collections.synchronizedList(new ArrayList<>());
        private long now;
        private boolean interruptSleeps;

        @Override
        public long nanoTime() {
            return now;
        }

        @Override
        public void sleep(Duration duration) throws InterruptedException {
            if (interruptSleeps) {
                // Like Thread.sleep, the interrupt status is cleared when this is thrown.
                throw new InterruptedException();
            }
            sleeps.add(duration);
            now += duration.toNanos();
        }
    }
}
