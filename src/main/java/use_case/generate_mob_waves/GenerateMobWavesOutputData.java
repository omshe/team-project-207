package use_case.generate_mob_waves;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Immutable result of one Generate Mob Waves tick: the wave number, a copy of every active
 * enemy's values, and the mob missiles in flight.
 */
public class GenerateMobWavesOutputData {
    private final int waveNumber;
    private final List<EnemyOutputData> enemies;
    private final List<EnemyProjectileOutputData> projectiles;
    private final int playerHealed;

    /**
     * Creates the output for one tick.
     *
     * @param waveNumber the current wave number, or 0 before the first wave
     * @param enemies     the active enemies' values; the list is copied defensively
     * @param projectiles the mob missiles in flight; the list is copied defensively
     * @param playerHealed health the player regained this tick for clearing a wave, or 0
     */
    public GenerateMobWavesOutputData(int waveNumber, List<EnemyOutputData> enemies,
                                      List<EnemyProjectileOutputData> projectiles,
                                      int playerHealed) {
        this.waveNumber = waveNumber;
        this.enemies = Collections.unmodifiableList(new ArrayList<>(enemies));
        this.projectiles = Collections.unmodifiableList(new ArrayList<>(projectiles));
        this.playerHealed = playerHealed;
    }

    /**
     * Returns the current wave number.
     *
     * @return 0 before the first wave, then 1, 2, ...
     */
    public int getWaveNumber() {
        return waveNumber;
    }

    /**
     * Returns the active enemies' values.
     *
     * @return an unmodifiable list of immutable enemy values, in spawn order
     */
    public List<EnemyOutputData> getEnemies() {
        return enemies;
    }

    /**
     * Returns the mob missiles in flight.
     *
     * @return an unmodifiable list of immutable missile values
     */
    public List<EnemyProjectileOutputData> getProjectiles() {
        return projectiles;
    }

    /**
     * Returns how much health the player regained this tick for clearing a wave.
     *
     * @return 0 on most ticks; the amount restored on the tick a new wave started
     */
    public int getPlayerHealed() {
        return playerHealed;
    }
}
