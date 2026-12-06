package entity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The state of the mob-wave encounter: which wave number the player is on and which enemies of
 * that wave remain.
 *
 * <p>A remaining enemy is either <b>active</b> (alive: it chases the player and can be hit) or
 * <b>defeated</b> (still shown while it fades out, but it no longer chases, blocks or can be
 * hit). An enemy leaves the wave only through {@link #removeEnemy(Enemy)}.
 *
 * <p>The encounter goes through these states:
 * <ol>
 *   <li><b>Not started</b>: wave number 0 and no enemies.</li>
 *   <li><b>Restart pending</b>: a saved wave number with no enemies; its first spawn is due.</li>
 *   <li><b>Active</b>: a wave has started and at least one of its enemies remains, alive
 *       or defeated.</li>
 *   <li><b>Cleared</b>: a wave has started and all of its enemies have been removed. The next
 *       wave may then start, which makes the encounter active again.</li>
 * </ol>
 *
 * <p>Invariant: at most one wave is active at a time. {@link #startNextWave(List)} refuses to
 * start a wave while another is active.
 *
 * <p><b>Defeat and removal.</b> Combat defeats an enemy with {@link Enemy#defeat()}; the
 * mob-wave use case later removes it with {@link #removeEnemy(Enemy)}. Touching the player
 * never defeats or removes an enemy.
 *
 * <p><b>Run statistics.</b> The wave keeps a running total of enemies defeated across every
 * wave ({@link #getEnemiesDefeated()}) and knows how many waves have been cleared
 * ({@link #getWavesCleared()}), for the run's final results.
 */
public class EnemyWave {
    private final List<Enemy> enemies = new ArrayList<>();
    private final List<EnemyProjectile> projectiles = new ArrayList<>();
    private int waveNumber;
    private int defeatedAndRemoved;
    private boolean restartPending;
    private int clearHeal;

    /** Creates a fresh encounter waiting to start wave one. */
    public EnemyWave() {
    }

    /**
     * Creates an empty encounter waiting to restart the saved wave with fresh enemies.
     * No wave is considered cleared while that restart is pending.
     *
     * @param waveNumber positive saved wave number
     * @throws IllegalArgumentException if waveNumber is below one
     */
    public EnemyWave(int waveNumber) {
        this(waveNumber, 0);
    }

    /**
     * Creates an empty encounter waiting to restart the saved wave with fresh enemies, keeping
     * the enemies defeated before it was saved in the run's total. While the restart is
     * pending, the waves before the saved one count as cleared.
     *
     * @param waveNumber      positive saved wave number
     * @param enemiesDefeated enemies defeated before the save, over every wave; not negative
     * @throws IllegalArgumentException if waveNumber is below one or enemiesDefeated is
     *     negative
     */
    public EnemyWave(int waveNumber, int enemiesDefeated) {
        if (waveNumber < 1) {
            throw new IllegalArgumentException("Wave number must be at least one.");
        }
        if (enemiesDefeated < 0) {
            throw new IllegalArgumentException("Enemies defeated must not be negative.");
        }
        this.waveNumber = waveNumber;
        defeatedAndRemoved = enemiesDefeated;
        restartPending = true;
    }

    /**
     * Returns whether enemies have been spawned in this encounter.
     *
     * @return true after the first successful spawn, false while a saved restart is pending
     */
    public boolean hasStarted() {
        return waveNumber > 0 && !restartPending;
    }

    /**
     * Returns whether a wave is in progress.
     *
     * @return {@code true} if a wave has started and has at least one enemy left, alive or
     *     defeated
     */
    public boolean isActive() {
        return hasStarted() && !enemies.isEmpty();
    }

    /**
     * Returns whether the current wave has been cleared.
     *
     * @return {@code true} if a wave has started and none of its enemies remain
     */
    public boolean isCleared() {
        return hasStarted() && enemies.isEmpty();
    }

    /**
     * Starts the due wave with the given enemies. A pending restart retains its saved number;
     * normal progression increases the wave number by one.
     *
     * @param enemies the new wave's enemies; the list is copied, so later changes to it do not
     *                affect this wave
     * @throws IllegalStateException    if a wave is already active
     * @throws IllegalArgumentException if {@code enemies} is empty
     */
    public void startNextWave(List<Enemy> enemies) {
        startNextWave(enemies, 0);
    }

    /**
     * Starts the due wave with the given enemies and the health clearing it will earn.
     * A pending restart retains its saved number; normal progression increases it by one.
     *
     * @param enemies   the new wave's enemies; the list is copied, so later changes to it do not
     *                  affect this wave
     * @param clearHeal health the player regains once this wave is cleared; not negative
     * @throws IllegalStateException    if a wave is already active
     * @throws IllegalArgumentException if {@code enemies} is empty or {@code clearHeal} is
     *     negative
     */
    public void startNextWave(List<Enemy> enemies, int clearHeal) {
        if (clearHeal < 0) {
            throw new IllegalArgumentException("A wave's heal must not be negative, got "
                    + clearHeal);
        }
        if (isActive()) {
            throw new IllegalStateException("Cannot start a wave while wave " + waveNumber
                    + " still has enemies");
        }
        if (enemies.isEmpty()) {
            throw new IllegalArgumentException("A wave needs at least one enemy");
        }
        this.enemies.addAll(enemies);
        this.clearHeal = clearHeal;
        waveNumber = getNextWaveNumber();
        restartPending = false;
    }

    /**
     * Returns the wave to spawn next, retaining a pending continuation's wave number.
     *
     * @return saved wave while restarting, otherwise the next wave in progression
     */
    public int getNextWaveNumber() {
        if (restartPending) {
            return waveNumber;
        }
        return waveNumber + 1;
    }

    /**
     * Returns the health clearing the current (or just cleared) wave earns the player.
     *
     * @return the heal given when the wave started; 0 before the first spawn or pending restart
     */
    public int getClearHeal() {
        return clearHeal;
    }

    /**
     * Removes an enemy from the current wave, normally once its defeat has played out.
     *
     * <p>Enemies are matched by identity, so pass the same object returned by
     * {@link #getActiveEnemies()} or {@link #getDefeatedEnemies()}.
     *
     * @param enemy the enemy to remove
     * @return {@code true} if it was active and is now removed; {@code false} if it was not in
     *     the current wave
     */
    public boolean removeEnemy(Enemy enemy) {
        boolean removed = enemies.remove(enemy);
        if (removed && enemy.isDefeated()) {
            defeatedAndRemoved = defeatedAndRemoved + 1;
        }
        return removed;
    }

    /**
     * Returns how many enemies have been defeated since the encounter began, over every wave.
     * Each enemy counts once, from the moment it is defeated, whether it is still fading out or
     * has already been removed.
     *
     * @return the total, 0 before any enemy is defeated
     */
    public int getEnemiesDefeated() {
        return defeatedAndRemoved + getDefeatedEnemies().size();
    }

    /**
     * Returns how many waves have been cleared. A wave counts as cleared once every one of its
     * enemies has been defeated, even if some are still fading out.
     *
     * @return the number of cleared waves: 0 before the first wave, the waves before the saved
     *     one while a restart is pending, then the current wave number if none of its enemies
     *     is alive, or one less while some of them are
     */
    public int getWavesCleared() {
        if (restartPending) {
            return waveNumber - 1;
        }
        if (!hasStarted()) {
            return 0;
        }
        if (getActiveEnemies().isEmpty()) {
            return waveNumber;
        }
        return waveNumber - 1;
    }

    /**
     * Returns the current wave number.
     *
     * @return 0 before a new run, otherwise the current or pending saved wave number
     */
    public int getWaveNumber() {
        return waveNumber;
    }

    /**
     * Returns the living enemies of the current wave, for use-case code that moves them or
     * checks hits against them.
     *
     * <p>The returned list is a read-only copy: adding or removing through it is impossible,
     * so callers must use {@link #removeEnemy(Enemy)}. The enemies themselves are the live,
     * mutable entities, so this list must never be handed to the view; outer layers receive
     * immutable copies of their values instead.
     *
     * @return an unmodifiable snapshot of the enemies that are not defeated, in spawn order
     */
    public List<Enemy> getActiveEnemies() {
        List<Enemy> active = new ArrayList<>();
        for (Enemy enemy : enemies) {
            if (!enemy.isDefeated()) {
                active.add(enemy);
            }
        }
        return Collections.unmodifiableList(active);
    }

    /**
     * Returns the defeated enemies that have not been removed yet.
     *
     * @return an unmodifiable snapshot of the defeated enemies, in spawn order
     */
    public List<Enemy> getDefeatedEnemies() {
        List<Enemy> defeated = new ArrayList<>();
        for (Enemy enemy : enemies) {
            if (enemy.isDefeated()) {
                defeated.add(enemy);
            }
        }
        return Collections.unmodifiableList(defeated);
    }

    /**
     * Returns every enemy still in the current wave, alive or defeated, for presenting.
     *
     * @return an unmodifiable snapshot of the remaining enemies, in spawn order
     */
    public List<Enemy> getRemainingEnemies() {
        return Collections.unmodifiableList(new ArrayList<>(enemies));
    }

    /**
     * Adds a missile fired by one of the wave's mobs. Missiles do not count toward clearing the
     * wave.
     *
     * @param projectile the missile to add
     */
    public void addEnemyProjectile(EnemyProjectile projectile) {
        projectiles.add(projectile);
    }

    /**
     * Removes a missile, for example after it hits the player or leaves the world.
     *
     * @param projectile the missile to remove
     * @return {@code true} if it was in flight
     */
    public boolean removeEnemyProjectile(EnemyProjectile projectile) {
        return projectiles.remove(projectile);
    }

    /**
     * Returns the missiles in flight.
     *
     * @return a snapshot list; the missiles in it are the live objects
     */
    public List<EnemyProjectile> getEnemyProjectiles() {
        return List.copyOf(projectiles);
    }
}
