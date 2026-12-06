package use_case.end_run;

import entity.EnemyWave;
import entity.Player;
import entity.Run;
import entity.RunSummary;
import java.time.Duration;

/**
 * Application rules for ending a run: each tick the player is alive counts toward the time
 * survived, and the first tick the player has fallen fixes the run's results (enemies
 * defeated, waves cleared, time survived and score) and shows them.
 *
 * <p>Ticks only run while the arena is showing, so time spent on the main menu or paused never
 * counts.
 */
public class EndRunInteractor implements EndRunInputBoundary {
    private static final long MILLIS_PER_SECOND = 1000;

    private final EndRunDataAccessInterface dataAccess;
    private final EndRunOutputBoundary presenter;
    private final int ticksPerSecond;

    /**
     * Creates the interactor.
     *
     * @param dataAccess     the run, its player and its enemies; must not be null
     * @param presenter      where the final results are shown; must not be null
     * @param ticksPerSecond how many ticks make one second of play; must be positive
     * @throws IllegalArgumentException if {@code ticksPerSecond} is not positive
     */
    public EndRunInteractor(EndRunDataAccessInterface dataAccess, EndRunOutputBoundary presenter,
                            int ticksPerSecond) {
        if (ticksPerSecond <= 0) {
            throw new IllegalArgumentException("Ticks per second must be positive, got "
                    + ticksPerSecond);
        }
        this.dataAccess = dataAccess;
        this.presenter = presenter;
        this.ticksPerSecond = ticksPerSecond;
    }

    @Override
    public void execute() {
        Run run = dataAccess.getRun();
        if (run.isOver()) {
            return;
        }
        Player player = dataAccess.getPlayer();
        if (player.isAlive()) {
            run.recordSurvivedTick();
            return;
        }

        EnemyWave wave = dataAccess.getEnemyWave();
        Duration timeSurvived = Duration.ofMillis(
                run.getTicksSurvived() * MILLIS_PER_SECOND / ticksPerSecond);
        RunSummary summary = new RunSummary(wave.getEnemiesDefeated(), wave.getWavesCleared(),
                timeSurvived);
        run.end(summary);
        presenter.prepareSuccessView(new EndRunOutputData(summary.getScore(),
                summary.getEnemiesDefeated(), summary.getWavesCleared(),
                summary.getTimeSurvived()));
    }
}
