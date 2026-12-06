package view;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.Iterator;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import javax.swing.JComponent;

/**
 * Captures the arena as it is drawn right now and encodes it as a JPEG, for the run card's
 * background. If the arena cannot be captured (for example it has no size yet), a bundled
 * dungeon picture is used instead.
 */
public class ArenaSnapshot implements RunCardBackground {
    /** Where the bundled fallback picture is, on the classpath. */
    public static final String FALLBACK_RESOURCE = "/run_card/fallback-background.jpg";

    // High enough to keep the pixel art clean, low enough to keep the render request small.
    private static final float JPEG_QUALITY = 0.9f;

    private final JComponent arena;
    private final byte[] fallbackJpeg;

    /**
     * Creates the snapshot taker and loads the fallback picture.
     *
     * @param arena            the component that draws the arena; must not be null
     * @param fallbackResource classpath location of a JPEG to use when capturing fails
     * @throws IllegalStateException if the fallback picture is missing or cannot be read
     */
    public ArenaSnapshot(JComponent arena, String fallbackResource) {
        this.arena = arena;
        this.fallbackJpeg = loadFallback(fallbackResource);
    }

    @Override
    public byte[] captureJpeg() {
        int width = arena.getWidth();
        int height = arena.getHeight();
        if (width <= 0 || height <= 0) {
            return fallback();
        }
        BufferedImage frame = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = frame.createGraphics();
        try {
            arena.paint(g2);
        } catch (RuntimeException error) {
            return fallback();
        } finally {
            g2.dispose();
        }
        try {
            return encodeJpeg(frame);
        } catch (IOException error) {
            return fallback();
        }
    }

    private byte[] fallback() {
        return Arrays.copyOf(fallbackJpeg, fallbackJpeg.length);
    }

    private static byte[] encodeJpeg(BufferedImage image) throws IOException {
        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpeg");
        if (!writers.hasNext()) {
            throw new IOException("No JPEG encoder is available");
        }
        ImageWriter writer = writers.next();
        ImageWriteParam param = writer.getDefaultWriteParam();
        param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
        param.setCompressionQuality(JPEG_QUALITY);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ImageOutputStream output = ImageIO.createImageOutputStream(bytes)) {
            writer.setOutput(output);
            writer.write(null, new IIOImage(image, null, null), param);
        } finally {
            writer.dispose();
        }
        return bytes.toByteArray();
    }

    private static byte[] loadFallback(String resource) {
        try (InputStream input = ArenaSnapshot.class.getResourceAsStream(resource)) {
            if (input == null) {
                throw new IllegalStateException("Missing run card background " + resource);
            }
            byte[] bytes = input.readAllBytes();
            if (bytes.length == 0) {
                throw new IllegalStateException("Empty run card background " + resource);
            }
            return bytes;
        } catch (IOException error) {
            throw new IllegalStateException("Cannot read run card background " + resource,
                    error);
        }
    }
}
