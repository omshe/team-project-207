package data_access;

import entity.EnemyWave;
import entity.Player;
import entity.Run;
import entity.RunSummary;
import entity.RunTimer;
import use_case.end_run.EndRunDataAccessInterface;
import use_case.save_run_card.SaveRunCardDataAccessInterface;

/**
 * Keeps one run in memory, together with the player, enemy wave and active-time clock it is
 * played with, for the End a Run and Save Run Card use cases. Each run, new or continued, gets
 * its own, so a card is only ever made from the run it belongs to.
 */
public class InMemoryRunDataAccessObject implements EndRunDataAccessInterface,
        SaveRunCardDataAccessInterface {
    private final Run run = new Run();
    private final Player player;
    private final EnemyWave enemyWave;
    private final RunTimer timer;

    /**
     * Creates storage for a run.
     *
     * @param player    the run's player, shared with the other use cases; must not be null
     * @param enemyWave the run's enemy wave, shared with the other use cases; must not be null
     * @param timer     the run's active-time clock, shared with run timing and saving; must not
     *                  be null
     */
    public InMemoryRunDataAccessObject(Player player, EnemyWave enemyWave, RunTimer timer) {
        this.player = player;
        this.enemyWave = enemyWave;
        this.timer = timer;
    }

    @Override
    public Run getRun() {
        return run;
    }

    @Override
    public Player getPlayer() {
        return player;
    }

    @Override
    public EnemyWave getEnemyWave() {
        return enemyWave;
    }

    @Override
    public RunTimer getRunTimer() {
        return timer;
    }

    @Override
    public RunSummary getFinishedRun() {
        return run.getSummary();
    }
}
