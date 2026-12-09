package interface_adapter.cast_spell;

import java.util.List;
import java.util.Objects;

/** Immutable snapshot of current flight visuals and casting feedback. */
public final class CastSpellState {
    private final long animationTick;
    private final String statusMessage;
    private final List<ProjectileDisplayData> projectiles;
    private final long meteorAnimationTick;
    private final List<MeteorShowerDisplayData> meteorShowers;
    private final long messageTick;

    /**
     * Creates a snapshot with a defensive copy of its projectile list.
     * Impact events are stored separately by the ViewModel until consumed.
     *
     * @param animationTick the completed projectile simulation tick
     * @param statusMessage feedback for the player, or an empty string
     * @param projectiles the current flying projectiles
     * @throws NullPointerException if the message, list, or a list element is null
     */
    public CastSpellState(long animationTick, String statusMessage,
                          List<ProjectileDisplayData> projectiles) {
        this(animationTick, statusMessage, projectiles, 0, List.of());
    }

    /**
     * Copies all effect-family state without tying their simulation clocks together.
     *
     * @param animationTick existing projectile/instant-path cosmetic clock
     * @param statusMessage latest casting feedback
     * @param projectiles current projectile display values
     * @param meteorAnimationTick independent nonnegative meteor clock
     * @param meteorShowers current immutable meteor snapshots
     * @throws NullPointerException if a message, list or element is null
     * @throws IllegalArgumentException if the meteor tick is negative
     */
    public CastSpellState(long animationTick, String statusMessage,
                          List<ProjectileDisplayData> projectiles, long meteorAnimationTick,
                          List<MeteorShowerDisplayData> meteorShowers) {
        this(animationTick, statusMessage, projectiles, meteorAnimationTick, meteorShowers,
                animationTick);
    }

    /**
     * Copies all effect-family state, with the projectile tick on which the message appeared.
     *
     * @param animationTick existing projectile/instant-path cosmetic clock
     * @param statusMessage latest casting feedback
     * @param projectiles current projectile display values
     * @param meteorAnimationTick independent nonnegative meteor clock
     * @param meteorShowers current immutable meteor snapshots
     * @param messageTick the projectile tick on which the message appeared, at most
     *                    {@code animationTick}, so the view can tell how old it is
     * @throws NullPointerException if a message, list or element is null
     * @throws IllegalArgumentException if the meteor tick is negative
     */
    public CastSpellState(long animationTick, String statusMessage,
                          List<ProjectileDisplayData> projectiles, long meteorAnimationTick,
                          List<MeteorShowerDisplayData> meteorShowers, long messageTick) {
        if (meteorAnimationTick < 0) {
            throw new IllegalArgumentException("Meteor tick must not be negative");
        }
        this.animationTick = animationTick;
        this.statusMessage = Objects.requireNonNull(statusMessage);
        this.projectiles = List.copyOf(projectiles);
        this.meteorAnimationTick = meteorAnimationTick;
        this.meteorShowers = List.copyOf(meteorShowers);
        this.messageTick = messageTick;
    }

    /**
     * Returns the snapshot shown before casting or simulation has run.
     *
     * @return a snapshot at tick 0 with no message and no projectiles
     */
    public static CastSpellState empty() {
        return new CastSpellState(0, "", List.of());
    }

    /**
     * Returns the completed simulation tick used for flight animation.
     *
     * @return the completed simulation tick
     */
    public long getAnimationTick() {
        return animationTick;
    }

    /**
     * Returns feedback for the player, or an empty string.
     *
     * @return the feedback text, or an empty string
     */
    public String getStatusMessage() {
        return statusMessage;
    }

    /**
     * Returns the projectile tick on which the current message appeared.
     *
     * @return the tick; {@code getAnimationTick() - getMessageTick()} is the message's age
     */
    public long getMessageTick() {
        return messageTick;
    }

    /**
     * Returns an unmodifiable list of immutable projectile display values.
     *
     * @return the projectiles to draw
     */
    public List<ProjectileDisplayData> getProjectiles() {
        return projectiles;
    }

    /**
     * Returns the meteor simulation clock, independent of projectile/path cosmetics.
     *
     * @return nonnegative meteor tick
     */
    public long getMeteorAnimationTick() {
        return meteorAnimationTick;
    }

    /**
     * Returns current fixed-position shower display snapshots.
     *
     * @return an immutable list without live entities
     */
    public List<MeteorShowerDisplayData> getMeteorShowers() {
        return meteorShowers;
    }
}
