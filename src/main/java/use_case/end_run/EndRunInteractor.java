package use_case.end_run;

import entity.EnemyWave;
import entity.Run;
import entity.RunSummary;
import java.time.Duration;

/**
 * Application rules for ending a run: the first tick the player has fallen fixes the run's
 * results (enemies defeated, waves cleared, time survived and score) and shows them.
 *
 * <p>Time survived is the run's active play time, the same total an unfinished save keeps: the
 * main menu, pauses and time while the game was closed never count, and a continued run
 * includes the time played before it was saved.
 */
public class EndRunInteractor implements EndRunInputBoundary {
    private final EndRunDataAccessInterface dataAccess;
    private final EndRunOutputBoundary presenter;

    /**
     * Creates the interactor.
     *
     * @param dataAccess the run, its player, its enemies and its clock; must not be null
     * @param presenter  where the final results are shown; must not be null
     */
    public EndRunInteractor(EndRunDataAccessInterface dataAccess,
                            EndRunOutputBoundary presenter) {
        this.dataAccess = dataAccess;
        this.presenter = presenter;
    }

    @Override
    public void execute() {
        Run run = dataAccess.getRun();
        if (run.isOver() || dataAccess.getPlayer().isAlive()) {
            return;
        }

        EnemyWave wave = dataAccess.getEnemyWave();
        Duration timeSurvived = Duration.ofMillis(dataAccess.getRunTimer().getElapsedMillis());
        RunSummary summary = new RunSummary(wave.getEnemiesDefeated(), wave.getWavesCleared(),
                timeSurvived);
        run.end(summary);
        presenter.prepareSuccessView(new EndRunOutputData(summary.getScore(),
                summary.getEnemiesDefeated(), summary.getWavesCleared(),
                summary.getTimeSurvived()));
    }
}
