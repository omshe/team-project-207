package view;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import javax.imageio.ImageIO;

/** Loads one HUD image from {@code src/main/resources/ui/hud/}. */
final class HudImage {
    private HudImage() {
    }

    /**
     * Reads an image from the HUD folder on the classpath.
     *
     * @param fileName file name inside {@code /ui/hud/}, such as {@code wood-panel.png}
     * @return the loaded image
     * @throws IllegalStateException if the image is missing or cannot be read
     */
    static BufferedImage load(String fileName) {
        String path = "/ui/hud/" + fileName;
        try (InputStream stream = HudImage.class.getResourceAsStream(path)) {
            if (stream == null) {
                throw new IllegalStateException("Missing HUD image on the classpath: " + path);
            }
            BufferedImage image = ImageIO.read(stream);
            if (image == null) {
                throw new IllegalStateException("Unreadable HUD image: " + path);
            }
            return image;
        } catch (IOException error) {
            throw new IllegalStateException("Could not read HUD image: " + path, error);
        }
    }
}
