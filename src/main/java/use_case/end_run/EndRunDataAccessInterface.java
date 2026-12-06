package use_case.end_run;

import entity.EnemyWave;
import entity.Player;
import entity.Run;
import entity.RunTimer;

/**
 * What the End a Run use case needs from storage: the run, its player, its enemies and its
 * active-time clock.
 */
public interface EndRunDataAccessInterface {
    /**
     * Returns the run being played.
     *
     * @return the current run; never null
     */
    Run getRun();

    /**
     * Returns the player of the current run.
     *
     * @return the live player entity; never null
     */
    Player getPlayer();

    /**
     * Returns the mob-wave encounter of the current run, which counts defeated enemies and
     * cleared waves.
     *
     * @return the live enemy wave entity; never null
     */
    EnemyWave getEnemyWave();

    /**
     * Returns the clock of the current run's active play time. A continued run's clock starts
     * from the time saved with it, so it covers the whole run.
     *
     * @return the run's timer, the same one unfinished saves read; never null
     */
    RunTimer getRunTimer();
}
