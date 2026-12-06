package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import entity.CrystalBurstSpell;
import entity.DirtTileType;
import entity.FireballSpell;
import entity.Player;
import entity.RunProgress;
import entity.TileMap;
import entity.TileType;
import interface_adapter.game_over.RetryRunViewModel;
import interface_adapter.game_over.RunResultsState;
import interface_adapter.game_over.RunResultsViewModel;
import interface_adapter.screen.Screen;
import interface_adapter.screen.ScreenViewModel;
import java.time.Duration;
import java.util.Random;
import javax.swing.JPanel;
import org.junit.jupiter.api.Test;
import view.KeyboardInput;
import view.PlayerSprite;
import view.ShieldKey;

/**
 * Wires a run's death screen as each run does and checks that it shows that run's whole
 * results: a continued run's time, enemies defeated and waves cleared include what was played
 * before it was saved, so its score is the whole run's.
 */
class RunDeathScreenIntegrationTest {
    private static final int WORLD_SIZE = 1000;
    private static final int SAVED_WAVE = 7;
    private static final int SAVED_HEALTH = 4;
    private static final int SAVED_ENEMIES = 23;
    private static final long SAVED_MILLIS = Duration.ofMinutes(2).plusSeconds(3).toMillis();
    private static final long MILLION = 1_000_000;
    private static final int MENU_SCALE = 6;

    private final TileMap terrain =
            new TileMap(new TileType[][] {{new DirtTileType()}}, WORLD_SIZE);
    private final ProjectileConfiguration projectiles =
            Main.createProjectileConfiguration(new FireballSpell(), new CrystalBurstSpell());
    private final ScreenViewModel screens = new ScreenViewModel(Screen.GAME);
    private final GameOverFeature gameOver = new GameOverFeature(screens, () -> {}, () -> {},
            new RetryRunViewModel(), PlayerSprite.wizard(MENU_SCALE));
    private long now;

    @Test
    void continuedRunsDeathScreenShowsTheWholeRun() {
        RunConfiguration run = Main.createContinuedRun("field", terrain,
                new RunProgress("run-1", SAVED_WAVE, SAVED_HEALTH, SAVED_MILLIS, SAVED_ENEMIES),
                projectiles, 0, new Random(1), Main.createWaveRoster(new Random(1)), () -> now);
        RunResultsViewModel results = new RunResultsViewModel();
        GameLoop loop = run.createLoop(new KeyboardInput(), new ShieldKey(), new JPanel(),
                gameOver.createEndRun(run.getRunData(), results));
        loop.resume();
        now += Duration.ofSeconds(4).toNanos();
        loop.tick();
        assertEquals(Screen.GAME, screens.getActiveScreen());

        Player player = run.getSession().getPlayer();
        player.takeDamage(player.getHealth());
        now += MILLION;
        loop.tick();

        assertEquals(Screen.GAME_OVER, screens.getActiveScreen());
        RunResultsState shown = results.getState();
        assertEquals("2m 07s", shown.getTimeSurvived());
        assertEquals(String.valueOf(SAVED_WAVE - 1), shown.getWavesCleared());
        assertEquals(String.valueOf(SAVED_ENEMIES), shown.getEnemiesDefeated());
        assertEquals(String.valueOf(SAVED_ENEMIES * 10 + (SAVED_WAVE - 1) * 100),
                shown.getScore());
        assertNotNull(run.getRunData().getFinishedRun());
        assertEquals(Duration.ofMillis(SAVED_MILLIS + 4001),
                run.getRunData().getFinishedRun().getTimeSurvived());
    }

    @Test
    void eachRunKeepsItsOwnResults() {
        RunConfiguration first = freshRun();
        final RunConfiguration second = freshRun();
        GameLoop loop = first.createLoop(new KeyboardInput(), new ShieldKey(), new JPanel(),
                gameOver.createEndRun(first.getRunData(), new RunResultsViewModel()));
        loop.resume();
        Player player = first.getSession().getPlayer();
        player.takeDamage(player.getHealth());
        loop.tick();

        assertNotNull(first.getRunData().getFinishedRun());
        assertNull(second.getRunData().getFinishedRun(), "another run has nothing to save");
    }

    private RunConfiguration freshRun() {
        return new RunConfiguration("fresh", 0, Main.createSession("field", terrain), terrain,
                projectiles, 0, new Random(1), Main.createWaveRoster(new Random(1)), () -> now);
    }
}
