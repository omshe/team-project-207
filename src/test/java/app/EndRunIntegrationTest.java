package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import data_access.InMemoryRunDataAccessObject;
import entity.Enemy;
import entity.EnemyWave;
import entity.Player;
import entity.RunSummary;
import interface_adapter.cast_spell.CastSpellController;
import interface_adapter.enemy_wave.EnemyWaveController;
import interface_adapter.game.GameController;
import interface_adapter.game_over.EndRunController;
import interface_adapter.game_over.EndRunPresenter;
import interface_adapter.game_over.RunResultsState;
import interface_adapter.game_over.RunResultsViewModel;
import interface_adapter.screen.Screen;
import interface_adapter.screen.ScreenViewModel;
import java.util.List;
import javax.swing.JPanel;
import org.junit.jupiter.api.Test;
import use_case.end_run.EndRunInteractor;
import view.KeyboardInput;

/**
 * Wires End a Run as Main does and drives it through the game loop: the run is timed while the
 * player lives, and the tick the player falls shows the death screen with the results that
 * Save Run Card will put on the card.
 */
class EndRunIntegrationTest {
    private final Player player = new Player(0, 0, 10, 1, 5);
    private final EnemyWave wave = new EnemyWave();
    private final InMemoryRunDataAccessObject runData =
            new InMemoryRunDataAccessObject(player, wave);
    private final RunResultsViewModel results = new RunResultsViewModel();
    private final ScreenViewModel screens = new ScreenViewModel(Screen.GAME);
    private final GameLoop loop = new GameLoop(
            new GameController(input -> {}),
            new EnemyWaveController(input -> {}),
            new CastSpellController(input -> {}, () -> {}),
            new EndRunController(new EndRunInteractor(runData,
                    new EndRunPresenter(results, screens), GameLoop.TICKS_PER_SECOND)),
            new KeyboardInput(),
            new JPanel());

    @Test
    void fallingShowsTheDeathScreenWithTheRunsResults() {
        Enemy defeated = new Enemy(0, 0, 10, 10, 2);
        wave.startNextWave(List.of(defeated));
        defeated.defeat();
        for (int tick = 0; tick < 65 * GameLoop.TICKS_PER_SECOND; tick++) {
            loop.tick();
        }
        assertEquals(Screen.GAME, screens.getActiveScreen());

        player.takeDamage(player.getMaxHealth());
        loop.tick();

        assertEquals(Screen.GAME_OVER, screens.getActiveScreen());
        RunResultsState shown = results.getState();
        assertEquals("110", shown.getScore());
        assertEquals("1", shown.getEnemiesDefeated());
        assertEquals("1m 05s", shown.getTimeSurvived());
        assertEquals("1", shown.getWavesCleared());

        RunSummary card = runData.getFinishedRun();
        loop.tick();
        assertSame(card, runData.getFinishedRun(), "the card's results never change");
        assertEquals(110, card.getScore());
    }
}
