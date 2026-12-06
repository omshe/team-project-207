package interface_adapter.enemy_wave;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * An immutable snapshot of everything the view draws for the mob waves. A new one is made
 * every tick, so a snapshot the view is still drawing never changes underneath it.
 */
public class EnemyWaveState {
    private final String waveLabel;
    private final String statusMessage;
    private final List<EnemyDisplayData> enemies;
    private final List<EnemyProjectileDisplayData> projectiles;
    private final String healText;
    private final long ticksSinceHeal;
    private final long animationTick;
    private final BossBarDisplayData bossBar;
    private final WaveBannerDisplayData waveBanner;

    /**
     * Creates a snapshot with no boss bar.
     *
     * @param waveLabel     heading such as "Wave 1", or an empty string before the first wave
     * @param statusMessage a message for the player, or an empty string when there is none
     * @param enemies       the enemies to draw; the list is copied defensively
     * @param animationTick number of simulation ticks presented so far, used by the view to
     *                      pick animation frames
     * @param projectiles   the mob missiles to draw; the list is copied defensively
     * @param healText      the latest wave-clear reward, such as "+1 HP", or an empty string if
     *                      the player has not been healed yet
     * @param ticksSinceHeal ticks since that reward, so the view can fade it out
     */
    public EnemyWaveState(String waveLabel, String statusMessage,
                          List<EnemyDisplayData> enemies, long animationTick,
                          List<EnemyProjectileDisplayData> projectiles, String healText,
                          long ticksSinceHeal) {
        this(waveLabel, statusMessage, enemies, animationTick, projectiles, healText,
                ticksSinceHeal, null);
    }

    /**
     * Creates a snapshot.
     *
     * @param waveLabel     heading such as "Wave 1", or an empty string before the first wave
     * @param statusMessage a message for the player, or an empty string when there is none
     * @param enemies       the enemies to draw; the list is copied defensively
     * @param animationTick number of simulation ticks presented so far, used by the view to
     *                      pick animation frames
     * @param projectiles   the mob missiles to draw; the list is copied defensively
     * @param healText      the latest wave-clear reward, such as "+1 HP", or an empty string if
     *                      the player has not been healed yet
     * @param ticksSinceHeal ticks since that reward, so the view can fade it out
     * @param bossBar       the living boss's bar, or {@code null} when no boss is alive
     */
    public EnemyWaveState(String waveLabel, String statusMessage,
                          List<EnemyDisplayData> enemies, long animationTick,
                          List<EnemyProjectileDisplayData> projectiles, String healText,
                          long ticksSinceHeal, BossBarDisplayData bossBar) {
        this(waveLabel, statusMessage, enemies, animationTick, projectiles, healText,
                ticksSinceHeal, bossBar, WaveBannerDisplayData.none());
    }

    /**
     * Creates a snapshot with the announcement of the latest wave.
     *
     * @param waveLabel     heading such as "Wave 1", or an empty string before the first wave
     * @param statusMessage a message for the player, or an empty string when there is none
     * @param enemies       the enemies to draw; the list is copied defensively
     * @param animationTick number of simulation ticks presented so far, used by the view to
     *                      pick animation frames
     * @param projectiles   the mob missiles to draw; the list is copied defensively
     * @param healText      the latest wave-clear reward, such as "+1 HP", or an empty string if
     *                      the player has not been healed yet
     * @param ticksSinceHeal ticks since that reward, so the view can fade it out
     * @param bossBar       the living boss's bar, or {@code null} when no boss is alive
     * @param waveBanner    the latest wave's announcement; must not be null (use
     *                      {@link WaveBannerDisplayData#none()} before the first wave)
     * @throws NullPointerException if {@code waveBanner} is null
     */
    public EnemyWaveState(String waveLabel, String statusMessage,
                          List<EnemyDisplayData> enemies, long animationTick,
                          List<EnemyProjectileDisplayData> projectiles, String healText,
                          long ticksSinceHeal, BossBarDisplayData bossBar,
                          WaveBannerDisplayData waveBanner) {
        this.waveBanner = Objects.requireNonNull(waveBanner);
        this.bossBar = bossBar;
        this.waveLabel = waveLabel;
        this.statusMessage = statusMessage;
        this.enemies = Collections.unmodifiableList(new ArrayList<>(enemies));
        this.animationTick = animationTick;
        this.projectiles = Collections.unmodifiableList(new ArrayList<>(projectiles));
        this.healText = healText;
        this.ticksSinceHeal = ticksSinceHeal;
    }

    /**
     * Returns the state shown before any tick has run: no label, no message, no enemies.
     *
     * @return an empty snapshot
     */
    public static EnemyWaveState empty() {
        return new EnemyWaveState("", "", new ArrayList<>(), 0, new ArrayList<>(), "", 0);
    }

    /**
     * Returns the wave heading.
     *
     * @return for example "Wave 1", or an empty string before the first wave
     */
    public String getWaveLabel() {
        return waveLabel;
    }

    /**
     * Returns the message for the player.
     *
     * @return the message, or an empty string when there is none
     */
    public String getStatusMessage() {
        return statusMessage;
    }

    /**
     * Returns the enemies to draw.
     *
     * @return an unmodifiable list of immutable enemy display values
     */
    public List<EnemyDisplayData> getEnemies() {
        return enemies;
    }

    /**
     * Returns the number of simulation ticks presented so far.
     *
     * @return the tick count used for animation timing
     */
    public long getAnimationTick() {
        return animationTick;
    }

    /**
     * Returns the mob missiles to draw.
     *
     * @return an unmodifiable list of immutable missile values
     */
    public List<EnemyProjectileDisplayData> getProjectiles() {
        return projectiles;
    }

    /**
     * Returns the latest wave-clear reward text.
     *
     * @return for example "+1 HP", or an empty string before the first reward
     */
    public String getHealText() {
        return healText;
    }

    /**
     * Returns how long ago the latest reward happened.
     *
     * @return ticks since the reward; 0 on the tick it happened
     */
    public long getTicksSinceHeal() {
        return ticksSinceHeal;
    }

    /**
     * Returns whether a boss is alive, so a boss health bar should be drawn.
     *
     * @return {@code true} if {@link #getBossBar()} has a bar to draw
     */
    public boolean hasBossBar() {
        return bossBar != null;
    }

    /**
     * Returns the living boss's health bar values.
     *
     * @return the bar, or {@code null} when no boss is alive (see {@link #hasBossBar()})
     */
    public BossBarDisplayData getBossBar() {
        return bossBar;
    }

    /**
     * Returns the announcement of the latest wave: its heading or boss warning, and how long
     * ago it started.
     *
     * @return the announcement; never null, with an empty headline before the first wave
     */
    public WaveBannerDisplayData getWaveBanner() {
        return waveBanner;
    }
}
