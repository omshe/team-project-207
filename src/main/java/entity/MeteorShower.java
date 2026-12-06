package entity;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** One fixed-position shower, mutated only by the simulation thread. */
public final class MeteorShower {
    private final long id;
    private final double centerX;
    private final double centerY;
    private final MeteorShowerSettings settings;
    private int ageTicks;
    private int nextLanding;
    private boolean started;

    /**
     * Captures a new shower at age zero without selecting enemies.
     *
     * @param id nonnegative session-local cast identity
     * @param centerX finite captured horizontal world aim
     * @param centerY finite captured vertical world aim
     * @param settings non-null validated gameplay settings
     * @throws NullPointerException if settings is null
     * @throws IllegalArgumentException if identity or centre is invalid
     */
    public MeteorShower(long id, double centerX, double centerY, MeteorShowerSettings settings) {
        if (id < 0 || !Double.isFinite(centerX) || !Double.isFinite(centerY)) {
            throw new IllegalArgumentException("Invalid shower identity or centre");
        }
        this.id = id;
        this.centerX = centerX;
        this.centerY = centerY;
        this.settings = Objects.requireNonNull(settings);
    }

    /**
     * Consumes every not-yet-processed landing due at the current age.
     *
     * @return an immutable list; repeated calls at the same age return no old landings
     */
    public List<MeteorShowerSettings.Landing> takeDueLandings() {
        List<MeteorShowerSettings.Landing> due = new ArrayList<>();
        while (!isExpired() && nextLanding < settings.getLandings().size()
                && settings.getLandings().get(nextLanding).getDueTick() <= ageTicks) {
            due.add(settings.getLandings().get(nextLanding));
            nextLanding++;
        }
        return List.copyOf(due);
    }

    /** Begins an update at age zero first, then advances once per later tick until expiry. */
    public void beginTick() {
        if (started && !isExpired()) {
            ageTicks++;
        }
        started = true;
    }

    /**
     * Returns whether the lifetime has ended.
     *
     * @return true once age reaches the configured duration
     */
    public boolean isExpired() {
        return ageTicks >= settings.getDurationTicks();
    }

    /**
     * Checks strict circle/rectangle overlap without graphical geometry.
     *
     * @param box non-null enemy hitbox at the time of impact
     * @return true for interior overlap; exact tangency is excluded
     * @throws NullPointerException if box is null
     */
    public boolean overlapsArea(Hitbox box) {
        Objects.requireNonNull(box);
        double nearestX = Math.max(box.getX(), Math.min(centerX, box.getRight()));
        double nearestY = Math.max(box.getY(), Math.min(centerY, box.getBottom()));
        return Math.hypot(nearestX - centerX, nearestY - centerY)
                < settings.getRadius() - Hitbox.CONTACT_TOLERANCE;
    }

    /**
     * Returns the captured cast identity.
     *
     * @return nonnegative session-local identity
     */
    public long getId() {
        return id;
    }

    /**
     * Returns the captured horizontal centre.
     *
     * @return finite world x
     */
    public double getCenterX() {
        return centerX;
    }

    /**
     * Returns the captured vertical centre.
     *
     * @return finite world y
     */
    public double getCenterY() {
        return centerY;
    }

    /**
     * Returns the age being processed by the next update.
     *
     * @return nonnegative simulation age, capped at the duration
     */
    public int getAgeTicks() {
        return ageTicks;
    }

    /**
     * Returns immutable gameplay settings.
     *
     * @return validated settings shared by this cast
     */
    public MeteorShowerSettings getSettings() {
        return settings;
    }
}
