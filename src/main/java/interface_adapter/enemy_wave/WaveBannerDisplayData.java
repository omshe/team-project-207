package interface_adapter.enemy_wave;

import java.util.Objects;

/**
 * Immutable, display-ready values for the announcement played when a wave starts: the wave's
 * heading, the warning line when the wave brings a boss, and how long ago the wave started, so
 * the view can play the announcement once and then let it go.
 */
public final class WaveBannerDisplayData {
    private static final WaveBannerDisplayData NONE = new WaveBannerDisplayData("", "", 0);

    private final String headline;
    private final String bossWarning;
    private final long ticksSinceStart;

    /**
     * Creates the values.
     *
     * @param headline        the wave's heading, such as "Wave 5", or an empty string before
     *                        the first wave; must not be null
     * @param bossWarning     the line announcing the wave's boss, such as
     *                        "The Werebear approaches", or an empty string when the wave
     *                        brings no boss; must not be null
     * @param ticksSinceStart simulation ticks since the wave started; 0 on its first tick
     * @throws NullPointerException     if a text is null
     * @throws IllegalArgumentException if {@code ticksSinceStart} is negative
     */
    public WaveBannerDisplayData(String headline, String bossWarning, long ticksSinceStart) {
        if (ticksSinceStart < 0) {
            throw new IllegalArgumentException("Ticks since the wave started must not be "
                    + "negative");
        }
        this.headline = Objects.requireNonNull(headline);
        this.bossWarning = Objects.requireNonNull(bossWarning);
        this.ticksSinceStart = ticksSinceStart;
    }

    /**
     * Returns the values shown before any wave has started: nothing to announce.
     *
     * @return values with an empty headline and no boss warning
     */
    public static WaveBannerDisplayData none() {
        return NONE;
    }

    /**
     * Returns the wave's heading.
     *
     * @return for example "Wave 5", or an empty string before the first wave
     */
    public String getHeadline() {
        return headline;
    }

    /**
     * Returns the line announcing the wave's boss.
     *
     * @return for example "The Werebear approaches", or an empty string when the wave brings
     *     no boss
     */
    public String getBossWarning() {
        return bossWarning;
    }

    /**
     * Returns whether the wave brings a boss, so the view plays the boss warning instead of the
     * plain wave heading.
     *
     * @return {@code true} if {@link #getBossWarning()} is not empty
     */
    public boolean hasBossWarning() {
        return !bossWarning.isEmpty();
    }

    /**
     * Returns how long ago the wave started.
     *
     * @return simulation ticks since the wave started; 0 on its first tick
     */
    public long getTicksSinceStart() {
        return ticksSinceStart;
    }
}
