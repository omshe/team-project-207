package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import data_access.InMemoryRunDataAccessObject;
import entity.Enemy;
import entity.EnemyWave;
import entity.Player;
import entity.RunSummary;
import entity.RunTimer;
import interface_adapter.cast_spell.CastSpellController;
import interface_adapter.enemy_wave.EnemyWaveController;
import interface_adapter.game.GameController;
import interface_adapter.game_over.EndRunController;
import interface_adapter.game_over.EndRunPresenter;
import interface_adapter.game_over.RunResultsState;
import interface_adapter.game_over.RunResultsViewModel;
import interface_adapter.run.RunTimingController;
import interface_adapter.screen.Screen;
import interface_adapter.screen.ScreenViewModel;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import javax.swing.JPanel;
import org.junit.jupiter.api.Test;
import use_case.end_run.EndRunInteractor;
import use_case.shared.RunTimingInteractor;
import view.KeyboardInput;

/**
 * Wires End a Run and run timing as each run does, and drives them through the game loop with a
 * fake clock: the tick the player falls shows the death screen with the same active time that
 * an unfinished save keeps, and the results Save Run Card will put on the card.
 */
class EndRunIntegrationTest {
    private static final long NANOS_PER_TICK = Duration.ofSeconds(1).toNanos() / 60;

    private final Player player = new Player(0, 0, 10, 1, 5);
    private final EnemyWave wave = new EnemyWave();
    private final AtomicLong now = new AtomicLong();
    private final RunResultsViewModel results = new RunResultsViewModel();
    private final ScreenViewModel screens = new ScreenViewModel(Screen.GAME);

    @Test
    void fallingShowsTheDeathScreenWithTheRunsResults() {
        RunTimer timer = new RunTimer(0);
        InMemoryRunDataAccessObject runData = new InMemoryRunDataAccessObject(player, wave, timer);
        GameLoop loop = loop(runData, timer);
        Enemy defeated = new Enemy(0, 0, 10, 10, 2);
        wave.startNextWave(List.of(defeated));
        defeated.defeat();
        loop.resume();
        play(loop, 65 * 60);
        assertEquals(Screen.GAME, screens.getActiveScreen());

        player.takeDamage(player.getMaxHealth());
        play(loop, 1);

        assertEquals(Screen.GAME_OVER, screens.getActiveScreen());
        RunResultsState shown = results.getState();
        assertEquals("110", shown.getScore());
        assertEquals("1", shown.getEnemiesDefeated());
        assertEquals("1m 05s", shown.getTimeSurvived());
        assertEquals("1", shown.getWavesCleared());

        RunSummary card = runData.getFinishedRun();
        play(loop, 1);
        assertSame(card, runData.getFinishedRun(), "the card's results never change");
        assertEquals(110, card.getScore());
    }

    @Test
    void pausedTimeNeverCounts() {
        RunTimer timer = new RunTimer(0);
        GameLoop loop = loop(new InMemoryRunDataAccessObject(player, wave, timer), timer);
        loop.resume();
        play(loop, 30 * 60);
        loop.pause();
        now.addAndGet(Duration.ofMinutes(5).toNanos());
        loop.resume();
        play(loop, 30 * 60);

        player.takeDamage(player.getMaxHealth());
        play(loop, 1);

        assertEquals("1m 00s", results.getState().getTimeSurvived());
    }

    @Test
    void continuedRunCountsTheTimeSavedWithIt() {
        RunTimer timer = new RunTimer(Duration.ofMinutes(3).toMillis());
        GameLoop loop = loop(new InMemoryRunDataAccessObject(player, wave, timer), timer);
        loop.resume();
        play(loop, 12 * 60);

        player.takeDamage(player.getMaxHealth());
        play(loop, 1);

        assertEquals("3m 12s", results.getState().getTimeSurvived());
    }

    private GameLoop loop(InMemoryRunDataAccessObject runData, RunTimer timer) {
        return new GameLoop(
                new GameController(input -> {}), null, null,
                new EnemyWaveController(input -> {}),
                new CastSpellController(input -> {}, () -> {}),
                new KeyboardInput(), new JPanel(),
                new RunTimingController(new RunTimingInteractor(player, timer, () -> now.get())),
                new EndRunController(new EndRunInteractor(runData,
                        new EndRunPresenter(results, screens))));
    }

    /** Runs ticks one game-loop tick of fake time apart. */
    private void play(GameLoop loop, int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            now.addAndGet(NANOS_PER_TICK);
            loop.tick();
        }
    }
}
