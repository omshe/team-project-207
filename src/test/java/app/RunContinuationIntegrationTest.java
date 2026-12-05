package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.CrystalBurstSpell;
import entity.DirtTileType;
import entity.Enemy;
import entity.EnemyProjectile;
import entity.FireballSpell;
import entity.Player;
import entity.RunProgress;
import entity.TileMap;
import entity.TileType;
import entity.WaterTileType;
import interface_adapter.cast_spell.CastSpellController;
import interface_adapter.load_run.LoadRunController;
import interface_adapter.load_run.LoadRunPresenter;
import interface_adapter.load_run.LoadRunViewModel;
import java.awt.event.KeyEvent;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import javax.swing.JPanel;
import org.junit.jupiter.api.Test;
import use_case.load_run.ContinueRunInteractor;
import use_case.load_run.LoadRunException;
import view.KeyboardInput;

/** Exercises fresh run assembly, shared entity references, and isolation from old casts. */
class RunContinuationIntegrationTest {
    private static final int WORLD_SIZE = 1000;
    private static final int MAXIMUM_HEALTH = 10;
    private static final int SAVED_HEALTH = 4;
    private static final int SAVED_WAVE = 7;
    private static final long SAVED_MILLIS = 123456;
    private static final long MILLION = 1_000_000;
    private static final int CAST_OFFSET = 100;
    private static final int KNOCKBACK_TICKS = 12;

    private final TileMap terrain =
            new TileMap(new TileType[][] {{new DirtTileType()}}, WORLD_SIZE);
    private final ProjectileConfiguration projectiles =
            Main.createProjectileConfiguration(new FireballSpell(), new CrystalBurstSpell());
    private final RunProgress saved =
            new RunProgress("run-1", SAVED_WAVE, SAVED_HEALTH, SAVED_MILLIS);
    private long now;

    @Test
    void continuesThroughTheUseCaseWithSavedValuesAndFreshWaveState() {
        RunRestoration restoration = new RunRestoration(progress -> restore(progress, terrain));
        LoadRunViewModel viewModel = new LoadRunViewModel();
        LoadRunController controller = new LoadRunController(new ContinueRunInteractor(
                () -> Optional.of(saved), restoration,
                new LoadRunPresenter(viewModel), MAXIMUM_HEALTH));

        controller.load();

        assertTrue(viewModel.getState().isAvailable());
        RunConfiguration run = restoration.getPreparedRun().orElseThrow();
        Player player = run.getSession().getPlayer();
        Player normal = Main.createSession("field", terrain).getPlayer();
        assertEquals(normal.getX(), player.getX());
        assertEquals(normal.getY(), player.getY());
        assertEquals(SAVED_HEALTH, run.getGameViewModel().getState().getPlayerHealth());
        assertEquals("Wave 7", run.getWaveViewModel().getState().getWaveLabel());
        assertTrue(run.getProgress().getCurrentProgress().isEmpty());
        assertTrue(run.getSession().getEnemyWave().getRemainingEnemies().isEmpty());
        GameLoop loop = run.createLoop(new KeyboardInput(), new JPanel());
        now = SAVED_MILLIS * MILLION;
        loop.resume();
        now += MILLION;
        loop.tick();
        loop.pause();

        RunProgress captured = run.getProgress().getCurrentProgress().orElseThrow();
        assertEquals("run-1", captured.getRunId());
        assertEquals(SAVED_WAVE, captured.getWaveNumber());
        assertEquals(SAVED_HEALTH, captured.getHealth());
        assertEquals(SAVED_MILLIS + 1, captured.getElapsedMillis());
        assertFalse(run.getSession().getEnemyWave().getActiveEnemies().isEmpty());
        assertEquals("", run.getWaveViewModel().getState().getHealText());
    }

    @Test
    void oldProjectilesQueuedCastsAndLateCallbacksCannotEnterTheNewRun() {
        RunConfiguration oldRun = restore(saved, terrain);
        GameLoop oldLoop = oldRun.createLoop(new KeyboardInput(), new JPanel());
        oldLoop.resume();
        Player oldPlayer = oldRun.getSession().getPlayer();
        CastSpellController oldCasting = oldRun.getCasting().getController();
        oldCasting.queueCast("fireball", oldPlayer.getX() + CAST_OFFSET, oldPlayer.getY());
        oldLoop.tick();
        assertFalse(oldRun.getCastViewModel().getState().getProjectiles().isEmpty());
        oldPlayer.knockBack(1, 0, CAST_OFFSET, KNOCKBACK_TICKS);
        oldRun.getSession().getEnemyWave().addEnemyProjectile(new EnemyProjectile(
                0, 0, 1, 1, 1, 0, 1));
        oldCasting.queueCast("fireball", WORLD_SIZE, WORLD_SIZE);
        oldLoop.stop();

        RunConfiguration continued = restore(saved, terrain);
        oldCasting.queueCast("fireball", WORLD_SIZE, WORLD_SIZE);
        GameLoop newLoop = continued.createLoop(new KeyboardInput(), new JPanel());
        newLoop.resume();
        newLoop.tick();

        assertNotSame(oldPlayer, continued.getSession().getPlayer());
        assertFalse(continued.getSession().getPlayer().isStunned());
        assertTrue(continued.getSession().getEnemyWave().getEnemyProjectiles().isEmpty());
        assertTrue(continued.getCastViewModel().getState().getProjectiles().isEmpty());
        assertEquals(SAVED_HEALTH, continued.getSession().getPlayer().getHealth());
    }

    @Test
    void movementWavesAndCastingShareTheRestoredEntities() {
        RunConfiguration run = restore(saved, terrain);
        Player player = run.getSession().getPlayer();
        final double previousX = player.getX();
        Enemy target = new Enemy("slime", player.getX() + CAST_OFFSET, player.getY(),
                player.getSize(), player.getSize(), 0, MAXIMUM_HEALTH);
        run.getSession().getEnemyWave().startNextWave(List.of(target));
        KeyboardInput keyboard = new KeyboardInput();
        JPanel panel = new JPanel();
        GameLoop loop = run.createLoop(keyboard, panel);
        loop.resume();
        keyboard.keyPressed(new KeyEvent(panel, KeyEvent.KEY_PRESSED, 0, 0, KeyEvent.VK_D, 'd'));
        final int previousHealth = target.getHealth();
        run.getCasting().getController().queueCast("chain_lightning",
                target.getHitbox().getCenterX(), target.getHitbox().getCenterY());
        player.takeDamage(1);

        loop.tick();

        assertTrue(player.getX() > previousX);
        assertEquals((int) player.getX(), run.getGameViewModel().getState().getPlayerX());
        assertEquals(player.getHealth(), run.getGameViewModel().getState().getPlayerHealth());
        assertEquals(player.getHealth(), run.getProgress().getCurrentProgress()
                .orElseThrow().getHealth());
        assertEquals(previousHealth - 2, target.getHealth());
        assertEquals(SAVED_WAVE, run.getSession().getEnemyWave().getWaveNumber());
    }

    @Test
    void rejectsBlockedSpawnWithoutExposingPartiallyPreparedRun() throws LoadRunException {
        final TileMap blocked = new TileMap(new TileType[][] {{new WaterTileType()}}, WORLD_SIZE);
        RunRestoration restoration = new RunRestoration(progress -> restore(progress, blocked));

        LoadRunException error = assertThrows(LoadRunException.class,
                () -> restoration.prepare(saved));

        assertTrue(error.getMessage().contains("starting position"));
        assertTrue(restoration.getPreparedRun().isEmpty());
    }

    private RunConfiguration restore(RunProgress progress, TileMap map) {
        return Main.createContinuedRun("field", map, progress, projectiles, 0,
                new Random(1), Main.createWaveRoster(new Random(1)), () -> now);
    }
}
