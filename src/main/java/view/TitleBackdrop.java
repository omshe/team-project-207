package view;

import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.awt.image.RescaleOp;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The title screen's dungeon hall, built from the game's own dungeon tiles: a torch-lit wall
 * with barrels and a stack of crates along its foot, above a cracked stone floor. The tiles
 * are drawn at twice their size, matching the menu's twice-size wizard, and dimmed so the
 * lettering and the animated light stand out. The hall is built once and drawn as one image.
 */
final class TitleBackdrop {
    /** Width of the finished hall, in screen pixels. */
    static final int WIDTH = 960;
    /** Height of the finished hall, in screen pixels. */
    static final int HEIGHT = 640;
    /** Screen pixels per tile pixel. */
    static final int SCALE = 2;

    private static final int SOURCE_TILE = 32;
    private static final int TILE = SOURCE_TILE * SCALE;
    private static final String TILE_FOLDER = "/tiles/dungeon/";

    /*
     * One dungeon tile ID per square, 15 x 10. The IDs are the pieces the dungeon map itself
     * uses in the same surroundings (see tiles/dungeon/CREDITS.md): 500 is darkness; 505, 515,
     * 512 and 543 are the wall's cap, bricks and foot; 508/509, 523/514 and 528/549 are a wall
     * torch; 100 and 104 are the shaded floor along the wall and 112 the open floor, with
     * cracks (115, 127). Props: barrels 554 over 579, crates 558/559 over 580/581. The middle
     * stays bare so the menu choices read clearly over it.
     */
    private static final String[] HALL = {
        "500 500 500 500 500 500 500 500 500 500 500 500 500 500 500",
        "505 505 508 509 505 505 505 505 505 505 505 508 509 505 505",
        "515 512 523 514 515 512 515 515 512 515 512 523 514 515 512",
        "543 543 528 549 543 543 543 543 543 543 543 528 549 543 543",
        "100 554 100 100 100 100 100 100 100 100 100 100 558 559 554",
        "104 579 104 104 104 104 104 104 104 104 104 104 580 581 579",
        "112 112 112 115 112 112 112 112 112 112 112 112 112 112 112",
        "112 127 112 112 112 112 112 115 112 112 112 112 112 112 112",
        "112 112 112 112 112 112 112 112 112 112 112 127 112 112 112",
        "112 112 115 112 112 112 112 112 112 112 112 112 112 115 112",
    };

    /** The torch tile whose left edge holds the flame. */
    private static final int TORCH_TILE = 514;
    /** Where the flame's centre sits in that tile, in tile pixels. */
    private static final int FLAME_X = 2;
    private static final int FLAME_Y = 16;

    /** How much of each colour channel survives the dimming: cooler and darker. */
    private static final float[] DIM_SCALES = {0.50f, 0.48f, 0.66f};
    private static final float[] DIM_OFFSETS = {0f, 0f, 0f};

    private final BufferedImage hall;
    private final List<Point> flames;

    /**
     * Builds the hall from the dungeon tiles on the classpath.
     *
     * @throws IllegalStateException if a tile image is missing or unreadable
     */
    TitleBackdrop() {
        int[][] ids = layout();
        TileImageSource tiles = loadTiles(ids);
        BufferedImage bright = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = bright.createGraphics();
        List<Point> flamePoints = new ArrayList<>();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            for (int row = 0; row < ids.length; row++) {
                for (int col = 0; col < ids[row].length; col++) {
                    graphics.drawImage(tiles.getImage(ids[row][col]), col * TILE, row * TILE,
                            TILE, TILE, null);
                    if (ids[row][col] == TORCH_TILE) {
                        flamePoints.add(new Point(col * TILE + FLAME_X * SCALE,
                                row * TILE + FLAME_Y * SCALE));
                    }
                }
            }
        } finally {
            graphics.dispose();
        }
        hall = new RescaleOp(DIM_SCALES, DIM_OFFSETS, null).filter(bright, null);
        flames = Collections.unmodifiableList(flamePoints);
    }

    /**
     * Draws the hall with its top-left corner at the origin.
     *
     * @param graphics where to draw
     */
    void draw(Graphics2D graphics) {
        graphics.drawImage(hall, 0, 0, null);
    }

    /**
     * Returns where each wall torch's flame is, so the light can flicker around it.
     *
     * @return the flames' centres in hall pixels, left to right; never empty
     */
    List<Point> flames() {
        return flames;
    }

    private static int[][] layout() {
        int[][] ids = new int[HALL.length][];
        for (int row = 0; row < HALL.length; row++) {
            String[] cells = HALL[row].trim().split("\\s+");
            ids[row] = new int[cells.length];
            for (int col = 0; col < cells.length; col++) {
                ids[row][col] = Integer.parseInt(cells[col]);
            }
        }
        return ids;
    }

    private static TileImageSource loadTiles(int[][] ids) {
        Map<Integer, String> paths = new HashMap<>();
        for (int[] row : ids) {
            for (int id : row) {
                paths.put(id, TILE_FOLDER + id + ".png");
            }
        }
        try {
            return new TileSprites(paths, SOURCE_TILE);
        } catch (IOException error) {
            throw new IllegalStateException("Could not build the title hall", error);
        }
    }
}
