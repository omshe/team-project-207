package data_access;

import entity.EnemyWave;
import entity.Player;
import entity.Run;
import entity.RunSummary;
import use_case.end_run.EndRunDataAccessInterface;
import use_case.save_run_card.SaveRunCardDataAccessInterface;

/**
 * Keeps the current run in memory, together with the player and enemy wave it is played with,
 * for the End a Run and Save Run Card use cases.
 */
public class InMemoryRunDataAccessObject implements EndRunDataAccessInterface,
        SaveRunCardDataAccessInterface {
    private final Run run = new Run();
    private final Player player;
    private final EnemyWave enemyWave;

    /**
     * Creates storage for a new run.
     *
     * @param player    the run's player, shared with the other use cases; must not be null
     * @param enemyWave the run's enemy wave, shared with the other use cases; must not be null
     */
    public InMemoryRunDataAccessObject(Player player, EnemyWave enemyWave) {
        this.player = player;
        this.enemyWave = enemyWave;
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
    public RunSummary getFinishedRun() {
        return run.getSummary();
    }
}
