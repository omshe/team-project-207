package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import interface_adapter.game.GameViewModel;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import view.GamePanel;
import view.MeteorShowerLayer;
import view.MeteorShowerSprite;

/** Exercises the production registry, shared queue, all four spells and world rendering. */
class MeteorShowerWiringTest {
    @Test
    void combinedRegistryIncludesMeteorWithoutChangingProjectileRegistrations() {
        ProjectileConfiguration projectiles = Main.createProjectileConfiguration(
                new FireballSpell(), new CrystalBurstSpell());
        CastSpellConfiguration casting = Main.createCastConfiguration(
                new Player(20, 20, 10, 4), new EnemyWave(), ChainLightningWiringTest.terrain(),
                new CastSpellViewModel(), projectiles);
        assertEquals(Set.of("fireball", "crystal_burst", "chain_lightning", "starburst"),
                casting.getAvailableSpellIds());
        assertEquals(Set.of("fireball", "crystal_burst"),
                projectiles.getCastDefinitions().keySet());
    }

    @Test
    void allFourSpellsCoexistWithoutLosingPathsOrAddingEarlyMeteorDamage() {
        final Player player = new Player(20, 20, 10, 4);
        final EnemyWave wave = new EnemyWave();
        List<Enemy> enemies = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            enemies.add(new Enemy(95 + 70 * i, 20, 10, 10, 0, 20));
        }
        Enemy meteorTarget = new Enemy(925, 980, 10, 10, 0, 20);
        Enemy outside = new Enemy(1290, 1020, 10, 10, 0, 20);
        enemies.add(meteorTarget);
        enemies.add(outside);
        wave.startNextWave(enemies);
        CastSpellViewModel model = new CastSpellViewModel();
        CastSpellController controller = Main.createCastController(player, wave,
                ChainLightningWiringTest.terrain(), model,
                Main.createProjectileConfiguration(new FireballSpell(), new CrystalBurstSpell()));
        controller.queueCast("chain_lightning", 100, 25);
        controller.queueCast("fireball", 25, 1900);
        controller.queueCast("crystal_burst", 25, 1900);
        controller.queueCast("starburst", 1000, 1000);
        controller.tick();
        // The lightning chain's first target loses lightning's 2 damage straight away.
        assertEquals(18, enemies.get(0).getHealth());
        assertEquals(20, meteorTarget.getHealth());
        assertEquals(2, model.getState().getProjectiles().size());
        assertEquals(1, model.getState().getMeteorShowers().size());
        assertEquals(240, model.getState().getMeteorShowers().get(0).getRadius());
        assertEquals("Cast Meteor Shower.", model.getState().getStatusMessage());
        assertEquals(1, model.getState().getAnimationTick());
        assertEquals(1, model.getState().getMeteorAnimationTick());
        for (int i = 1; i <= 360; i++) {
            controller.tick();
        }
        assertTrue(model.getState().getMeteorShowers().isEmpty());
        assertTrue(meteorTarget.getHealth() <= 18);
        assertEquals(20, outside.getHealth());
        assertEquals(24, model.drainMeteorImpacts().size());
        assertEquals(1, model.drainPaths().size());
        assertTrue(model.drainImpacts().isEmpty());
        assertEquals(361, model.getState().getAnimationTick());
        assertEquals(361, model.getState().getMeteorAnimationTick());
    }

    @Test
    void controllerRetainsOldConstructorAndOrdersMeteorAfterProjectiles() {
        List<String> order = new ArrayList<>();
        CastSpellController controller = new CastSpellController(
                input -> order.add(input.getSpellId()), () -> order.add("projectiles"),
                () -> order.add("meteors"));
        controller.queueCast("chain_lightning", 1, 2);
        controller.queueCast("starburst", 3, 4);
        controller.tick();
        assertEquals(List.of("chain_lightning", "starburst", "projectiles", "meteors"), order);
        AtomicInteger calls = new AtomicInteger();
        new CastSpellController(input -> calls.incrementAndGet(),
                () -> calls.incrementAndGet()).tick();
        assertEquals(1, calls.get());
    }

    @Test
    void meteorLayerUsesExistingCameraTransformWithoutChangingCapturedGeometry() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            GameViewModel game = new GameViewModel(
                    DrawingCaptureIntegrationTest.playerAt(240, 100));
            GamePanel panel = DrawingCaptureIntegrationTest.panel(game);
            panel.setSize(960, 640);
            CastSpellViewModel model = new CastSpellViewModel();
            panel.followPlayer();
            final BufferedImage before = capture(panel);
            model.updateMeteorShowers(1, List.of(), List.of(
                    new interface_adapter.cast_spell.MeteorImpactDisplayData(0, 350, 200)));
            panel.setMeteorShowerLayer(new MeteorShowerLayer(model, new MeteorShowerSprite()));
            BufferedImage image = capture(panel);
            assertEquals(582, panel.getDisplayedViewport().toScreenX(350));
            assertEquals(412, panel.getDisplayedViewport().toScreenY(200));
            assertTrue(changed(before, image, 562, 392, 40, 40));
            assertFalse(changed(before, image, 850, 500, 40, 40));
            assertTrue(model.drainMeteorImpacts().isEmpty());
            assertEquals(1, model.getState().getMeteorAnimationTick());
        });
    }

    @Test
    void blockedTerrainDoesNotInterceptLandingsOrChangeItsTileDefinition() {
        TileType wall = new BasicTileType(9, false);
        TileMap terrain = new TileMap(new TileType[][] {{wall}}, 2048);
        EnemyWave wave = new EnemyWave();
        Enemy target = new Enemy(425, 310, 10, 10, 0, 20);
        wave.startNextWave(List.of(target));
        CastSpellViewModel model = new CastSpellViewModel();
        CastSpellController controller = Main.createCastController(new Player(0, 0, 48, 4), wave,
                terrain, model, Main.createProjectileConfiguration(new FireballSpell(),
                        new CrystalBurstSpell()));
        controller.queueCast("starburst", 500, 325);
        for (int i = 0; i <= 360; i++) {
            controller.tick();
        }
        assertEquals(24, model.drainMeteorImpacts().size());
        assertTrue(target.getHealth() < 20);
        assertFalse(wall.isWalkable());
    }

    private static BufferedImage capture(GamePanel panel) {
        BufferedImage image = new BufferedImage(panel.getWidth(), panel.getHeight(),
                BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        try {
            panel.paint(graphics);
        } finally {
            graphics.dispose();
        }
        return image;
    }

    private static boolean changed(BufferedImage before, BufferedImage after,
                                   int x, int y, int width, int height) {
        for (int row = y; row < y + height; row++) {
            for (int column = x; column < x + width; column++) {
                if (before.getRGB(column, row) != after.getRGB(column, row)) {
                    return true;
                }
            }
        }
        return false;
    }
}
