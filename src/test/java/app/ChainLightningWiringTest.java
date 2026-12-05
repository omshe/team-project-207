package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.BasicTileType;
import entity.CrystalBurstSpell;
import entity.Enemy;
import entity.EnemyWave;
import entity.FireballSpell;
import entity.Player;
import entity.TileMap;
import entity.TileType;
import interface_adapter.cast_spell.CastSpellController;
import interface_adapter.cast_spell.CastSpellViewModel;
import interface_adapter.cast_spell.SpellPathDisplayData;
import interface_adapter.game.GameViewModel;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import use_case.cast_spell.CastSpellInputData;
import view.ChainLightningCastInput;
import view.GamePanel;
import view.SpellPathLayer;
import view.SpellPathRenderer;

/** Checks production registration, numeric damage, camera capture and selected input mode. */
class ChainLightningWiringTest {
    @Test
    void registryIncludesInstantSpellWithoutChangingProjectileDefinitions() {
        ProjectileConfiguration projectiles = Main.createProjectileConfiguration(
                new FireballSpell(), new CrystalBurstSpell());
        CastSpellConfiguration casting = Main.createCastConfiguration(
                new Player(20, 20, 10, 4), new EnemyWave(), terrain(),
                new CastSpellViewModel(), projectiles);
        assertEquals(Set.of("fireball", "crystal_burst", "chain_lightning", "starburst"),
                casting.getAvailableSpellIds());
        assertEquals(Set.of("fireball", "crystal_burst"),
                projectiles.getCastDefinitions().keySet());
        assertThrows(UnsupportedOperationException.class,
                () -> casting.getAvailableSpellIds().clear());
    }

    @Test
    void queuedChainDealsItsDamageAndCoexistsWithBothProjectileSpells() {
        final Player player = new Player(20, 20, 10, 4);
        EnemyWave wave = new EnemyWave();
        List<Enemy> enemies = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            enemies.add(new Enemy(95 + 70 * i, 20, 10, 10, 0, 10));
        }
        enemies.add(new Enemy(695, 20, 10, 10, 0, 10));
        wave.startNextWave(enemies);
        CastSpellViewModel model = new CastSpellViewModel();
        CastSpellController controller = Main.createCastController(player, wave, terrain(), model,
                Main.createProjectileConfiguration(new FireballSpell(), new CrystalBurstSpell()));
        controller.queueCast("chain_lightning", 100, 25);
        controller.queueCast("fireball", 25, 1000);
        controller.queueCast("crystal_burst", 25, 1000);
        assertEquals(10, enemies.get(0).getHealth());
        controller.tick();
        assertEquals(1, model.getState().getAnimationTick());
        assertEquals(1, model.drainPaths().size());
        assertEquals(2, model.getState().getProjectiles().size());
        assertEquals("Cast Crystal Burst.", model.getState().getStatusMessage());
        // The game's chain stops after three mobs.
        for (int i = 0; i < 5; i++) {
            assertEquals(i < 3 ? 8 : 10, enemies.get(i).getHealth());
        }
        controller.tick();
        assertTrue(model.drainPaths().isEmpty());
        assertEquals(8, enemies.get(0).getHealth());
        assertEquals(10, enemies.get(4).getHealth());
    }

    @Test
    void gameLightningStopsAtTheMapsWalls() {
        TileType floor = new BasicTileType(1, true);
        TileType wall = new BasicTileType(2, false);
        // One row of 32-pixel tiles with a wall in the fourth column (x 96 to 128).
        TileMap walled = new TileMap(new TileType[][] {
                {floor, floor, floor, wall, floor, floor, floor, floor}}, 32);
        Enemy near = new Enemy(60, 10, 10, 10, 0, 10);
        Enemy pastWall = new Enemy(200, 10, 10, 10, 0, 10);
        EnemyWave wave = new EnemyWave();
        wave.startNextWave(List.of(near, pastWall));
        CastSpellViewModel model = new CastSpellViewModel();
        CastSpellController controller = Main.createCastController(new Player(10, 10, 10, 4),
                wave, walled, model,
                Main.createProjectileConfiguration(new FireballSpell(), new CrystalBurstSpell()));

        controller.queueCast("chain_lightning", 65, 15);
        controller.tick();
        assertEquals(8, near.getHealth());
        assertEquals(10, pastWall.getHealth());

        // Keep the visible enemy outside the 128-pixel radius of this blocked aim.
        controller.queueCast("chain_lightning", 205, 15);
        controller.tick();
        assertEquals(10, pastWall.getHealth());
        assertEquals("Walls or water block the lightning.",
                model.getState().getStatusMessage());
    }

    @Test
    void freshPressUsesDisplayedWorldAimDespiteLaterCameraMovement() throws Exception {
        List<CastSpellInputData> requests = new ArrayList<>();
        CastSpellController casts = new CastSpellController(requests::add, () -> {});
        SwingUtilities.invokeAndWait(() -> {
            GameViewModel game = new GameViewModel(
                    DrawingCaptureIntegrationTest.playerAt(240, 100));
            GamePanel panel = DrawingCaptureIntegrationTest.panel(game);
            panel.followPlayer();
            DrawingCaptureIntegrationTest.paintFrame(panel);
            PointerSurface surface = new PointerSurface();
            ChainLightningCastInput input = new ChainLightningCastInput(surface,
                    Main.pointerCast(panel, casts, "chain_lightning"));
            input.keyPressed(new KeyEvent(surface, KeyEvent.KEY_PRESSED, 0, 0,
                    KeyEvent.VK_F, 'f'));
            game.setState(DrawingCaptureIntegrationTest.playerAt(340, 200));
            DrawingCaptureIntegrationTest.paintFrame(panel);
        });
        assertTrue(requests.isEmpty());
        casts.tick();
        assertEquals(1, requests.size());
        assertEquals("chain_lightning", requests.get(0).getSpellId());
        assertEquals(230, requests.get(0).getTargetWorldX());
        assertEquals(112, requests.get(0).getTargetWorldY());
    }

    @Test
    void pathLayerReceivesExistingCameraTransformWithoutChangingCapturedPoints() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            GameViewModel game = new GameViewModel(
                    DrawingCaptureIntegrationTest.playerAt(240, 100));
            GamePanel panel = DrawingCaptureIntegrationTest.panel(game);
            CastSpellViewModel casts = new CastSpellViewModel();
            List<Double> origins = new ArrayList<>();
            SpellPathRenderer recorder = new SpellPathRenderer() {
                @Override
                public int getFrameCount() {
                    return 8;
                }

                @Override
                public void draw(Graphics2D graphics, SpellPathDisplayData path, int frame) {
                    origins.add(graphics.getTransform().getTranslateX());
                    assertEquals(220, path.getPoints().get(0).getX());
                }
            };
            panel.setSpellPathLayer(new SpellPathLayer(casts,
                    Map.of("chain_lightning", recorder)));
            casts.presentCast("Cast.", List.of(new SpellPathDisplayData("chain_lightning", List.of(
                    new SpellPathDisplayData.Point(220, 82),
                    new SpellPathDisplayData.Point(230, 92)))));
            panel.followPlayer();
            DrawingCaptureIntegrationTest.paintFrame(panel);
            game.setState(DrawingCaptureIntegrationTest.playerAt(340, 200));
            DrawingCaptureIntegrationTest.paintFrame(panel);
            assertEquals(List.of(-200.0, -300.0), origins);
        });
    }

    @Test
    void drawingModeKeepsShortcutsDisabledAndDevelopmentModeInstallsBoth() throws Exception {
        final String property = "spellbook.developmentCasting";
        final String previous = System.getProperty(property);
        try {
            SwingUtilities.invokeAndWait(() -> {
                System.clearProperty(property);
                GamePanel drawingPanel = DrawingCaptureIntegrationTest.panel();
                CastSpellController casts = new CastSpellController(input -> {}, () -> {});
                DrawingFeature drawing = DrawingFeature.installRecognition(drawingPanel,
                        new MouseAdapter() {}, Set.of("chain_lightning"), (id, x, y) -> {})
                        .orElseThrow();
                try {
                    assertFalse(Arrays.stream(drawingPanel.getKeyListeners()).anyMatch(
                            input -> input.getClass() == ChainLightningCastInput.class));
                } finally {
                    drawing.close();
                }
                System.setProperty(property, "true");
                GamePanel developmentPanel = DrawingCaptureIntegrationTest.panel();
                DrawingFeature.installRecognition(developmentPanel, new MouseAdapter() {},
                        Set.of("chain_lightning"), (id, x, y) -> {}).ifPresentOrElse(
                            ignored -> {
                                throw new AssertionError("Wrong input mode");
                            },
                            () -> Main.installDevelopmentSpellInputs(developmentPanel, casts,
                                    "crystal_burst", "chain_lightning"));
                assertEquals(2, developmentPanel.getKeyListeners().length);
                assertTrue(Arrays.stream(developmentPanel.getKeyListeners()).anyMatch(
                        input -> input.getClass() == ChainLightningCastInput.class));
            });
        } finally {
            if (previous == null) {
                System.clearProperty(property);
            } else {
                System.setProperty(property, previous);
            }
        }
    }

    static TileMap terrain() {
        return new TileMap(new TileType[][] {{new BasicTileType(1, true)}}, 2048);
    }

    private static final class PointerSurface extends JPanel {
        private PointerSurface() {
            setSize(960, 640);
        }

        @Override
        public boolean isFocusOwner() {
            return true;
        }

        @Override
        public Point getMousePosition() {
            return new Point(30, 40);
        }
    }
}
