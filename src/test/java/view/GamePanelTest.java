package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import interface_adapter.cast_spell.CastSpellViewModel;
import interface_adapter.enemy_wave.EnemyDisplayData;
import interface_adapter.enemy_wave.EnemyWaveState;
import interface_adapter.enemy_wave.EnemyWaveViewModel;
import interface_adapter.game.GameState;
import interface_adapter.game.GameViewModel;
import interface_adapter.game.PlayerAnimation;
import interface_adapter.map.MapState;
import interface_adapter.map.MapViewModel;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;

/** Checks the panel's layer order, state updates and listener lifecycle on Swing's thread. */
class GamePanelTest {
    @Test
    void scrollsTerrainAndMobsWhileTheWizardAndWaveHeadingStayInPlace() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            GameViewModel game = new GameViewModel(state(0, 0, 16));
            EnemyWaveViewModel waves = new EnemyWaveViewModel();
            waves.setState(new EnemyWaveState("Wave 1", "",
                    List.of(new EnemyDisplayData(40, 12, 56, 34, false, false, false, 0, 1, 1,
                            "slime", false, 0)), 0, List.of(), "", 0));
            EnemyWaveLayer mobs = new EnemyWaveLayer(waves, Map.of("slime", new SlimeSprite()),
                    new EnemyHealthBar(), new ArrowSprite());
            mobs.toggleHitboxOverlay();
            GamePanel panel = panel(game, 240, 200,
                    new MapLayer(loadedMap(), new MapRenderer(new RecordingImages())), mobs);
            panel.followPlayer();
            assertNull(panel.getDisplayedViewport());
            BufferedImage first = paint(panel);
            assertEquals(Color.GREEN.getRGB(), first.getRGB(133, 94));
            assertEquals(Color.CYAN.getRGB(), first.getRGB(152, 104));
            assertEquals(Color.WHITE.getRGB(), first.getRGB(120, 100));
            assertTrue(hasBadgeText(first));

            game.setState(state(32, 0, 16));
            BufferedImage next = paint(panel);
            assertEquals(Color.BLUE.getRGB(), next.getRGB(133, 94));
            assertEquals(Color.CYAN.getRGB(), next.getRGB(135, 104));
            assertEquals(Color.WHITE.getRGB(), next.getRGB(120, 100));
            assertTrue(hasBadgeText(next));
            assertEquals(Color.BLACK.getRGB(), next.getRGB(0, 0));
            panel.setSize(200, 160);
            assertNull(panel.getDisplayedViewport());
        });
    }

    @Test
    void drawsLoadedMapBehindThePlayerWithoutStretchingIt() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            MapViewModel map = loadedMap();
            GameViewModel game = new GameViewModel(state(32, 0, 16));
            MapRenderer renderer = new MapRenderer(new RecordingImages());
            GamePanel panel = panel(
                    game, 128, 96, new MapLayer(map, renderer), emptyEnemyLayer());

            BufferedImage image = paint(panel);

            assertEquals(Color.GREEN.getRGB(), image.getRGB(0, 0));
            assertEquals(Color.WHITE.getRGB(), image.getRGB(32, 0));
            assertEquals(Color.BLUE.getRGB(), image.getRGB(48, 0));
            assertEquals(Color.BLUE.getRGB(), image.getRGB(0, 32));
            assertEquals(Color.BLACK.getRGB(), image.getRGB(100, 80));
        });
    }

    @Test
    void drawsMapLoadedAfterThePanelWasConstructed() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            MapViewModel map = new MapViewModel();
            GameViewModel game = new GameViewModel(state(100, 80, 8));
            MapRenderer renderer = new MapRenderer(new RecordingImages());
            GamePanel panel = panel(
                    game, 128, 96, new MapLayer(map, renderer), emptyEnemyLayer());
            assertEquals(Color.BLACK.getRGB(), paint(panel).getRGB(0, 0));

            map.setState(new MapState(new int[][] {{0, 1}}, 32, ""));
            map.firePropertyChanged();

            assertEquals(Color.BLUE.getRGB(), paint(panel).getRGB(0, 0));
            assertEquals(Color.GREEN.getRGB(), paint(panel).getRGB(32, 0));
        });
    }

    @Test
    void movesThePlayerWithoutRedrawingTheMapTiles() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            RecordingImages sprites = new RecordingImages();
            GameViewModel game = new GameViewModel(state(0, 0, 16));
            GamePanel panel = panel(game, 128, 96,
                    new MapLayer(loadedMap(), new MapRenderer(sprites)), emptyEnemyLayer());
            paint(panel);

            game.setState(state(32, 0, 16));
            BufferedImage image = paint(panel);
            paint(panel);

            assertEquals(Color.GREEN.getRGB(), image.getRGB(0, 0));
            assertEquals(Color.WHITE.getRGB(), image.getRGB(32, 0));
            assertEquals(4, sprites.lookups);
        });
    }

    @Test
    void displaysAnErrorAboveThePlayerAndKeepsThePreviousBackground() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            MapViewModel map = loadedMap();
            MapRenderer renderer = new MapRenderer(new RecordingImages());
            GamePanel panel = panel(new GameViewModel(state(0, 0, 16)), 960, 96,
                    new MapLayer(map, renderer), emptyEnemyLayer());
            paint(panel);

            map.setState(new MapState(new int[][] {{1, 0}, {0, 1}}, 32, "Map unavailable."));
            BufferedImage failed = paint(panel);

            assertEquals("Map unavailable.", renderer.getErrorMessage());
            assertEquals(Color.BLACK.getRGB(), failed.getRGB(0, 0));
            assertEquals(Color.BLUE.getRGB(), failed.getRGB(0, 63));
            assertTrue(hasWhiteText(failed, 12, 12, 180, 32));

            map.setState(new MapState(new int[][] {{1, 0}, {0, 1}}, 32, ""));
            assertEquals(Color.WHITE.getRGB(), paint(panel).getRGB(0, 0));
        });
    }

    @Test
    void displaysRenderingErrorsWithoutDiscardingThePreviousMap() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            MapViewModel map = loadedMap();
            MapRenderer renderer = new MapRenderer(new RecordingImages());
            GamePanel panel = panel(new GameViewModel(state(100, 80, 8)), 960, 96,
                    new MapLayer(map, renderer), emptyEnemyLayer());
            paint(panel);

            map.setState(new MapState(new int[][] {{9}}, 32, ""));
            BufferedImage failed = paint(panel);

            assertTrue(renderer.getErrorMessage().contains("terrain ID: 9"));
            assertEquals(Color.BLUE.getRGB(), failed.getRGB(0, 63));
            assertTrue(hasWhiteText(failed, 12, 12, 200, 32));
        });
    }

    @Test
    void wrapsLongErrorMessagesOntoAdditionalLines() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            MapViewModel map = new MapViewModel();
            map.setState(new MapState(new int[0][0], 0,
                    "Unable to load map: unknown terrain at line 20, column 30.\n"
                            + "Please check the map."));
            GamePanel panel = panel(new GameViewModel(state(100, 100, 8)), 128, 128,
                    new MapLayer(map, new MapRenderer(new RecordingImages())), emptyEnemyLayer());

            BufferedImage image = paint(panel);

            assertTrue(hasWhiteText(image, 12, 12, 116, 32));
            assertTrue(hasWhiteText(image, 12, 32, 116, 80));
        });
    }

    @Test
    void subscribesOnlyWhileAttachedAndAllowsBackgroundNotifications() throws Exception {
        MapViewModel map = loadedMap();
        CountingPanel[] panel = new CountingPanel[1];
        int[] before = new int[1];
        SwingUtilities.invokeAndWait(() -> {
            panel[0] = new CountingPanel(new GameViewModel(state(0, 0, 16)),
                    new MapLayer(map, new MapRenderer(new RecordingImages())),
                    new EnemyWaveViewModel());
            panel[0].addNotify();
            before[0] = panel[0].repaints;
        });

        // This test thread is not the Swing event thread. repaint() remains safe to call here.
        map.firePropertyChanged();

        SwingUtilities.invokeAndWait(() -> {
            assertEquals(before[0] + 1, panel[0].repaints);
            panel[0].removeNotify();
            int detached = panel[0].repaints;
            map.firePropertyChanged();
            assertEquals(detached, panel[0].repaints);

            panel[0].addNotify();
            int reattached = panel[0].repaints;
            map.firePropertyChanged();
            assertEquals(reattached + 1, panel[0].repaints);
            panel[0].removeNotify();
        });
    }

    @Test
    void drawsUpdatedEnemiesAboveTerrainAndBelowThePlayer() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            EnemyWaveViewModel enemies = new EnemyWaveViewModel();
            CountingPanel panel = new CountingPanel(new GameViewModel(state(16, 32, 16)),
                    new MapLayer(loadedMap(), new MapRenderer(new RecordingImages())), enemies);
            final BufferedImage before = paint(panel);
            int repaintCount = panel.repaints;

            enemies.setState(new EnemyWaveState("", "",
                    List.of(new EnemyDisplayData(0, 32, 56, 34, false, false, false, 0, 1, 1,
                            "slime", false, 0)), 0, List.of(), "", 0));

            assertEquals(repaintCount + 1, panel.repaints);
            BufferedImage after = paint(panel);
            assertEquals(Color.GREEN.getRGB(), after.getRGB(0, 0));
            for (int y = 32; y < 48; y++) {
                for (int x = 16; x < 32; x++) {
                    assertEquals(Color.WHITE.getRGB(), after.getRGB(x, y));
                }
            }
            int changedPixels = 0;
            for (int y = 48; y < 64; y++) {
                for (int x = 0; x < 56; x++) {
                    if (before.getRGB(x, y) != after.getRGB(x, y)) {
                        changedPixels++;
                    }
                }
            }
            assertTrue(changedPixels > 0, "Slime pixels should appear above the terrain.");
        });
    }

    @Test
    void arenaLooksTheSameOnceThePlayerIsDefeated() throws Exception {
        // The death screen dims the arena from its own overlay, so the arena itself (which is
        // also the run card's background) is drawn without any shading.
        SwingUtilities.invokeAndWait(() -> {
            GameViewModel game = new GameViewModel(state(0, 0, 16));
            GamePanel panel = panel(game, 128, 96,
                    new MapLayer(loadedMap(), new MapRenderer(new RecordingImages())),
                    emptyEnemyLayer());
            assertEquals(Color.BLUE.getRGB(), paint(panel).getRGB(20, 40));

            game.setState(new GameState(0, 0, 16, PlayerAnimation.IDLE, false, 0, 0, 10));

            assertEquals(Color.BLUE.getRGB(), paint(panel).getRGB(20, 40));
        });
    }

    private static GameState state(int x, int y, int size) {
        return new GameState(x, y, size, PlayerAnimation.IDLE, false, 0, 10, 10);
    }

    private static GamePanel panel(GameViewModel game, int width, int height,
                                  MapLayer map, EnemyWaveLayer enemies) {
        return new GamePanel(game, new BoxPlayerSprite(), map, enemies,
                emptyProjectileLayer(), new NoHud(), new HealEffectSprite(), width, height);
    }

    private static ProjectileLayer emptyProjectileLayer() {
        return new ProjectileLayer(new CastSpellViewModel(), Map.of());
    }

    private static EnemyWaveLayer emptyEnemyLayer() {
        return new EnemyWaveLayer(new EnemyWaveViewModel(), Map.of("slime", new SlimeSprite()),
                new EnemyHealthBar(), new ArrowSprite());
    }

    private static MapViewModel loadedMap() {
        MapViewModel model = new MapViewModel();
        model.setState(new MapState(new int[][] {{1, 0}, {0, 1}}, 32, ""));
        return model;
    }

    private static BufferedImage paint(GamePanel panel) {
        panel.setSize(panel.getPreferredSize());
        BufferedImage image = new BufferedImage(
                panel.getWidth(), panel.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        try {
            panel.paint(graphics);
        } finally {
            graphics.dispose();
        }
        return image;
    }

    private static boolean hasWhiteText(BufferedImage image,
                                        int left, int top, int right, int bottom) {
        for (int y = top; y < bottom; y++) {
            for (int x = left; x < right; x++) {
                if (image.getRGB(x, y) == Color.WHITE.getRGB()) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Whether the wave badge's cream lettering shows in its place under the health bar. */
    private static boolean hasBadgeText(BufferedImage image) {
        int badgeColor = new Color(255, 236, 200).getRGB();
        int right = Math.min(image.getWidth(), EnemyWaveLayer.BADGE_LEFT + 80);
        for (int y = EnemyWaveLayer.BADGE_BASELINE - 16; y <= EnemyWaveLayer.BADGE_BASELINE;
                y++) {
            for (int x = EnemyWaveLayer.BADGE_LEFT; x < right; x++) {
                if (image.getRGB(x, y) == badgeColor) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Uses a solid player to test layer order independently of animation artwork. */
    private static final class BoxPlayerSprite extends PlayerSprite {
        private BoxPlayerSprite() {
            super(new EnumMap<PlayerAnimation, SpriteAnimation>(PlayerAnimation.class),
                    1, 1, 0, 0);
        }

        @Override
        public void draw(Graphics2D graphics, GameState state) {
            Graphics2D copy = (Graphics2D) graphics.create();
            try {
                copy.setColor(Color.WHITE);
                copy.fillRect(state.getPlayerX(), state.getPlayerY(),
                        state.getPlayerSize(), state.getPlayerSize());
            } finally {
                copy.dispose();
            }
        }
    }

    /** Draws no health HUD, so layer-order checks can use the top-left pixels. */
    private static final class NoHud extends PlayerHealthHud {
        @Override
        public void draw(Graphics2D graphics, GameState state) {
            // Intentionally empty: these tests are about the other layers.
        }
    }

    /** Records repaint requests to check listener registration without opening a window. */
    private static final class CountingPanel extends GamePanel {
        private int repaints;

        private CountingPanel(GameViewModel game, MapLayer layer, EnemyWaveViewModel enemies) {
            super(game, new BoxPlayerSprite(), layer,
                    new EnemyWaveLayer(enemies, Map.of("slime", new SlimeSprite()),
                            new EnemyHealthBar(), new ArrowSprite()),
                    emptyProjectileLayer(), new NoHud(), new HealEffectSprite(), 128, 96);
        }

        @Override
        public void repaint() {
            repaints++;
            super.repaint();
        }
    }

    /** Supplies fixed images and counts lookups to detect unnecessary map redraws. */
    private static final class RecordingImages implements TileImageSource {
        private final Map<Integer, BufferedImage> images = Map.of(
                0, solid(Color.BLUE), 1, solid(Color.GREEN));
        private int lookups;

        @Override
        public BufferedImage getImage(int tileId) {
            lookups++;
            BufferedImage image = images.get(tileId);
            if (image == null) {
                throw new IllegalArgumentException(
                        "No tile image configured for terrain ID: " + tileId);
            }
            return image;
        }

        private static BufferedImage solid(Color color) {
            BufferedImage image = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
            Graphics2D graphics = image.createGraphics();
            try {
                graphics.setColor(color);
                graphics.fillRect(0, 0, 32, 32);
            } finally {
                graphics.dispose();
            }
            return image;
        }
    }
}
