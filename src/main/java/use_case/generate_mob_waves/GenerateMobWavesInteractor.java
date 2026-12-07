package use_case.generate_mob_waves;

import entity.Enemy;
import entity.EnemyProjectile;
import entity.EnemyWave;
import entity.Hitbox;
import entity.MovementSpace;
import entity.Player;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Application rules for the Generate Mob Waves use case, run once per simulation tick after
 * the player has moved.
 *
 * <p>Once the player has been defeated, the wave freezes: nothing is cleared, started, moved or
 * attacked, and only the current state is presented (extension 4c).
 *
 * <p>Otherwise, each tick it does these things, in order:
 * <ol>
 *   <li><b>Clear finished defeats.</b> Each defeated enemy counts one more tick; once it has
 *       been shown for the configured defeat duration, it is removed from the wave. Each living
 *       enemy that has been hurt counts one more tick since its latest hurt, so the view can
 *       show it flinch.</li>
 *   <li><b>Start a wave if one is due.</b> The first wave is due from the run's first tick,
 *       whether or not the player moves. After that, a new wave is due only once
 *       the current wave has been cleared. Each wave's size comes from
 *       {@link MobWaveSettings#getEnemiesInWave(int)}, so later waves can be bigger, and the
 *       {@link WaveRoster} decides what kind of mob each one is. A wave starts only if
 *       <em>all</em> of its enemies fit (inside the world, on walkable terrain, not touching
 *       the player, and spaced apart from each other); otherwise nothing is placed, the fail
 *       view is shown, and the next tick tries again. When a wave after the first starts, the
 *       player regains health, never above its maximum, as a reward for clearing the last one:
 *       {@link MobWaveSettings#getHealPerWave()}, or more if the last wave held a kind with a
 *       bigger {@link EnemyKind#getClearHeal()} (such as a boss).</li>
 *   <li><b>Fly missiles.</b> Every mob missile in flight moves one step. One that touches the
 *       player hurts and knocks back the player and is removed; one that leaves the world or
 *       has flown its whole range is removed, and so is a ground-bound one (a shockwave) that
 *       runs into a wall or water.</li>
 *   <li><b>Move and attack.</b> Every living enemy takes its turn through its kind's
 *       {@link EnemyBehavior}: it moves toward (or away from) the player and attacks when it can.
 *       A step is allowed only if the enemy stays inside the world, on walkable terrain, and does
 *       not come closer than the configured spacing to another living enemy. Which way a
 *       chasing mob goes is up to the {@link ChaseStrategy}: straight at the player
 *       ({@link DirectChase}) or along a route around walls and water
 *       ({@link FlowFieldChase}). A hit hurts the player and knocks it
 *       straight away from the blow ({@link Knockback}). Missiles a mob fires (arrows) are added
 *       to the wave.</li>
 *   <li><b>Present.</b> Send an immutable copy of the wave state, including defeated enemies
 *       that are still fading out, to the output boundary.</li>
 * </ol>
 *
 * <p>Contact never hurts an enemy. Combat (Cast a Spell) damages and defeats enemies; this use
 * case removes defeated ones afterwards.
 */
public class GenerateMobWavesInteractor implements GenerateMobWavesInputBoundary {
    /** Longest step, in pixels, between two checks of a straight path along the ground. */
    private static final double GROUND_PATH_STEP = 8;

    private final GenerateMobWavesDataAccessInterface dataAccess;
    private final GenerateMobWavesOutputBoundary presenter;
    private final SpawnPositionStrategy spawnPositionStrategy;
    private final MobWaveSettings settings;
    private final WaveRoster roster;
    private final Knockback knockback;
    private final ChaseStrategy chaseStrategy;
    /** The map-only standing rule, kept as one object so route-finders can rely on it. */
    private final StandableArea terrain = area -> isStandable(area);
    private final Map<String, EnemyKind> kindsByTypeId = new HashMap<>();
    private final double worldWidth;
    private final double worldHeight;

    /**
     * Creates the interactor with harmless, one-hit mobs ({@link MobCombatSettings#harmless()}).
     *
     * @param dataAccess            access to the shared player and the wave state
     * @param presenter             where each tick's result is sent
     * @param spawnPositionStrategy where to look for spawn spots
     * @param settings              enemy count, size and speed
     * @param worldWidth            world width, in pixels
     * @param worldHeight           world height, in pixels
     */
    public GenerateMobWavesInteractor(GenerateMobWavesDataAccessInterface dataAccess,
                                      GenerateMobWavesOutputBoundary presenter,
                                      SpawnPositionStrategy spawnPositionStrategy,
                                      MobWaveSettings settings,
                                      double worldWidth, double worldHeight) {
        this(dataAccess, presenter, spawnPositionStrategy, settings,
                MobCombatSettings.harmless(), worldWidth, worldHeight);
    }

    /**
     * Creates the interactor with one kind of mob: contact attackers with the size and speed in
     * {@code settings} and the health, damage, cooldown and knockback in {@code combat}.
     *
     * @param dataAccess            access to the shared player and the wave state
     * @param presenter             where each tick's result is sent
     * @param spawnPositionStrategy where to look for spawn spots
     * @param settings              enemy count, size and speed
     * @param combat                enemy health and how mobs hurt the player
     * @param worldWidth            world width, in pixels
     * @param worldHeight           world height, in pixels
     */
    public GenerateMobWavesInteractor(GenerateMobWavesDataAccessInterface dataAccess,
                                      GenerateMobWavesOutputBoundary presenter,
                                      SpawnPositionStrategy spawnPositionStrategy,
                                      MobWaveSettings settings,
                                      MobCombatSettings combat,
                                      double worldWidth, double worldHeight) {
        this(dataAccess, presenter, spawnPositionStrategy, settings,
                new SingleKindRoster(new EnemyKind(Enemy.DEFAULT_TYPE_ID,
                        settings.getEnemyWidth(), settings.getEnemyHeight(),
                        settings.getEnemySpeed(), combat.getEnemyHealth(),
                        new ContactBehavior(combat.getContactDamage(),
                                combat.getAttackCooldownTicks()))),
                new Knockback(combat.getKnockbackDistance(), combat.getKnockbackTicks()),
                worldWidth, worldHeight);
    }

    /**
     * Creates the interactor with mobs that head straight for the player
     * ({@link DirectChase}), which suits open maps.
     *
     * @param dataAccess            access to the shared player and the wave state
     * @param presenter             where each tick's result is sent
     * @param spawnPositionStrategy where to look for spawn spots
     * @param settings              wave sizes, spacing and defeat duration (the size and speed
     *                              in it are not used; each mob kind has its own)
     * @param roster                which kinds of mob each wave is made of
     * @param knockback             how far each hit pushes the player
     * @param worldWidth            world width, in pixels
     * @param worldHeight           world height, in pixels
     * @throws IllegalArgumentException if two of the roster's kinds share a type ID
     */
    public GenerateMobWavesInteractor(GenerateMobWavesDataAccessInterface dataAccess,
                                      GenerateMobWavesOutputBoundary presenter,
                                      SpawnPositionStrategy spawnPositionStrategy,
                                      MobWaveSettings settings,
                                      WaveRoster roster,
                                      Knockback knockback,
                                      double worldWidth, double worldHeight) {
        this(dataAccess, presenter, spawnPositionStrategy, settings, roster, knockback,
                new DirectChase(), worldWidth, worldHeight);
    }

    /**
     * Creates the interactor. All collaborators are injected so tests can substitute fakes.
     *
     * @param dataAccess            access to the shared player and the wave state
     * @param presenter             where each tick's result is sent
     * @param spawnPositionStrategy where to look for spawn spots
     * @param settings              wave sizes, spacing and defeat duration (the size and speed
     *                              in it are not used; each mob kind has its own)
     * @param roster                which kinds of mob each wave is made of
     * @param knockback             how far each hit pushes the player
     * @param chaseStrategy         how mobs find their way to the player
     * @param worldWidth            world width, in pixels
     * @param worldHeight           world height, in pixels
     * @throws IllegalArgumentException if two of the roster's kinds share a type ID
     */
    public GenerateMobWavesInteractor(GenerateMobWavesDataAccessInterface dataAccess,
                                      GenerateMobWavesOutputBoundary presenter,
                                      SpawnPositionStrategy spawnPositionStrategy,
                                      MobWaveSettings settings,
                                      WaveRoster roster,
                                      Knockback knockback,
                                      ChaseStrategy chaseStrategy,
                                      double worldWidth, double worldHeight) {
        this.chaseStrategy = chaseStrategy;
        this.dataAccess = dataAccess;
        this.presenter = presenter;
        this.spawnPositionStrategy = spawnPositionStrategy;
        this.settings = settings;
        this.roster = roster;
        this.knockback = knockback;
        this.worldWidth = worldWidth;
        this.worldHeight = worldHeight;
        for (EnemyKind kind : roster.getKinds()) {
            if (kindsByTypeId.put(kind.getTypeId(), kind) != null) {
                throw new IllegalArgumentException("Two mob kinds share the type ID "
                        + kind.getTypeId());
            }
        }
    }

    @Override
    public void execute(GenerateMobWavesInputData inputData) {
        EnemyWave wave = dataAccess.getEnemyWave();
        Player player = dataAccess.getPlayer();
        final Hitbox playerHitbox = hitboxOf(player);

        // A defeated player ends the game: freeze the wave and only show where it stands.
        if (!player.isAlive()) {
            presenter.prepareSuccessView(buildOutputData(wave, 0));
            return;
        }

        // Step 1: remove defeated enemies that have finished fading out, and count the time
        // since each living enemy was last hurt.
        clearFinishedDefeats(wave);
        advanceHurtTimers(wave);

        // Step 2: start a wave if one is due. Clearing a wave earns the player the health that
        // wave was worth (read before the next wave replaces it).
        int healed = 0;
        if (isWaveDue(wave)) {
            boolean clearedWave = wave.isCleared();
            int earnedHeal = wave.getClearHeal();
            boolean waveStarted = tryStartWave(wave, playerHitbox);
            if (waveStarted && clearedWave) {
                healed = player.heal(earnedHeal);
            }
            if (!waveStarted) {
                int dueWaveNumber = wave.getNextWaveNumber();
                presenter.prepareFailView(buildOutputData(wave, 0),
                        "Wave " + dueWaveNumber + " could not start: not enough free space. "
                                + "Trying again.");
                return;
            }
        }

        // Step 3: missiles already in flight move, and hit or leave the world.
        flyMissiles(wave, player, playerHitbox);

        // Step 4: every living enemy takes its turn: it moves and attacks the way its kind does.
        // The list holds the live enemies, so each one sees where the earlier ones have already
        // moved. Once a hit defeats the player, nobody else acts.
        List<Enemy> livingEnemies = wave.getActiveEnemies();
        for (Enemy enemy : livingEnemies) {
            if (!player.isAlive()) {
                break;
            }
            kindOf(enemy).getBehavior().act(enemy,
                    new TurnContext(wave, player, playerHitbox,
                            movementSpaceFor(enemy, livingEnemies)));
        }

        // Step 5: present.
        presenter.prepareSuccessView(buildOutputData(wave, healed));
    }

    /**
     * Finds the kind of a living enemy by its type ID.
     *
     * @throws IllegalStateException if the roster has no kind with that ID
     */
    private EnemyKind kindOf(Enemy enemy) {
        EnemyKind kind = kindsByTypeId.get(enemy.getTypeId());
        if (kind == null) {
            throw new IllegalStateException("No mob kind for type " + enemy.getTypeId());
        }
        return kind;
    }

    /**
     * Moves every mob missile one step. A missile whose path this step touches the player (the
     * whole path is checked, so it cannot slip past a corner) hits it (see
     * {@link #hitPlayer}) and is removed; one that has left the world is removed. A missile only
     * reaches as far as its range still allows, and one travelling along the ground must reach
     * the player without crossing any part of a wall or water on the way (its whole swept path
     * is checked, corners included), or the obstacle stops it first.
     */
    private void flyMissiles(EnemyWave wave, Player player, Hitbox playerHitbox) {
        for (EnemyProjectile missile : wave.getEnemyProjectiles()) {
            Hitbox before = missile.getHitbox();
            // The share of this step the missile can fly before its range runs out.
            double reach = missile.getNextStepReach();
            missile.move();
            Hitbox after = missile.getHitbox();
            double deltaX = after.getX() - before.getX();
            double deltaY = after.getY() - before.getY();
            double contact = before.firstContactAlong(deltaX, deltaY, playerHitbox);
            boolean reachesPlayer = contact <= reach;
            if (reachesPlayer && missile.isGroundBound()) {
                reachesPlayer = staysOnGround(before, deltaX * contact, deltaY * contact);
            }
            if (reachesPlayer) {
                // Push the player away from where the missile touched it, not from where the
                // step ended: a fast missile can end the step past the player. The missile's
                // own flight decides which side of the player it comes from.
                Hitbox atContact = new Hitbox(before.getX() + deltaX * contact,
                        before.getY() + deltaY * contact, before.getWidth(), before.getHeight());
                hitPlayer(player, playerHitbox, missile.getDamage(), atContact, deltaX);
                wave.removeEnemyProjectile(missile);
            } else if (contact <= reach || hasLanded(missile, before, after)) {
                // Contact without reaching the player means an obstacle stopped it first.
                wave.removeEnemyProjectile(missile);
            }
        }
    }

    /**
     * Returns whether a missile that missed is done: it has left the world, flown its whole
     * range, or (travelling along the ground) run into a wall or water anywhere on this step.
     */
    private boolean hasLanded(EnemyProjectile missile, Hitbox before, Hitbox after) {
        if (!after.isInsideWorld(worldWidth, worldHeight) || missile.hasFlownFullRange()) {
            return true;
        }
        return missile.isGroundBound() && !staysOnGround(before,
                after.getX() - before.getX(), after.getY() - before.getY());
    }

    /**
     * Returns whether a box sliding by the given offset stays on standable ground the whole
     * way. The slide is split into pieces no longer than {@link #GROUND_PATH_STEP}, and each
     * piece checks the whole rectangle the box sweeps through on it, so not even the corner of
     * a wall can slip between two checks. (On a diagonal piece that rectangle is slightly
     * larger than the swept area, so a box may stop at most a few pixels early beside a corner.)
     */
    private boolean staysOnGround(Hitbox start, double offsetX, double offsetY) {
        int pieces = Math.max(1, (int) Math.ceil(Math.hypot(offsetX, offsetY)
                / GROUND_PATH_STEP));
        for (int piece = 1; piece <= pieces; piece++) {
            double fromShare = (double) (piece - 1) / pieces;
            double toShare = (double) piece / pieces;
            if (!isStandable(sweptBox(start, offsetX * fromShare, offsetY * fromShare,
                    offsetX * toShare, offsetY * toShare))) {
                return false;
            }
        }
        return true;
    }

    /**
     * Returns the rectangle a box covers while sliding in a straight line from one offset to
     * another: the smallest rectangle holding the box at both ends.
     */
    private static Hitbox sweptBox(Hitbox start, double fromX, double fromY, double toX,
                                   double toY) {
        double left = start.getX() + Math.min(fromX, toX);
        double top = start.getY() + Math.min(fromY, toY);
        return new Hitbox(left, top, start.getWidth() + Math.abs(toX - fromX),
                start.getHeight() + Math.abs(toY - fromY));
    }

    /** Pushes the player straight away from the source, unless it is defeated: harmless. */
    private void pushPlayer(Player player, Hitbox playerHitbox, Hitbox source) {
        if (!player.isAlive()) {
            return;
        }
        player.knockBack(playerHitbox.getCenterX() - source.getCenterX(),
                playerHitbox.getCenterY() - source.getCenterY(),
                knockback.getDistance(), knockback.getTicks());
    }

    /**
     * Returns whether a box can slide in a straight line from {@code from} until it touches
     * {@code to}, staying on standable ground. The path is checked in steps no longer than
     * {@link #GROUND_PATH_STEP}, each sweeping the whole rectangle the box slides through, so
     * not even a wall corner can hide between two checks. The slide ends with the box centred
     * on {@code to}, where it always touches it, so a path that is clear up to the last step
     * reaches it.
     */
    private boolean hasGroundPath(Hitbox from, Hitbox to) {
        double towardX = to.getCenterX() - from.getCenterX();
        double towardY = to.getCenterY() - from.getCenterY();
        int steps = Math.max(1, (int) Math.ceil(Math.hypot(towardX, towardY)
                / GROUND_PATH_STEP));
        for (int step = 0; step < steps; step++) {
            double share = (double) step / steps;
            Hitbox along = new Hitbox(from.getX() + towardX * share,
                    from.getY() + towardY * share, from.getWidth(), from.getHeight());
            if (along.touches(to)) {
                return true;
            }
            // Check the whole slide from the last check to here, so a wall corner cannot hide
            // between two checks.
            double lastShare = (double) Math.max(0, step - 1) / steps;
            if (!isStandable(sweptBox(from, towardX * lastShare, towardY * lastShare,
                    towardX * share, towardY * share))) {
                return false;
            }
        }
        return true;
    }

    /**
     * Hurts the player and pushes it straight away from the blow, unless it is defeated. A
     * raised shield facing the blow takes it instead (Use Case 11): the shield breaks and the
     * player loses no health, but is still pushed away, as with any blow.
     *
     * @param attackTravelX the blow's horizontal direction: negative when it comes from the
     *                      player's right, moving left, and positive when it comes from the left
     */
    private void hitPlayer(Player player, Hitbox playerHitbox, int damage, Hitbox source,
                           double attackTravelX) {
        if (!player.isAlive()) {
            return;
        }
        boolean blocked = dataAccess.getShield().absorb(attackTravelX, player.isFacingLeft());
        if (blocked) {
            // The shield took the blow: only a harmless push, so the player does not flinch.
            pushPlayer(player, playerHitbox, source);
            return;
        }
        player.takeHit(damage, playerHitbox.getCenterX() - source.getCenterX(),
                playerHitbox.getCenterY() - source.getCenterY(),
                knockback.getDistance(), knockback.getTicks());
    }

    /** One enemy's view of the tick: the player, its movement rules, and how to hit and shoot. */
    private final class TurnContext implements BossCombatContext {
        private final EnemyWave wave;
        private final Player player;
        private final Hitbox playerHitbox;
        private final MovementSpace movementSpace;

        private TurnContext(EnemyWave wave, Player player, Hitbox playerHitbox,
                            MovementSpace movementSpace) {
            this.wave = wave;
            this.player = player;
            this.playerHitbox = playerHitbox;
            this.movementSpace = movementSpace;
        }

        @Override
        public Hitbox getPlayerHitbox() {
            return playerHitbox;
        }

        @Override
        public MovementSpace getMovementSpace() {
            return movementSpace;
        }

        @Override
        public MovementSpace getGroundSpace() {
            return (current, next) -> isStandable(next);
        }

        @Override
        public void chasePlayer(Enemy chaser) {
            chaseStrategy.chase(chaser, playerHitbox, movementSpace, terrain);
        }

        @Override
        public void hitPlayer(int damage, Hitbox source) {
            // A melee blow travels from the attacker toward the player.
            double attackTravelX = playerHitbox.getCenterX() - source.getCenterX();
            GenerateMobWavesInteractor.this.hitPlayer(player, playerHitbox, damage, source,
                    attackTravelX);
        }

        @Override
        public void shovePlayer(Hitbox source) {
            // A blow that just landed already pushes the player away; a shove on top would
            // replace that push and end its hurt flash early.
            if (player.isHurt()) {
                return;
            }
            pushPlayer(player, playerHitbox, source);
        }

        @Override
        public boolean hasGroundPath(Hitbox from, Hitbox to) {
            return GenerateMobWavesInteractor.this.hasGroundPath(from, to);
        }

        @Override
        public void fireProjectile(EnemyProjectile projectile) {
            wave.addEnemyProjectile(projectile);
        }
    }

    /**
     * Counts one more tick for every defeated enemy and removes those that have been shown for
     * the whole defeat duration.
     */
    private void clearFinishedDefeats(EnemyWave wave) {
        for (Enemy enemy : wave.getDefeatedEnemies()) {
            enemy.advanceDefeatTimer();
            if (enemy.getTicksSinceDefeat() >= settings.getDefeatDurationTicks()) {
                wave.removeEnemy(enemy);
            }
        }
    }

    /** Counts one more tick since its latest hurt for every living enemy that has been hurt. */
    private static void advanceHurtTimers(EnemyWave wave) {
        for (Enemy enemy : wave.getActiveEnemies()) {
            enemy.advanceHurtTimer();
        }
    }

    /**
     * Builds the movement rules for one enemy for this tick.
     *
     * @param mover  the enemy about to move
     * @param others the living enemies; {@code mover} itself is skipped
     * @return a space that allows a step only inside the world, on walkable terrain, and
     *     without crowding another living enemy
     */
    private MovementSpace movementSpaceFor(Enemy mover, List<Enemy> others) {
        return (current, next) -> isStandable(next)
                && keepsSpacing(mover, current, next, others);
    }

    /** An enemy may stand anywhere fully inside the world on walkable terrain. */
    private boolean isStandable(Hitbox area) {
        return area.isInsideWorld(worldWidth, worldHeight) && dataAccess.isWalkable(area);
    }

    /**
     * Returns whether a step keeps the mover from crowding the other living enemies.
     *
     * <p>A step is fine if, after it, the mover is at least the spacing away from every other
     * enemy. If it would be closer than that to one of them, it is still allowed as long as it
     * does not bring the two any closer than they already are, so enemies that start too close
     * can always slide apart instead of freezing.
     *
     * <p>A spot another enemy has claimed to land on counts as occupied too, so nothing walks
     * onto it while that enemy is in the air.
     */
    private boolean keepsSpacing(Enemy mover, Hitbox current, Hitbox next, List<Enemy> others) {
        for (Enemy other : others) {
            if (other == mover) {
                continue;
            }
            if (!keepsSpacingFrom(other.getHitbox(), current, next)) {
                return false;
            }
            Optional<Hitbox> landing = other.getReservedSpot();
            if (landing.isPresent() && !keepsSpacingFrom(landing.get(), current, next)) {
                return false;
            }
        }
        return true;
    }

    /** Applies the spacing rule above to one occupied area. */
    private boolean keepsSpacingFrom(Hitbox occupied, Hitbox current, Hitbox next) {
        double spacing = settings.getEnemySpacing();
        double separationAfter = next.separationFrom(occupied);
        if (separationAfter >= spacing - Hitbox.CONTACT_TOLERANCE) {
            return true;
        }
        double separationBefore = current.separationFrom(occupied);
        return separationAfter >= separationBefore - Hitbox.CONTACT_TOLERANCE;
    }

    /**
     * Decides whether a wave should start this tick.
     *
     * <p>The first wave is due from the run's first update, as soon as the player is in the
     * arena (use-case step 1), whether or not they move. If it cannot be placed, it stays due and
     * is retried on every later tick (extension 2a). After the first wave, a new wave is due only
     * when the current one is cleared (step 8; extension 8a covers enemies remaining, alive or
     * dying).
     */
    private boolean isWaveDue(EnemyWave wave) {
        if (!wave.hasStarted()) {
            return true;
        }
        return wave.isCleared();
    }

    /**
     * Tries to place a whole wave and start it.
     *
     * @return {@code true} if the wave started; {@code false} if not every enemy fit, in which
     *     case the wave state is unchanged (no partial wave)
     */
    private boolean tryStartWave(EnemyWave wave, Hitbox playerHitbox) {
        int waveNumber = wave.getNextWaveNumber();
        List<EnemyKind> kinds = roster.chooseKinds(waveNumber,
                settings.getEnemiesInWave(waveNumber));
        List<Hitbox> spawnSpots = chooseSpawnSpots(playerHitbox, kinds);
        if (spawnSpots.size() < kinds.size()) {
            return false;
        }

        // Later waves are faster: every mob's base speed is scaled by the wave's multiplier.
        double speedMultiplier = settings.getSpeedMultiplier(waveNumber);
        List<Enemy> enemies = new ArrayList<>();
        for (int index = 0; index < kinds.size(); index++) {
            EnemyKind kind = kinds.get(index);
            Hitbox spot = spawnSpots.get(index);
            enemies.add(new Enemy(kind.getTypeId(), spot.getX(), spot.getY(), kind.getWidth(),
                    kind.getHeight(), kind.getSpeed() * speedMultiplier, kind.getMaxHealth()));
        }
        wave.startNextWave(enemies, clearHealFor(kinds));
        return true;
    }

    /** The usual heal, or more if a kind in the wave (such as a boss) is worth more. */
    private int clearHealFor(List<EnemyKind> kinds) {
        int heal = settings.getHealPerWave();
        for (EnemyKind kind : kinds) {
            heal = Math.max(heal, kind.getClearHeal());
        }
        return heal;
    }

    /**
     * Picks one valid spawn spot per mob, in order: for each mob, the first of the strategy's
     * candidates (proposed at that mob's size) that is valid and clear of the spots already
     * chosen.
     *
     * <p>The search is finite: each mob's candidates are checked once, and the search stops at
     * the first mob that has no valid spot.
     *
     * @param kinds the kinds of the wave's mobs, in spawn order
     * @return one spot per mob, in the same order, or fewer if a mob had no valid spot
     */
    private List<Hitbox> chooseSpawnSpots(Hitbox playerHitbox, List<EnemyKind> kinds) {
        List<Hitbox> chosen = new ArrayList<>();
        for (EnemyKind kind : kinds) {
            Hitbox spot = firstValidSpot(spawnPositionStrategy.proposeCandidates(
                    kind.getWidth(), kind.getHeight(), worldWidth, worldHeight, playerHitbox),
                    playerHitbox, chosen);
            if (spot == null) {
                return chosen;
            }
            chosen.add(spot);
        }
        return chosen;
    }

    /** Returns the first candidate that is a valid spawn spot, or null if none is. */
    private Hitbox firstValidSpot(List<Hitbox> candidates, Hitbox playerHitbox,
                                  List<Hitbox> alreadyChosen) {
        for (Hitbox candidate : candidates) {
            if (isValidSpawnSpot(candidate, playerHitbox, alreadyChosen)) {
                return candidate;
            }
        }
        return null;
    }

    /**
     * A spawn spot is valid if it is fully inside the world on walkable terrain, does not touch
     * the player, and is at least the enemy spacing away from every spot already chosen (and
     * never touching one, even when the spacing is zero).
     */
    private boolean isValidSpawnSpot(Hitbox candidate, Hitbox playerHitbox,
                                     List<Hitbox> alreadyChosen) {
        if (!isStandable(candidate)) {
            return false;
        }
        if (candidate.touches(playerHitbox)) {
            return false;
        }
        for (Hitbox other : alreadyChosen) {
            if (candidate.touches(other)) {
                return false;
            }
            if (candidate.separationFrom(other)
                    < settings.getEnemySpacing() - Hitbox.CONTACT_TOLERANCE) {
                return false;
            }
        }
        return true;
    }

    /** The player is a square; this converts it to a hitbox without changing Player itself. */
    private static Hitbox hitboxOf(Player player) {
        return new Hitbox(player.getX(), player.getY(), player.getSize(), player.getSize());
    }

    /**
     * Copies the live entities, alive or fading out, and how much the player healed this tick
     * into immutable output values.
     */
    private GenerateMobWavesOutputData buildOutputData(EnemyWave wave, int healed) {
        List<EnemyOutputData> enemyData = new ArrayList<>();
        for (Enemy enemy : wave.getRemainingEnemies()) {
            EnemyOutputData.Status status = new EnemyOutputData.Status(enemy.getAttackId(),
                    enemy.hasBeenHurt(), enemy.getTicksSinceHurt(), enemy.isEnraged(),
                    kindOf(enemy).isBoss(), enemy.getLift(), dangerZoneOf(enemy));
            enemyData.add(new EnemyOutputData(enemy.getX(), enemy.getY(), enemy.getWidth(),
                    enemy.getHeight(), enemy.isMoving(), enemy.isFacingLeft(),
                    enemy.isDefeated(), enemy.getTicksSinceDefeat(), enemy.getHealth(),
                    enemy.getMaxHealth(), enemy.getTypeId(), enemy.isAttacking(),
                    enemy.getTicksIntoAttack(), status));
        }
        List<EnemyProjectileOutputData> missiles = new ArrayList<>();
        for (EnemyProjectile missile : wave.getEnemyProjectiles()) {
            Hitbox box = missile.getHitbox();
            missiles.add(new EnemyProjectileOutputData(missile.getTypeId(), box.getX(),
                    box.getY(), box.getWidth(), box.getHeight(), missile.getVelocityX(),
                    missile.getVelocityY(), missile.getTicksInFlight()));
        }
        return new GenerateMobWavesOutputData(wave.getWaveNumber(), enemyData, missiles,
                healed);
    }

    /** The area an enemy's next blow will land on, or {@code null} if none is marked. */
    private static EnemyOutputData.Area dangerZoneOf(Enemy enemy) {
        Optional<Hitbox> zone = enemy.getDangerZone();
        if (zone.isEmpty()) {
            return null;
        }
        Hitbox area = zone.get();
        return new EnemyOutputData.Area(area.getX(), area.getY(), area.getWidth(),
                area.getHeight());
    }
}
