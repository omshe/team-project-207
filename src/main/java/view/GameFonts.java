package view;

import java.awt.Font;
import java.awt.FontFormatException;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Loads the game's bundled pixel fonts from {@code src/main/resources/fonts/}: Jacquard 24, a
 * blackletter for titles, and Silkscreen, a blocky face for menus and small print. Each file is
 * read once and shared.
 */
final class GameFonts {
    /** Jacquard 24's pixel grid: sizes that are multiples of this draw sharpest. */
    static final float TITLE_GRID = 24f;
    /** Silkscreen's pixel grid: sizes that are multiples of this draw sharpest. */
    static final float TEXT_GRID = 8f;

    private static final String FOLDER = "/fonts/";
    private static final String TITLE_FILE = "Jacquard24-Regular.ttf";
    private static final String TEXT_FILE = "Silkscreen-Regular.ttf";
    private static final String BOLD_FILE = "Silkscreen-Bold.ttf";
    private static final Map<String, Font> LOADED = new ConcurrentHashMap<>();

    private GameFonts() {
    }

    /**
     * Returns the title face, Jacquard 24.
     *
     * @param size point size; multiples of {@link #TITLE_GRID} keep its pixels square
     * @return the font at that size
     * @throws IllegalStateException if the font file is missing or unreadable
     */
    static Font title(float size) {
        return font(TITLE_FILE).deriveFont(size);
    }

    /**
     * Returns the regular menu face, Silkscreen.
     *
     * @param size point size; multiples of {@link #TEXT_GRID} keep its pixels square
     * @return the font at that size
     * @throws IllegalStateException if the font file is missing or unreadable
     */
    static Font text(float size) {
        return font(TEXT_FILE).deriveFont(size);
    }

    /**
     * Returns the bold menu face, Silkscreen Bold.
     *
     * @param size point size; multiples of {@link #TEXT_GRID} keep its pixels square
     * @return the font at that size
     * @throws IllegalStateException if the font file is missing or unreadable
     */
    static Font bold(float size) {
        return font(BOLD_FILE).deriveFont(size);
    }

    private static Font font(String fileName) {
        return LOADED.computeIfAbsent(fileName, name -> load(name));
    }

    private static Font load(String fileName) {
        String path = FOLDER + fileName;
        try (InputStream stream = GameFonts.class.getResourceAsStream(path)) {
            if (stream == null) {
                throw new IllegalStateException("Missing font on the classpath: " + path);
            }
            return Font.createFont(Font.TRUETYPE_FONT, stream);
        } catch (IOException | FontFormatException error) {
            throw new IllegalStateException("Could not read font: " + path, error);
        }
    }
}
