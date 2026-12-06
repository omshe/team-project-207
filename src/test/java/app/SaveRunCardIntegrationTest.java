package app;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import data_access.DevMiniToolsRunCardRenderer;
import data_access.LocalRunCardFileWriter;
import data_access.RenderJobLimits;
import entity.RunSummary;
import interface_adapter.game_over.RunCardState;
import interface_adapter.game_over.RunCardViewModel;
import interface_adapter.game_over.SaveRunCardPresenter;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.zip.CRC32;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import use_case.save_run_card.SaveRunCardInputData;
import use_case.save_run_card.SaveRunCardInteractor;

/**
 * Wires Save Run Card as the game does, with the real DevMiniTools client against a scripted
 * local service and the real file writer in a temporary folder. Only a card that decodes is
 * ever written. A failed render, whether the image is unusable or its download stalls, leaves
 * the destination as it was, keeps nothing for later saves, and lets the player save again.
 */
class SaveRunCardIntegrationTest {
    private static final RunSummary RUN = new RunSummary(12, 3, Duration.ofSeconds(95));
    private static final byte[] BACKGROUND = {(byte) 0xFF, (byte) 0xD8, 1, 2};
    private static final int CARD_WIDTH = 1200;
    private static final int CARD_HEIGHT = 630;
    private static final byte[] NOT_ZLIB = {1, 2, 3, 4};
    private static final long STALL_MILLIS = 1500;
    private static final long GAVE_UP_WITHIN_MILLIS = 1000;

    @TempDir
    private Path folder;

    private HttpServer server;
    private ExecutorService serverThreads;
    private final AtomicInteger submissions = new AtomicInteger();
    private final CountDownLatch downloadSent = new CountDownLatch(1);
    private volatile byte[] download;
    private volatile long downloadStallMillis;
    private final RunCardViewModel card = new RunCardViewModel();

    @BeforeEach
    void startService() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/html-to-image", exchange -> json(exchange,
                "{\"success\":true,\"job_id\":\"J\",\"status_url\":\"" + url("/api/job-status/J")
                        + "\"}"));
        server.createContext("/api/job-status/", exchange -> json(exchange,
                "{\"success\":true,\"status\":\"completed\",\"job_id\":\"J\",\"download_url\":\""
                        + url("/api/download/card.png") + "\"}"));
        server.createContext("/api/download/", exchange -> sendDownload(exchange));
        serverThreads = Executors.newCachedThreadPool();
        server.setExecutor(serverThreads);
        server.start();
    }

    @AfterEach
    void stopService() {
        server.stop(0);
        serverThreads.shutdownNow();
    }

    @Test
    void decodableCardIsSavedWhereThePlayerChose() throws Exception {
        byte[] genuine = genuineCard();
        download = genuine;
        Path destination = folder.resolve("dungeon-run.png");

        save(destination, Duration.ofSeconds(5));

        assertFalse(card.getState().isError(), card.getState().getMessage());
        assertArrayEquals(genuine, Files.readAllBytes(destination));
        BufferedImage saved = ImageIO.read(destination.toFile());
        assertEquals(CARD_WIDTH, saved.getWidth());
        assertEquals(CARD_HEIGHT, saved.getHeight());
    }

    @Test
    void undecodableCardIsNeverSavedOrKeptForTheNextSave() throws Exception {
        Path destination = folder.resolve("dungeon-run.png");
        Files.writeString(destination, "the player's earlier card");
        download = pngWithImageData(NOT_ZLIB);
        SaveRunCardInteractor saveRunCard = saveRunCard(Duration.ofSeconds(5));

        saveRunCard.execute(new SaveRunCardInputData(destination.toString(), BACKGROUND));

        RunCardState failed = card.getState();
        assertTrue(failed.isError());
        assertFalse(failed.isBusy(), "the player can save again");
        assertTrue(failed.getMessage().contains("unusable image"), failed.getMessage());
        assertEquals("the player's earlier card", Files.readString(destination));
        assertEquals(List.of(destination), filesIn(folder), "no temporary file is left");

        byte[] genuine = genuineCard();
        download = genuine;
        saveRunCard.execute(new SaveRunCardInputData(destination.toString(), BACKGROUND));

        assertEquals(2, submissions.get(), "the unusable card was not kept, so it renders again");
        assertArrayEquals(genuine, Files.readAllBytes(destination));
    }

    @Test
    void stalledDownloadFailsInTimeAndNeverWritesAfterwards() throws Exception {
        download = genuineCard();
        downloadStallMillis = STALL_MILLIS;
        Path destination = folder.resolve("dungeon-run.png");

        long started = System.nanoTime();
        save(destination, Duration.ofMillis(200));
        long tookMillis = Duration.ofNanos(System.nanoTime() - started).toMillis();

        assertTrue(tookMillis < GAVE_UP_WITHIN_MILLIS, "gave up after " + tookMillis + " ms");
        RunCardState failed = card.getState();
        assertTrue(failed.isError());
        assertFalse(failed.isBusy(), "the player can save again");
        assertTrue(downloadSent.await(STALL_MILLIS * 3, TimeUnit.MILLISECONDS));
        // The stalled image has now arrived, too late: nothing may come of it.
        assertFalse(Files.exists(destination));
        assertEquals(List.of(), filesIn(folder));
        assertEquals(failed.getMessage(), card.getState().getMessage());
    }

    private void save(Path destination, Duration requestTimeout) {
        saveRunCard(requestTimeout).execute(new SaveRunCardInputData(destination.toString(),
                BACKGROUND));
    }

    private SaveRunCardInteractor saveRunCard(Duration requestTimeout) {
        DevMiniToolsRunCardRenderer renderer = new DevMiniToolsRunCardRenderer(
                HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NEVER).build(),
                URI.create(url("/api/html-to-image")),
                new RenderJobLimits(requestTimeout, Duration.ofSeconds(30),
                        Duration.ofMillis(100), 10));
        return new SaveRunCardInteractor(() -> RUN, renderer, new LocalRunCardFileWriter(),
                new SaveRunCardPresenter(card));
    }

    private void sendDownload(HttpExchange exchange) throws IOException {
        byte[] body = download;
        exchange.getResponseHeaders().add("Content-Type", "image/png");
        exchange.sendResponseHeaders(200, body.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(body, 0, 1);
            out.flush();
            Thread.sleep(downloadStallMillis);
            out.write(body, 1, body.length - 1);
        } catch (IOException | InterruptedException error) {
            // The client gave up or the test ended; either way the body is finished with.
        } finally {
            downloadSent.countDown();
        }
    }

    private void json(HttpExchange exchange, String body) throws IOException {
        if (exchange.getRequestURI().getPath().equals("/api/html-to-image")) {
            exchange.getRequestBody().readAllBytes();
            submissions.incrementAndGet();
        }
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(200, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    private String url(String path) {
        return "http://127.0.0.1:" + server.getAddress().getPort() + path;
    }

    private static List<Path> filesIn(Path directory) throws IOException {
        try (Stream<Path> files = Files.list(directory)) {
            return files.collect(Collectors.toList());
        }
    }

    /** A real run-card-sized PNG, encoded by Java's own image library. */
    private static byte[] genuineCard() throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(CARD_WIDTH, CARD_HEIGHT, BufferedImage.TYPE_INT_RGB),
                "png", out);
        byte[] png = out.toByteArray();
        if (ImageIO.read(new ByteArrayInputStream(png)) == null) {
            throw new IOException("Java could not read back the card it wrote");
        }
        return png;
    }

    /**
     * A run-card-sized PNG whose chunks are whole and whose checksums are right, but whose
     * image data is the given bytes.
     */
    private static byte[] pngWithImageData(byte[] imageData) {
        ByteBuffer header = ByteBuffer.allocate(13).putInt(CARD_WIDTH).putInt(CARD_HEIGHT)
                .put((byte) 8).put((byte) 2).put((byte) 0).put((byte) 0).put((byte) 0);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.writeBytes(new byte[] {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'});
        out.writeBytes(chunk("IHDR", header.array()));
        out.writeBytes(chunk("IDAT", imageData));
        out.writeBytes(chunk("IEND", new byte[0]));
        return out.toByteArray();
    }

    private static byte[] chunk(String type, byte[] data) {
        byte[] typeBytes = type.getBytes(StandardCharsets.US_ASCII);
        CRC32 crc = new CRC32();
        crc.update(typeBytes);
        crc.update(data);
        return ByteBuffer.allocate(Integer.BYTES * 3 + data.length).putInt(data.length)
                .put(typeBytes).put(data).putInt((int) crc.getValue()).array();
    }
}
