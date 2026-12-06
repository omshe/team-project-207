package view;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import javax.imageio.ImageIO;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;

/** Checks that the arena is captured as a JPEG, and that the bundled picture stands in. */
class ArenaSnapshotTest {

    @Test
    void capturesTheArenaAsDrawnAtItsSize() throws Exception {
        byte[][] jpeg = new byte[1][];
        SwingUtilities.invokeAndWait(() -> {
            JPanel arena = new JPanel() {
                @Override
                protected void paintComponent(Graphics g) {
                    g.setColor(Color.BLUE);
                    g.fillRect(0, 0, getWidth(), getHeight());
                }
            };
            arena.setSize(96, 64);
            jpeg[0] = new ArenaSnapshot(arena, ArenaSnapshot.FALLBACK_RESOURCE).captureJpeg();
        });

        BufferedImage image = ImageIO.read(new ByteArrayInputStream(jpeg[0]));
        assertEquals(96, image.getWidth());
        assertEquals(64, image.getHeight());
        Color middle = new Color(image.getRGB(48, 32));
        assertEquals(255, middle.getBlue(), 8);
        assertEquals(0, middle.getRed(), 8);
    }

    @Test
    void usesTheBundledPictureWhenTheArenaHasNoSize() throws Exception {
        byte[][] jpeg = new byte[1][];
        SwingUtilities.invokeAndWait(() -> jpeg[0] = new ArenaSnapshot(new JPanel(),
                ArenaSnapshot.FALLBACK_RESOURCE).captureJpeg());

        assertArrayEquals(bundled(), jpeg[0]);
    }

    @Test
    void usesTheBundledPictureWhenDrawingTheArenaFails() throws Exception {
        byte[][] jpeg = new byte[1][];
        SwingUtilities.invokeAndWait(() -> {
            JComponent broken = new JComponent() {
                @Override
                protected void paintComponent(Graphics g) {
                    throw new IllegalStateException("broken layer");
                }
            };
            broken.setSize(40, 40);
            jpeg[0] = new ArenaSnapshot(broken, ArenaSnapshot.FALLBACK_RESOURCE).captureJpeg();
        });

        assertArrayEquals(bundled(), jpeg[0]);
    }

    @Test
    void missingBundledPictureFailsAtStartup() {
        assertThrows(IllegalStateException.class,
                () -> new ArenaSnapshot(new JPanel(), "/run_card/missing.jpg"));
    }

    private static byte[] bundled() throws Exception {
        try (InputStream input = ArenaSnapshot.class.getResourceAsStream(
                ArenaSnapshot.FALLBACK_RESOURCE)) {
            return input.readAllBytes();
        }
    }
}
