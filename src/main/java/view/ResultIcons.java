package view;

import java.awt.Color;
import java.util.Map;

/**
 * The pixel icons beside the death screen's results: a skull for enemies defeated, an
 * hourglass for time survived, a banner for waves cleared and a crown for the score. They share
 * the menus' dark ink outline so they sit with the lettering.
 */
final class ResultIcons {
    private static final Color INK = new Color(24, 12, 36);
    private static final Color BONE = new Color(236, 226, 210);
    private static final Color BONE_SHADE = new Color(170, 154, 150);
    private static final Color SOCKET = new Color(56, 24, 44);
    private static final Color WOOD = new Color(150, 94, 52);
    private static final Color GLASS = new Color(150, 190, 230);
    private static final Color SAND = new Color(242, 190, 70);
    private static final Color POLE = new Color(206, 176, 126);
    private static final Color CLOTH = new Color(200, 40, 56);
    private static final Color CLOTH_LIGHT = new Color(244, 96, 92);
    private static final Color GOLD = new Color(242, 190, 70);
    private static final Color GOLD_LIGHT = new Color(255, 238, 166);
    private static final Color GOLD_DEEP = new Color(212, 120, 40);
    private static final Color GEM = new Color(220, 52, 80);

    private static final String[] SKULL_ROWS = {
        "...ooooo...",
        "..owwwwwo..",
        ".owwwwwwwo.",
        "owwwwwwwwso",
        "owkkkwkkkso",
        "owkkkwkkkso",
        "owwwwkwwwso",
        ".oswwwwwso.",
        "..owowowo..",
        "..owwwwso..",
        "...ooooo...",
    };
    private static final String[] HOURGLASS_ROWS = {
        "ooooooooooo",
        "offfffffffo",
        ".ogsssssgo.",
        ".ogsssssgo.",
        "..ogsssgo..",
        "...ogsgo...",
        "..ogg.ggo..",
        ".ogg.s.ggo.",
        ".ogssssggo.",
        "offfffffffo",
        "ooooooooooo",
    };
    private static final String[] BANNER_ROWS = {
        "oo.........",
        "opoooooooo.",
        "opllllllllo",
        "opllrrrrrro",
        "oprrrrrrro.",
        "oprrrrrro..",
        "oprrrrrrro.",
        "opoooooooo.",
        "op.........",
        "op.........",
        "oo.........",
    };
    private static final String[] CROWN_ROWS = {
        "o....o....o",
        "olo.olo.olo",
        "olyoyyyoyyo",
        "oyyyyyyyyyo",
        "oyryyryyryo",
        "oyyyyyyyyyo",
        "oddddddddo.",
        "ooooooooooo",
    };

    /** Enemies defeated. */
    static final PixelIcon SKULL = new PixelIcon(SKULL_ROWS, Map.of(
            'o', INK, 'w', BONE, 's', BONE_SHADE, 'k', SOCKET));
    /** Time survived. */
    static final PixelIcon HOURGLASS = new PixelIcon(HOURGLASS_ROWS, Map.of(
            'o', INK, 'f', WOOD, 'g', GLASS, 's', SAND));
    /** Waves cleared. */
    static final PixelIcon BANNER = new PixelIcon(BANNER_ROWS, Map.of(
            'o', INK, 'p', POLE, 'r', CLOTH, 'l', CLOTH_LIGHT));
    /** The score. */
    static final PixelIcon CROWN = new PixelIcon(CROWN_ROWS, Map.of(
            'o', INK, 'y', GOLD, 'l', GOLD_LIGHT, 'd', GOLD_DEEP, 'r', GEM));

    private ResultIcons() {
    }
}
