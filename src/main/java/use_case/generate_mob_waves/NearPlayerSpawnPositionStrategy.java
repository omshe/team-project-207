package use_case.generate_mob_waves;

import entity.Hitbox;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * Proposes random spawn spots just outside the player's view, so a wave arrives from off-screen
 * but close enough to reach the player quickly, wherever the player is in a large world.
 *
 * <p>The view is the screen-sized rectangle centred on the player (the camera follows the
 * player). Each candidate is made in three steps:
 * <ol>
 *   <li>Pick a random distance past the view's edge, between {@code offscreenMargin} and
 *       {@code offscreenMargin + bandDepth}.</li>
 *   <li>Grow the view by that distance and pick a random point along the grown rectangle's
 *       border, with longer sides picked more often, so spots spread all around the player.</li>
 *   <li>Place the spot just outside that border, so the whole spot is out of view.</li>
 * </ol>
 *
 * <p>This strategy only decides <em>where to look</em>. The interactor still keeps only spots
 * that are inside the world, on walkable ground, not touching the player and spaced apart. Near
 * the world's edge, or when the whole world fits on screen, many or all candidates fall outside
 * the world and are skipped; combine this strategy with a fallback (see
 * {@link FirstAvailableSpawnPositionStrategy}) for maps that small.
 *
 * <p>The random number generator is passed in, so a test can use a seeded one and get the same
 * spots every run.
 */
public final class NearPlayerSpawnPositionStrategy implements SpawnPositionStrategy {
    private final Random random;
    private final double viewWidth;
    private final double viewHeight;
    private final double offscreenMargin;
    private final double bandDepth;
    private final int candidateCount;

    /**
     * Creates the strategy.
     *
     * @param random          where the randomness comes from
     * @param viewWidth       width of the visible area centred on the player, in pixels;
     *                        positive
     * @param viewHeight      height of the visible area centred on the player, in pixels;
     *                        positive
     * @param offscreenMargin smallest gap between a spot and the edge of the view, in pixels;
     *                        not negative
     * @param bandDepth       how much further out than {@code offscreenMargin} a spot may be, in
     *                        pixels; not negative
     * @param candidateCount  how many spots to try per request; at least 1
     * @throws NullPointerException     if {@code random} is null
     * @throws IllegalArgumentException if a value is out of range
     */
    public NearPlayerSpawnPositionStrategy(Random random, double viewWidth, double viewHeight,
                                           double offscreenMargin, double bandDepth,
                                           int candidateCount) {
        this.random = Objects.requireNonNull(random);
        if (!(viewWidth > 0) || !(viewHeight > 0) || !(offscreenMargin >= 0)
                || !(bandDepth >= 0) || !Double.isFinite(viewWidth + viewHeight
                + offscreenMargin + bandDepth)) {
            throw new IllegalArgumentException("View size must be positive and margins must "
                    + "not be negative");
        }
        if (candidateCount < 1) {
            throw new IllegalArgumentException("Need at least one candidate, got "
                    + candidateCount);
        }
        this.viewWidth = viewWidth;
        this.viewHeight = viewHeight;
        this.offscreenMargin = offscreenMargin;
        this.bandDepth = bandDepth;
        this.candidateCount = candidateCount;
    }

    /**
     * {@inheritDoc}
     *
     * <p>Returns {@code candidateCount} random spots, each entirely outside the view centred on
     * the player. Spots are not limited to the world; the interactor drops those outside it.
     */
    @Override
    public List<Hitbox> proposeCandidates(double enemyWidth, double enemyHeight,
                                          double worldWidth, double worldHeight,
                                          Hitbox playerHitbox) {
        double viewLeft = playerHitbox.getCenterX() - viewWidth / 2;
        double viewTop = playerHitbox.getCenterY() - viewHeight / 2;
        List<Hitbox> candidates = new ArrayList<>();
        for (int attempt = 0; attempt < candidateCount; attempt++) {
            candidates.add(randomSpotOutsideView(viewLeft, viewTop, enemyWidth, enemyHeight));
        }
        return candidates;
    }

    /** Makes one random spot just outside a randomly chosen side of the view. */
    private Hitbox randomSpotOutsideView(double viewLeft, double viewTop, double enemyWidth,
                                         double enemyHeight) {
        double gap = offscreenMargin + random.nextDouble() * bandDepth;
        // The rectangle the spot's top-left corner may lie on, grown so the spot clears the view.
        double left = viewLeft - gap - enemyWidth;
        double top = viewTop - gap - enemyHeight;
        double right = viewLeft + viewWidth + gap;
        double bottom = viewTop + viewHeight + gap;
        double horizontalSide = right - left;
        double verticalSide = bottom - top;

        // Pick a point along the whole border, so each side is chosen in proportion to its length.
        double borderPoint = random.nextDouble() * 2 * (horizontalSide + verticalSide);
        if (borderPoint < horizontalSide) {
            // Above the view.
            return new Hitbox(left + borderPoint, top, enemyWidth, enemyHeight);
        }
        if (borderPoint < 2 * horizontalSide) {
            // Below the view.
            return new Hitbox(left + borderPoint - horizontalSide, bottom, enemyWidth,
                    enemyHeight);
        }
        if (borderPoint < 2 * horizontalSide + verticalSide) {
            // Left of the view.
            return new Hitbox(left, top + borderPoint - 2 * horizontalSide, enemyWidth,
                    enemyHeight);
        }
        // Right of the view.
        return new Hitbox(right, top + borderPoint - 2 * horizontalSide - verticalSide,
                enemyWidth, enemyHeight);
    }
}
