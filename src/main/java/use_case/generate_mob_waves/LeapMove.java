package use_case.generate_mob_waves;

import entity.Enemy;
import entity.Hitbox;
import java.util.Objects;
import java.util.Optional;

/**
 * A gap-closing leap: the mob crouches, jumps through the air (over walls, water and other
 * mobs) and lands beside where the player was when it took off, hurting the player if they are
 * still at the landing spot.
 *
 * <p>When it starts, the mob picks its landing spot: on the line from itself to the player,
 * just short of touching the player, or the nearest free spot back along that line (on walkable
 * ground and not crowding another mob). The landing spot, padded on every side, is marked as
 * its danger zone for the whole crouch and flight, so the player can see where it will come
 * down and step out of the way. Counting ticks from the start:
 * <ol>
 *   <li>it crouches, standing still, for the crouch ticks;</li>
 *   <li>it flies for the flight ticks, covering an equal share of the remaining distance each
 *       tick, rising and falling along an arc (its lift);</li>
 *   <li>on the last flight tick it lands exactly on the spot and the blow lands if the player
 *       overlaps the danger zone;</li>
 *   <li>it stands still for the recovery ticks.</li>
 * </ol>
 */
public final class LeapMove implements TimedMove {
    /** Gap left between the landing spot and the player, in pixels. */
    private static final double LANDING_GAP = 2;
    /** How far back along the line each further landing spot is tried, in pixels. */
    private static final double LANDING_SEARCH_STEP = 8;

    private final String name;
    private final int damage;
    private final double landingPadding;
    private final int crouchTicks;
    private final int flightTicks;
    private final int recoveryTicks;
    private final double peakHeight;

    /**
     * Creates the move.
     *
     * @param name           the move's name, such as {@code "leap"}; not blank
     * @param damage         damage if the player is in the danger zone on landing; not
     *                       negative
     * @param landingPadding how far the danger zone reaches past the landing spot on every
     *                       side, in pixels; finite and not negative
     * @param crouchTicks    ticks crouching before take-off; at least 1
     * @param flightTicks    ticks in the air, ending with the landing; at least 1
     * @param recoveryTicks  ticks standing after landing; at least 1
     * @param peakHeight     highest lift mid-flight, in pixels; finite and not negative
     * @throws NullPointerException     if the name is null
     * @throws IllegalArgumentException if a value is out of range
     */
    public LeapMove(String name, int damage, double landingPadding, int crouchTicks,
                    int flightTicks, int recoveryTicks, double peakHeight) {
        this.name = Objects.requireNonNull(name);
        if (name.isBlank() || damage < 0 || !Double.isFinite(landingPadding)
                || landingPadding < 0 || crouchTicks < 1 || flightTicks < 1
                || recoveryTicks < 1 || !Double.isFinite(peakHeight) || peakHeight < 0) {
            throw new IllegalArgumentException("Invalid leap " + name);
        }
        this.damage = damage;
        this.landingPadding = landingPadding;
        this.crouchTicks = crouchTicks;
        this.flightTicks = flightTicks;
        this.recoveryTicks = recoveryTicks;
        this.peakHeight = peakHeight;
    }

    @Override
    public String getName() {
        return name;
    }

    /**
     * Finds where the mob would land if it leapt now: the first free spot on the line from the
     * player back toward the mob, starting just short of touching the player.
     *
     * @param enemy   the mob that would leap
     * @param context the player's position and the movement rules
     * @return the landing hitbox, or empty if no spot on the line is free (or the mob and
     *     player share a centre)
     */
    public Optional<Hitbox> findLanding(Enemy enemy, BossCombatContext context) {
        Hitbox body = enemy.getHitbox();
        Hitbox player = context.getPlayerHitbox();
        double towardX = player.getCenterX() - body.getCenterX();
        double towardY = player.getCenterY() - body.getCenterY();
        double distance = Math.hypot(towardX, towardY);
        if (distance == 0) {
            return Optional.empty();
        }
        double directionX = towardX / distance;
        double directionY = towardY / distance;

        // Back off from the player's centre along the line until the boxes no longer overlap.
        double halfWidths = (body.getWidth() + player.getWidth()) / 2;
        double halfHeights = (body.getHeight() + player.getHeight()) / 2;
        double clearance = Math.min(axisClearance(halfWidths, directionX),
                axisClearance(halfHeights, directionY)) + LANDING_GAP;

        for (double back = clearance; back < distance; back = back + LANDING_SEARCH_STEP) {
            Hitbox spot = new Hitbox(player.getCenterX() - directionX * back - body.getWidth() / 2,
                    player.getCenterY() - directionY * back - body.getHeight() / 2,
                    body.getWidth(), body.getHeight());
            if (context.getMovementSpace().canOccupy(body, spot)) {
                return Optional.of(spot);
            }
        }
        return Optional.empty();
    }

    /** Distance along the line for the boxes to clear each other on one axis. */
    private static double axisClearance(double halfSizes, double directionPart) {
        if (directionPart == 0) {
            return Double.POSITIVE_INFINITY;
        }
        return halfSizes / Math.abs(directionPart);
    }

    /**
     * Starts the leap toward the spot {@link #findLanding} gives; if there is none, the mob
     * hops in place. The spot is claimed for the whole leap, so other mobs cannot walk onto it
     * before touchdown.
     *
     * @param enemy   the mob
     * @param context the player's position and the movement rules
     */
    @Override
    public void start(Enemy enemy, BossCombatContext context) {
        Hitbox landing = findLanding(enemy, context).orElse(enemy.getHitbox());
        int landingTick = crouchTicks + flightTicks;
        enemy.startAttack(name, landingTick, landingTick + recoveryTicks);
        enemy.aimAt(landing.getCenterX(), landing.getCenterY());
        enemy.reserveSpot(landing);
        enemy.markDangerZone(new Hitbox(landing.getX() - landingPadding,
                landing.getY() - landingPadding, landing.getWidth() + 2 * landingPadding,
                landing.getHeight() + 2 * landingPadding));
    }

    @Override
    public void continueMove(Enemy enemy, BossCombatContext context) {
        boolean lands = enemy.advanceAttack();
        int tick = enemy.getTicksIntoAttack();
        int landingTick = crouchTicks + flightTicks;

        if (lands) {
            land(enemy, context);
        } else if (tick > crouchTicks && tick < landingTick) {
            fly(enemy, tick, landingTick);
        } else {
            enemy.standStill();
        }
    }

    /** One tick of flight: an equal share of the remaining distance, along a rising arc. */
    private void fly(Enemy enemy, int tick, int landingTick) {
        int ticksLeft = landingTick - tick + 1;
        double goalLeft = enemy.getAimX() - enemy.getWidth() / 2;
        double goalTop = enemy.getAimY() - enemy.getHeight() / 2;
        double remaining = Math.hypot(goalLeft - enemy.getX(), goalTop - enemy.getY());
        enemy.flyToward(goalLeft, goalTop, remaining / ticksLeft);
        double progress = (double) (tick - crouchTicks) / flightTicks;
        enemy.setLift(4 * peakHeight * progress * (1 - progress));
    }

    /** Touches down exactly on the spot, and hurts the player if they are in the zone. */
    private void land(Enemy enemy, BossCombatContext context) {
        double goalLeft = enemy.getAimX() - enemy.getWidth() / 2;
        double goalTop = enemy.getAimY() - enemy.getHeight() / 2;
        enemy.flyToward(goalLeft, goalTop, Double.MAX_VALUE);
        enemy.setLift(0);
        Optional<Hitbox> zone = enemy.getDangerZone();
        enemy.clearDangerZone();
        if (zone.isPresent() && zone.get().overlaps(context.getPlayerHitbox())) {
            context.hitPlayer(damage, enemy.getHitbox());
        }
    }
}
