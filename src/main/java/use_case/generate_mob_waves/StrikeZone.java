package use_case.generate_mob_waves;

import entity.Enemy;
import entity.Hitbox;

/**
 * The area a directional blow hits: a narrow strip running from the attacker's centre to
 * {@code reach} pixels past its edge, on whichever side (left, right, up or down) is closest to
 * where it aims. Across that line the strip is {@code thickness} pixels wide and centred on
 * the aim point, kept within the attacker's own extent, so a player off to one side is still
 * hit at the attacker's edge.
 *
 * <p>A blow lands only if the player's hitbox touches the strip ({@link #lands}): overlaps it,
 * or meets its edge. Because the strip is aimed
 * once and then stays put, a player can dodge by stepping sideways out of it, or by getting
 * behind the attacker, instead of only by running away.
 */
public final class StrikeZone {
    private final double reach;
    private final double thickness;

    /**
     * Creates the zone's shape.
     *
     * @param reach     how far past the attacker's edge the strip runs, in pixels; finite and
     *                  not negative
     * @param thickness how wide the strip is across its line, in pixels; finite and positive
     * @throws IllegalArgumentException if a value is out of range
     */
    public StrikeZone(double reach, double thickness) {
        if (!Double.isFinite(reach) || reach < 0 || !Double.isFinite(thickness)
                || thickness <= 0) {
            throw new IllegalArgumentException("Invalid strike zone: reach " + reach
                    + ", thickness " + thickness);
        }
        this.reach = reach;
        this.thickness = thickness;
    }

    /**
     * Returns how far past the attacker's edge the strip runs.
     *
     * @return the reach, in pixels
     */
    public double getReach() {
        return reach;
    }

    /**
     * Returns the strip for the attacker's locked aim ({@link Enemy#aimAt(double, double)}),
     * from where it stands now.
     *
     * @param attacker the enemy striking
     * @return the area the blow hits
     */
    public Hitbox lockedFor(Enemy attacker) {
        return stripFrom(attacker.getHitbox(), attacker.getAimX(), attacker.getAimY(),
                attacker.getAimDirectionX(), attacker.getAimDirectionY());
    }

    /**
     * Returns whether a blow aimed at the player's centre right now would hit it.
     *
     * @param attacker the enemy that would strike
     * @param player   the player's hitbox
     * @return {@code true} if the strip aimed at the player touches it
     */
    public boolean wouldHit(Enemy attacker, Hitbox player) {
        Hitbox body = attacker.getHitbox();
        double towardX = player.getCenterX() - body.getCenterX();
        double towardY = player.getCenterY() - body.getCenterY();
        if (towardX == 0 && towardY == 0) {
            towardX = 1;
        }
        Hitbox strip = stripFrom(body, player.getCenterX(), player.getCenterY(), towardX,
                towardY);
        return lands(strip, player);
    }

    /**
     * Returns whether a blow on the given strip hits the player.
     *
     * @param strip  the area the blow hits
     * @param player the player's hitbox
     * @return {@code true} if the player touches the strip (edges count)
     */
    public static boolean lands(Hitbox strip, Hitbox player) {
        return strip.touches(player);
    }

    /**
     * Builds the strip from a body toward an aim. The aim's direction picks the side; its
     * point picks where across the line the strip is centred.
     */
    private Hitbox stripFrom(Hitbox body, double aimX, double aimY, double towardX,
                             double towardY) {
        boolean horizontal = Math.abs(towardX) >= Math.abs(towardY);
        if (horizontal) {
            double centreY = clamp(aimY, body.getY(), body.getBottom());
            double top = centreY - thickness / 2;
            if (towardX >= 0) {
                double length = body.getRight() + reach - body.getCenterX();
                return new Hitbox(body.getCenterX(), top, length, thickness);
            }
            double left = body.getX() - reach;
            return new Hitbox(left, top, body.getCenterX() - left, thickness);
        }
        double centreX = clamp(aimX, body.getX(), body.getRight());
        double left = centreX - thickness / 2;
        if (towardY >= 0) {
            double length = body.getBottom() + reach - body.getCenterY();
            return new Hitbox(left, body.getCenterY(), thickness, length);
        }
        double top = body.getY() - reach;
        return new Hitbox(left, top, thickness, body.getCenterY() - top);
    }

    private static double clamp(double value, double low, double high) {
        return Math.max(low, Math.min(high, value));
    }
}
