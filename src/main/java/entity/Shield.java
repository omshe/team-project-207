package entity;

/**
 * The player's shield: raised while the player holds it up, it absorbs one attack coming at
 * its front and then breaks for a while before it can be raised again.
 *
 * <p><b>Rules.</b> The shield is up only while it is held and not broken. It covers only the
 * side its holder faces, so it absorbs only an attack (a blow or a missile) coming at that
 * side. Absorbing an attack lowers it and breaks it for {@link #getBreakTicks()} updates;
 * while broken it cannot be raised, even if it is still held. Once the break has run out, a
 * held shield comes straight back up. Each update the owner calls {@link #update(boolean)}
 * once; the time since the last absorbed attack is counted too, so outer layers can show a
 * short flash.
 */
public final class Shield {
    /** The standard break: 5 seconds at 60 updates per second. */
    public static final int STANDARD_BREAK_TICKS = 300;

    private final int breakTicks;
    private boolean raised;
    private int brokenTicksLeft;
    private boolean hasAbsorbed;
    private int ticksSinceAbsorb;

    /** Creates a lowered, ready shield with the standard break. */
    public Shield() {
        this(STANDARD_BREAK_TICKS);
    }

    /**
     * Creates a lowered, ready shield.
     *
     * @param breakTicks how many updates the shield stays broken after absorbing an attack
     * @throws IllegalArgumentException if {@code breakTicks} is not positive
     */
    public Shield(int breakTicks) {
        if (breakTicks <= 0) {
            throw new IllegalArgumentException("A shield's break must last at least one update");
        }
        this.breakTicks = breakTicks;
    }

    /**
     * Advances the shield by one update: counts down a break, then raises the shield if it is
     * held and not broken, or lowers it otherwise.
     *
     * @param held whether the player is holding the shield up this update
     */
    public void update(boolean held) {
        if (brokenTicksLeft > 0) {
            brokenTicksLeft--;
        }
        if (hasAbsorbed) {
            ticksSinceAbsorb++;
        }
        raised = held && brokenTicksLeft == 0;
    }

    /**
     * Absorbs an attack if the shield is up and the attack comes at its front: the shield goes
     * down and breaks. An attack comes at the front when it travels toward the side the holder
     * faces: leftward (negative {@code attackTravelX}) at a holder facing right, rightward at
     * one facing left. An attack travelling straight up or down comes at neither side. A lowered
     * shield, or an attack from behind, is not absorbed and the shield does not change.
     *
     * @param attackTravelX    the attack's horizontal direction as it reaches the holder
     * @param holderFacingLeft whether the shield's holder faces left
     * @return {@code true} if the attack was absorbed, so it must not hurt the player
     */
    public boolean absorb(double attackTravelX, boolean holderFacingLeft) {
        if (!raised || !comesAtFront(attackTravelX, holderFacingLeft)) {
            return false;
        }
        raised = false;
        brokenTicksLeft = breakTicks;
        hasAbsorbed = true;
        ticksSinceAbsorb = 0;
        return true;
    }

    /** Returns whether an attack with this horizontal direction comes at the holder's face. */
    private static boolean comesAtFront(double attackTravelX, boolean holderFacingLeft) {
        if (holderFacingLeft) {
            return attackTravelX > 0;
        }
        return attackTravelX < 0;
    }

    /**
     * Returns whether the shield is up.
     *
     * @return {@code true} while held and not broken
     */
    public boolean isRaised() {
        return raised;
    }

    /**
     * Returns how many more updates the shield stays broken.
     *
     * @return 0 when the shield is ready; otherwise between 1 and {@link #getBreakTicks()}
     */
    public int getBrokenTicksLeft() {
        return brokenTicksLeft;
    }

    /**
     * Returns how long a break lasts.
     *
     * @return the positive number of updates set at construction
     */
    public int getBreakTicks() {
        return breakTicks;
    }

    /**
     * Returns whether the shield has ever absorbed an attack.
     *
     * @return {@code true} once {@link #absorb(double, boolean)} has succeeded
     */
    public boolean hasAbsorbed() {
        return hasAbsorbed;
    }

    /**
     * Returns how many updates have passed since the last absorbed attack.
     *
     * @return 0 right after absorbing; 0 if nothing has been absorbed yet
     */
    public int getTicksSinceAbsorb() {
        return ticksSinceAbsorb;
    }
}
