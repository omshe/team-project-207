package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.Enemy;
import entity.EnemyWave;
import entity.Player;
import entity.RunProgress;
import entity.RunTimer;
import entity.TestTerrain;
import entity.TileMap;
import interface_adapter.cast_spell.CastSpellController;
import interface_adapter.enemy_wave.EnemyWaveController;
import interface_adapter.game.GameController;
import interface_adapter.run.RunTimingController;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicLong;
import javax.swing.JPanel;
import org.junit.jupiter.api.Test;
import use_case.save_run.CurrentRunProgress;
import use_case.shared.RunTimingInteractor;
import view.KeyboardInput;

/** Verifies loop notifications and snapshots taken after an in-progress tick has completed. */
class RunTimingLoopTest {
    private static final TileMap OPEN_GROUND = TestTerrain.openGround(1, 1);
    private static final int MAXIMUM_HEALTH = 10;
    private static final int SAVED_HEALTH = 4;
    private static final int SAVED_WAVE = 7;
    private static final long MILLION = 1_000_000;
    private static final long TIMEOUT_MILLIS = 2000;
    private static final long BLOCK_CHECK_MILLIS = 50;

    @Test
    void stopsCountingOnTheDefeatingTickAndExcludesLaterPauseTime() {
        Player player = new Player(0, 0, 1, 1, MAXIMUM_HEALTH);
        RunTimer timer = new RunTimer(0);
        AtomicLong now = new AtomicLong();
        GameLoop loop = new GameLoop(
                new GameController(input -> player.move(0, 0, OPEN_GROUND)),
                new EnemyWaveController(input -> player.takeDamage(MAXIMUM_HEALTH)),
                new CastSpellController(input -> player.takeDamage(0),
                        () -> player.move(0, 0, OPEN_GROUND)),
                new KeyboardInput(), new JPanel(), new RunTimingController(
                        new RunTimingInteractor(player, timer, () -> now.get())));
        loop.resume();
        now.set(MILLION);
        loop.tick();
        now.set(TIMEOUT_MILLIS * MILLION);
        loop.tick();
        loop.pause();
        loop.resume();
        loop.tick();

        assertEquals(1, timer.getElapsedMillis());
    }

    @Test
    void pauseWaitsForWholeTickBeforeCapturingWaveHealthAndTime() throws Exception {
        Player player = new Player(0, 0, 1, 1, MAXIMUM_HEALTH, SAVED_HEALTH);
        EnemyWave wave = new EnemyWave(SAVED_WAVE);
        Enemy enemy = new Enemy(0, 0, 1, 1, 0);
        wave.startNextWave(List.of(enemy));
        wave.removeEnemy(enemy);
        RunTimer timer = new RunTimer(0);
        CurrentRunProgress progress = new CurrentRunProgress("run-1", player, wave, timer);
        AtomicLong now = new AtomicLong();
        CountDownLatch insideTick = new CountDownLatch(1);
        CountDownLatch finishTick = new CountDownLatch(1);
        CountDownLatch pauseRequested = new CountDownLatch(1);
        GameLoop loop = new GameLoop(new GameController(input -> {
            player.heal(1);
            insideTick.countDown();
            await(finishTick);
        }), new EnemyWaveController(input -> wave.startNextWave(List.of(enemy))),
                new CastSpellController(input -> player.move(0, 0, OPEN_GROUND),
                        () -> now.set(MILLION)),
                new KeyboardInput(), new JPanel(), new RunTimingController(
                        new RunTimingInteractor(player, timer, () -> now.get())));
        loop.resume();
        ExecutorService workers = Executors.newFixedThreadPool(2);
        try {
            final Future<?> tick = workers.submit(() -> loop.tick());
            assertTrue(insideTick.await(TIMEOUT_MILLIS, TimeUnit.MILLISECONDS));
            Future<RunProgress> snapshot = workers.submit(() -> {
                pauseRequested.countDown();
                loop.pause();
                return progress.getCurrentProgress().orElseThrow();
            });
            assertTrue(pauseRequested.await(TIMEOUT_MILLIS, TimeUnit.MILLISECONDS));
            assertThrows(TimeoutException.class,
                    () -> snapshot.get(BLOCK_CHECK_MILLIS, TimeUnit.MILLISECONDS));
            finishTick.countDown();
            tick.get(TIMEOUT_MILLIS, TimeUnit.MILLISECONDS);
            RunProgress captured = snapshot.get(TIMEOUT_MILLIS, TimeUnit.MILLISECONDS);

            assertEquals(SAVED_WAVE + 1, captured.getWaveNumber());
            assertEquals(SAVED_HEALTH + 1, captured.getHealth());
            assertEquals(1, captured.getElapsedMillis());
            now.set(TIMEOUT_MILLIS * MILLION);
            loop.tick();
            assertEquals(1, progress.getCurrentProgress().orElseThrow().getElapsedMillis());
        } finally {
            finishTick.countDown();
            workers.shutdownNow();
        }
    }

    private static void await(CountDownLatch latch) {
        try {
            assertTrue(latch.await(TIMEOUT_MILLIS, TimeUnit.MILLISECONDS));
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw new AssertionError(error);
        }
    }
}
