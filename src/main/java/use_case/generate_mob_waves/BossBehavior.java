package use_case.generate_mob_waves;

import entity.Enemy;
import entity.Hitbox;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * A boss, like the werebear, with a move for every distance and an enraged second phase.
 *
 * <p>Each tick, after counting its cooldowns, the boss does the first of these that applies:
 * <ol>
 *   <li><b>Playing a move:</b> it carries on with the move in progress (see {@link TimedMove}).
 *       When the move ends, a short <b>lockout</b> starts: no new move until it is over, so the
 *       boss never chains one move straight into the next.</li>
 *   <li><b>Enraging:</b> once its health falls to the {@link EnrageRule}'s share, it becomes
 *       faster for good and plays its roar. From then on it uses the enraged pace.</li>
 *   <li><b>Locked out:</b> it chases the player until the lockout is over.</li>
 *   <li><b>Slamming</b> (long and middle range): if its slam cooldown is over, the player is
 *       out of swipe reach, and the shockwave would reach them along clear ground. The first
 *       slam comes one whole slam cooldown after the boss appears.</li>
 *   <li><b>Leaping</b> (long range): if its leap cooldown is over, the gap suits a leap
 *       ({@link BossRanges}) and there is somewhere to land.</li>
 *   <li><b>Swiping</b> (close range): if its attack cooldown is over and a swipe aimed at the
 *       player would hit them.</li>
 *   <li><b>Lunging</b> (middle range): if its attack cooldown is over and the player is
 *       beyond swipe reach, with a gap that suits the combo. The swipe and the combo share one
 *       cooldown.</li>
 *   <li><b>Squaring up:</b> if the player is within swipe reach but off to one side, so a swipe
 *       would miss, it sidesteps to line up with them. If something blocks the sidestep, it
 *       chases instead.</li>
 *   <li><b>Chasing:</b> otherwise it chases the player like any other mob.</li>
 * </ol>
 * Distances are gaps between the boss's and the player's hitboxes.
 */
public final class BossBehavior implements EnemyBehavior<BossCombatContext> {
    /** Name of the pause after every move. */
    static final String LOCKOUT = "lockout";

    private final StrikeMove swipe;
    private final TimedMove combo;
    private final SlamWaveMove slam;
    private final LeapMove leap;
    private final BossRanges ranges;
    private final BossPace calmPace;
    private final EnrageRule enrage;
    private final Map<String, TimedMove> movesByName = new HashMap<>();

    /**
     * Creates the behaviour.
     *
     * @param swipe    the close-range blow
     * @param combo    the lunging combo, for a player a little further away
     * @param slam     the shockwave slam, on its own cooldown; its name also names that cooldown
     * @param leap     the gap-closing leap, on its own cooldown; its name also names that
     *                 cooldown
     * @param ranges   which gaps suit the combo and the leap
     * @param calmPace attack timing before the boss is enraged
     * @param enrage   when and how it becomes enraged
     * @throws NullPointerException     if an argument is null
     * @throws IllegalArgumentException if two moves share a name, or one is named
     *     {@value #LOCKOUT}
     */
    public BossBehavior(StrikeMove swipe, TimedMove combo, SlamWaveMove slam, LeapMove leap,
                        BossRanges ranges, BossPace calmPace, EnrageRule enrage) {
        this.swipe = Objects.requireNonNull(swipe);
        this.combo = Objects.requireNonNull(combo);
        this.slam = Objects.requireNonNull(slam);
        this.leap = Objects.requireNonNull(leap);
        this.ranges = Objects.requireNonNull(ranges);
        this.calmPace = Objects.requireNonNull(calmPace);
        this.enrage = Objects.requireNonNull(enrage);
        register(swipe);
        register(combo);
        register(slam);
        register(leap);
        register(enrage.getRoar());
    }

    private void register(TimedMove move) {
        if (LOCKOUT.equals(move.getName())) {
            throw new IllegalArgumentException("A boss move may not be named " + LOCKOUT);
        }
        if (movesByName.put(move.getName(), move) != null) {
            throw new IllegalArgumentException("Two boss moves share the name "
                    + move.getName());
        }
    }

    @Override
    public void act(Enemy enemy, BossCombatContext context) {
        enemy.advanceAttackCooldown();
        if (enemy.isAttacking()) {
            moveInProgress(enemy).continueMove(enemy, context);
            if (!enemy.isAttacking()) {
                enemy.startCooldown(LOCKOUT, paceOf(enemy).getLockoutTicks());
            }
            return;
        }

        // The first slam waits a whole cooldown, so the boss never slams as it appears.
        if (!enemy.hasStartedCooldown(slam.getName())) {
            enemy.startCooldown(slam.getName(), paceOf(enemy).getSlamCooldownTicks());
        }

        if (enrage.isDue(enemy)) {
            enemy.enrage(enrage.getSpeedMultiplier());
            enrage.getRoar().start(enemy, context);
            return;
        }

        if (!enemy.isCooldownOver(LOCKOUT)) {
            context.chasePlayer(enemy);
            return;
        }
        startMoveOrMove(enemy, context);
    }

    /** Starts whichever move suits the player's distance, or moves to set one up. */
    private void startMoveOrMove(Enemy enemy, BossCombatContext context) {
        BossPace pace = paceOf(enemy);
        Hitbox player = context.getPlayerHitbox();
        double gap = enemy.getHitbox().separationFrom(player);
        boolean swipeWouldHit = swipe.wouldHit(enemy, player);
        boolean beyondSwipeReach = gap > swipe.getReach() + Hitbox.CONTACT_TOLERANCE;

        if (enemy.isCooldownOver(slam.getName()) && beyondSwipeReach
                && slam.hasClearShot(enemy, context)) {
            slam.start(enemy, context);
            enemy.startCooldown(slam.getName(), pace.getSlamCooldownTicks());
            return;
        }
        if (enemy.isCooldownOver(leap.getName()) && ranges.suitsLeap(gap)
                && leap.findLanding(enemy, context).isPresent()) {
            leap.start(enemy, context);
            enemy.startCooldown(leap.getName(), pace.getLeapCooldownTicks());
            return;
        }
        if (enemy.isReadyToAttack() && swipeWouldHit) {
            swipe.start(enemy, context);
            enemy.startAttackCooldown(pace.getAttackCooldownTicks());
            return;
        }
        if (enemy.isReadyToAttack() && beyondSwipeReach && ranges.suitsCombo(gap)) {
            combo.start(enemy, context);
            enemy.startAttackCooldown(pace.getAttackCooldownTicks());
            return;
        }
        if (!swipeWouldHit && !beyondSwipeReach) {
            boolean steppedAside = squareUp(enemy, player, context);
            if (steppedAside) {
                return;
            }
            // Something blocks the sidestep: chase instead, which can route around it, so the
            // boss never stands stuck beside an obstacle.
        }
        context.chasePlayer(enemy);
    }

    /**
     * Sidesteps to line up with a player who is close but off to one side: along the boss's
     * shorter axis to the player, toward the player's centre line. Returns whether the boss
     * moved; it does not when something blocks the sidestep.
     */
    private static boolean squareUp(Enemy enemy, Hitbox player, BossCombatContext context) {
        Hitbox body = enemy.getHitbox();
        double towardX = player.getCenterX() - body.getCenterX();
        double towardY = player.getCenterY() - body.getCenterY();
        if (Math.abs(towardX) >= Math.abs(towardY)) {
            enemy.moveToward(enemy.getX(), enemy.getY() + towardY, context.getMovementSpace());
        } else {
            enemy.moveToward(enemy.getX() + towardX, enemy.getY(), context.getMovementSpace());
        }
        boolean movedX = enemy.getX() != body.getX();
        boolean movedY = enemy.getY() != body.getY();
        return movedX || movedY;
    }

    /** The calm pace before the boss is enraged, the enraged pace after. */
    private BossPace paceOf(Enemy enemy) {
        if (enemy.isEnraged()) {
            return enrage.getEnragedPace();
        }
        return calmPace;
    }

    /**
     * Finds the move the enemy is playing, by the attack name it carries.
     *
     * @throws IllegalStateException if the enemy is playing a move this boss does not have
     */
    private TimedMove moveInProgress(Enemy enemy) {
        TimedMove move = movesByName.get(enemy.getAttackId());
        if (move == null) {
            throw new IllegalStateException("No boss move named " + enemy.getAttackId());
        }
        return move;
    }
}
