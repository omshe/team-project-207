package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import data_access.FileRunProgressDataAccessObject;
import entity.CrystalBurstSpell;
import entity.DirtTileType;
import entity.Enemy;
import entity.EnemyProjectile;
import entity.EnemyWave;
import entity.FireballSpell;
import entity.Player;
import entity.RunProgress;
import entity.TileMap;
import entity.TileType;
import interface_adapter.load_run.LoadRunPresenter;
import interface_adapter.load_run.LoadRunViewModel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Optional;
import java.util.Queue;
import java.util.Random;
import javax.swing.JPanel;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import use_case.load_run.ActivateContinuedRunInteractor;
import use_case.load_run.LoadRunInputData;
import use_case.load_run.LoadRunInteractor;
import use_case.save_run.DefeatCleanupInteractor;
import use_case.save_run.DefeatCleanupOutputBoundary;
import use_case.save_run.ExitRunInteractor;
import use_case.save_run.ExitRunOutputBoundary;
import use_case.shared.RunActivationInterface;
import view.KeyboardInput;

/** Verifies full save/restore lifecycles with real files, gameplay, and a deterministic clock. */
class RunLifecycleIntegrationTest {
    private static final int WORLD_SIZE = 1000;
    private static final int MAXIMUM_HEALTH = 10;
    private static final int SAVED_HEALTH = 4;
    private static final int SAVED_WAVE = 7;
    private static final int KNOCKBACK_TICKS = 12;
    private static final long SAVED_MILLIS = 123456;
    private static final long FIRST_PLAY_MILLIS = 1000;
    private static final long SECOND_PLAY_MILLIS = 500;
    private static final long STOPPED_MILLIS = 3600000;
    private static final long NANOS_PER_MILLI = 1000000;

    @TempDir
    private Path projectDirectory;

    private final TileMap terrain = new TileMap(
            new TileType[][] {{new DirtTileType()}}, WORLD_SIZE);
    private final ProjectileConfiguration projectiles = Main.createProjectileConfiguration(
            new FireballSpell(), new CrystalBurstSpell());
    private final RunProgress original = new RunProgress(
            "same-run", SAVED_WAVE, SAVED_HEALTH, SAVED_MILLIS);
    private final Queue<Runnable> defeatEvents = new ArrayDeque<>();
    private long now;

    @Test
    void roundTripRetainsExactHealthAndActiveTimeWithFreshCombatState() throws Exception {
        Session first = new Session(configuration(original));
        first.loop.resume();
        Player player = first.run.getSession().getPlayer();
        player.move(1, 0, terrain);
        player.takeDamage(1);
        first.run.getCasting().getController().queueCast("fireball", WORLD_SIZE, WORLD_SIZE);
        first.run.getCasting().getController().queueCast("starburst", WORLD_SIZE, WORLD_SIZE);
        advance(FIRST_PLAY_MILLIS);
        first.loop.tick();
        int fullWaveSize = first.run.getSession().getEnemyWave().getActiveEnemies().size();
        assertTrue(fullWaveSize > 0);
        first.run.getSession().getEnemyWave().getActiveEnemies().get(0).takeDamage(1);
        first.run.getSession().getEnemyWave().addEnemyProjectile(
                new EnemyProjectile(0, 0, 1, 1, 1, 0, 1));
        player.knockBack(1, 0, 1, KNOCKBACK_TICKS);
        assertFalse(first.run.getCastViewModel().getState().getProjectiles().isEmpty());
        assertFalse(first.run.getCastViewModel().getState().getMeteorShowers().isEmpty());
        first.run.getCasting().getController().queueCast("fireball", WORLD_SIZE, WORLD_SIZE);
        first.run.getCasting().getController().queueCast("starburst", WORLD_SIZE, WORLD_SIZE);
        first.loop.pause();
        advance(STOPPED_MILLIS);

        exit(first);

        RunProgress written = storage().load().orElseThrow();
        assertEquals(SAVED_MILLIS + FIRST_PLAY_MILLIS, written.getElapsedMillis());
        assertEquals(SAVED_HEALTH - 1, written.getHealth());
        advance(STOPPED_MILLIS);
        Session continued = continueSaved();
        Player restored = continued.run.getSession().getPlayer();
        Player normalSpawn = Main.createSession("field", terrain).getPlayer();
        assertNotSame(player, restored);
        assertEquals(normalSpawn.getX(), restored.getX());
        assertEquals(normalSpawn.getY(), restored.getY());
        assertFalse(restored.isStunned());
        first.run.getCasting().getController().queueCast("fireball", WORLD_SIZE, WORLD_SIZE);
        first.run.getCasting().getController().queueCast("starburst", WORLD_SIZE, WORLD_SIZE);
        continued.loop.resume();
        advance(SECOND_PLAY_MILLIS);
        continued.loop.tick();

        assertEquals(SAVED_WAVE, continued.run.getSession().getEnemyWave().getWaveNumber());
        assertEquals(fullWaveSize,
                continued.run.getSession().getEnemyWave().getActiveEnemies().size());
        for (Enemy enemy : continued.run.getSession().getEnemyWave().getActiveEnemies()) {
            assertEquals(enemy.getMaxHealth(), enemy.getHealth());
        }
        assertTrue(continued.run.getSession().getEnemyWave().getEnemyProjectiles().isEmpty());
        assertTrue(continued.run.getCastViewModel().getState().getProjectiles().isEmpty());
        assertTrue(continued.run.getCastViewModel().getState().getMeteorShowers().isEmpty());
        assertTrue(continued.run.getCastViewModel().drainMeteorImpacts().isEmpty());
        assertEquals("", continued.run.getWaveViewModel().getState().getHealText());
        exit(continued);

        RunProgress secondSave = storage().load().orElseThrow();
        assertEquals(original.getRunId(), secondSave.getRunId());
        assertEquals(SAVED_HEALTH - 1, secondSave.getHealth());
        assertEquals(SAVED_MILLIS + FIRST_PLAY_MILLIS + SECOND_PLAY_MILLIS,
                secondSave.getElapsedMillis());
    }

    @ParameterizedTest
    @CsvSource({"7, false, 7, 4", "7, true, 8, 5", "5, false, 5, 4", "5, true, 6, 7"})
    void savesConsistentWaveAndHealthOnEitherSideOfTransition(
            int initialWave, boolean transitionCompleted, int expectedWave, int expectedHealth)
            throws Exception {
        Session first = new Session(configuration(new RunProgress(original.getRunId(),
                initialWave, SAVED_HEALTH, SAVED_MILLIS)));
        first.loop.resume();
        first.loop.tick();
        EnemyWave wave = first.run.getSession().getEnemyWave();
        for (Enemy enemy : wave.getRemainingEnemies()) {
            enemy.defeat();
        }
        if (transitionCompleted) {
            first.loop.tick();
        }

        exit(first);

        RunProgress written = storage().load().orElseThrow();
        assertEquals(expectedWave, written.getWaveNumber());
        assertEquals(expectedHealth, written.getHealth());
        Session continued = continueSaved();
        continued.loop.resume();
        continued.loop.tick();
        assertEquals(expectedWave, continued.run.getSession().getEnemyWave().getWaveNumber());
        assertEquals(expectedHealth, continued.run.getSession().getPlayer().getHealth());
        assertEquals("", continued.run.getWaveViewModel().getState().getHealText());
        exit(continued);
    }

    @ParameterizedTest
    @ValueSource(ints = {5, 10})
    void bossWaveRestartsWithFreshBossAndAwardsItsHealOnlyAfterClearing(int waveNumber)
            throws Exception {
        Session first = new Session(configuration(new RunProgress(original.getRunId(),
                waveNumber, SAVED_HEALTH, SAVED_MILLIS)));
        first.loop.resume();
        first.loop.tick();
        Enemy oldBoss = bossIn(first);
        final int bossHealth = oldBoss.getMaxHealth();
        oldBoss.takeDamage(1);
        oldBoss.enrage(1);
        exit(first);

        Session continued = continueSaved();
        continued.loop.resume();
        continued.loop.tick();

        Enemy newBoss = bossIn(continued);
        assertNotSame(oldBoss, newBoss);
        assertEquals(bossHealth, newBoss.getHealth());
        assertFalse(newBoss.isEnraged());
        assertEquals(waveNumber, continued.run.getSession().getEnemyWave().getWaveNumber());
        assertEquals(SAVED_HEALTH, continued.run.getSession().getPlayer().getHealth());
        assertEquals("", continued.run.getWaveViewModel().getState().getHealText());
        for (Enemy enemy : continued.run.getSession().getEnemyWave().getActiveEnemies()) {
            enemy.defeat();
        }
        continued.loop.tick();

        assertEquals(waveNumber + 1, continued.run.getSession().getEnemyWave().getWaveNumber());
        assertEquals(SAVED_HEALTH + Main.createWerebear().getClearHeal(),
                continued.run.getSession().getPlayer().getHealth());
        exit(continued);
    }

    private Enemy bossIn(Session session) {
        return session.run.getSession().getEnemyWave().getActiveEnemies().stream()
                .filter(enemy -> "werebear".equals(enemy.getTypeId())).findFirst().orElseThrow();
    }

    @Test
    void defeatRemovesThePreviousSaveAndFreshLaunchCannotContinue() throws Exception {
        storage().save(original);
        Session continued = continueSaved();
        continued.loop.resume();
        continued.loop.tick();
        continued.run.getSession().getPlayer().takeDamage(MAXIMUM_HEALTH);
        continued.loop.tick();
        continued.loop.tick();
        assertEquals(1, defeatEvents.size());
        assertTrue(Files.exists(projectDirectory.resolve("saves/progress.json")));

        defeatEvents.remove().run();
        exit(continued);

        assertTrue(storage().load().isEmpty());
        LoadRunViewModel availability = new LoadRunViewModel();
        new LoadRunInteractor(storage(), new LoadRunPresenter(availability), MAXIMUM_HEALTH)
                .execute(new LoadRunInputData());
        assertFalse(availability.getState().isAvailable());
        assertTrue(defeatEvents.isEmpty());
    }

    private RunConfiguration configuration(RunProgress progress) {
        return new RunConfiguration(progress.getRunId(), progress.getElapsedMillis(),
                Main.createRestoredSession("field", terrain, progress), terrain, projectiles,
                0, new Random(1), Main.createWaveRoster(new Random(1)), () -> now,
                () -> defeatEvents.add(() -> new DefeatCleanupInteractor(storage(),
                        new CleanupOutput()).execute()));
    }

    private Session continueSaved() {
        RunRestoration restoration = new RunRestoration(progress -> configuration(progress));
        SessionActivation activation = new SessionActivation(restoration);
        LoadRunViewModel loaded = new LoadRunViewModel();
        new ActivateContinuedRunInteractor(storage(), restoration, activation,
                new LoadRunPresenter(loaded), MAXIMUM_HEALTH).execute(new LoadRunInputData());
        assertTrue(loaded.getState().isAvailable(), loaded.getState().getMessage());
        return activation.active;
    }

    private void exit(Session session) {
        ExitOutput output = new ExitOutput();
        new ExitRunInteractor(() -> session.freeze(), storage(), storage(), output, MAXIMUM_HEALTH)
                .execute();
        assertNull(output.error);
        assertTrue(output.closed);
        session.loop.stop();
    }

    private FileRunProgressDataAccessObject storage() {
        return new FileRunProgressDataAccessObject(projectDirectory);
    }

    private void advance(long millis) {
        now += millis * NANOS_PER_MILLI;
    }

    /** Attaches an actual loop without starting its background scheduler. */
    private static final class Session {
        private final RunConfiguration run;
        private final GameLoop loop;

        private Session(RunConfiguration run) {
            this.run = run;
            loop = run.createLoop(new KeyboardInput(), new JPanel());
        }

        private Optional<RunProgress> freeze() {
            loop.pause();
            run.getCasting().getController().closeInput();
            return run.getProgress().getCurrentProgress();
        }
    }

    /** Activates the prepared gameplay without requiring a visible window. */
    private static final class SessionActivation implements RunActivationInterface {
        private final RunRestoration restoration;
        private Session active;

        private SessionActivation(RunRestoration restoration) {
            this.restoration = restoration;
        }

        @Override
        public boolean hasActiveRun() {
            return active != null;
        }

        @Override
        public void activate() {
            active = new Session(restoration.getPreparedRun().orElseThrow());
        }
    }

    /** Records whether storage allowed the application to close. */
    private static final class ExitOutput implements ExitRunOutputBoundary {
        private boolean closed;
        private String error;

        @Override
        public void prepareWorkingView() {
            closed = false;
        }

        @Override
        public void prepareSuccessView() {
            closed = true;
        }

        @Override
        public void prepareFailView(String message) {
            error = message;
        }
    }

    /** Asserts that the real removal operation reports its observed result. */
    private final class CleanupOutput implements DefeatCleanupOutputBoundary {
        @Override
        public void prepareSuccessView() {
            assertFalse(Files.exists(projectDirectory.resolve("saves/progress.json")));
        }

        @Override
        public void prepareFailView(String message) {
            throw new AssertionError(message);
        }
    }
}
