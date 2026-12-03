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
 *   <li><b>Start a wave if one is due.</b> The first wave is due on the first tick where the
 *       player asks to move (a non-zero direction). After that, a new wave is due only once
 *       the current wave has been cleared. Each wave's size comes from
 *       {@link MobWaveSettings#getEnemiesInWave(int)}, so later waves can be bigger, and the
 *       {@link WaveRoster} decides what kind of mob each one is. A wave starts only if
 *       <em>all</em> of its enemies fit (inside the world, on walkable terrain, not touching
 *       the player, and spaced apart from each other); otherwise nothing is placed, the fail
 *       view is shown, and the next tick tries again. When a wave after the first starts, the
 *       player regains {@link MobWaveSettings#getHealPerWave()} health, never above its
 *       maximum, as a reward for clearing the last one.</li>
 *   <li><b>Fly missiles.</b> Every mob missile in flight moves one step. One that touches the
 *       player hurts and knocks back the player and is removed; one that leaves the world is
 *       removed.</li>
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
            presenter.prepareSuccessView(buildOutputData(wave));
            return;
        }

        // Step 1: remove defeated enemies that have finished fading out, and count the time
        // since each living enemy was last hurt.
        clearFinishedDefeats(wave);
        advanceHurtTimers(wave);

        // Step 2: start a wave if one is due. Clearing a wave earns the player some health back.
        int healed = 0;
        if (isWaveDue(wave, inputData)) {
            boolean waveStarted = tryStartWave(wave, playerHitbox);
            if (waveStarted && wave.getWaveNumber() > 1) {
                healed = player.heal(settings.getHealPerWave());
            }
            if (!waveStarted) {
                int dueWaveNumber = wave.getWaveNumber() + 1;
                presenter.prepareFailView(buildOutputData(wave),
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
     * whole path is checked, so it cannot slip past a corner) hurts it, pushes it away from the
     * point of contact, and is removed; one that has left the world is removed.
     */
    private void flyMissiles(EnemyWave wave, Player player, Hitbox playerHitbox) {
        for (EnemyProjectile missile : wave.getEnemyProjectiles()) {
            Hitbox before = missile.getHitbox();
            missile.move();
            Hitbox after = missile.getHitbox();
            double deltaX = after.getX() - before.getX();
            double deltaY = after.getY() - before.getY();
            double contact = before.firstContactAlong(deltaX, deltaY, playerHitbox);
            if (contact <= 1) {
                // Push the player away from where the missile touched it, not from where the
                // step ended: a fast missile can end the step past the player.
                Hitbox atContact = new Hitbox(before.getX() + deltaX * contact,
                        before.getY() + deltaY * contact, before.getWidth(), before.getHeight());
                hitPlayer(player, playerHitbox, missile.getDamage(), atContact);
                wave.removeEnemyProjectile(missile);
            } else if (!after.isInsideWorld(worldWidth, worldHeight)) {
                wave.removeEnemyProjectile(missile);
            }
        }
    }

    /** Hurts the player and pushes it straight away from the blow, unless it is defeated. */
    private void hitPlayer(Player player, Hitbox playerHitbox, int damage, Hitbox source) {
        if (!player.isAlive()) {
            return;
        }
        player.takeDamage(damage);
        player.knockBack(playerHitbox.getCenterX() - source.getCenterX(),
                playerHitbox.getCenterY() - source.getCenterY(),
                knockback.getDistance(), knockback.getTicks());
    }

    /** One enemy's view of the tick: the player, its movement rules, and how to hit and shoot. */
    private final class TurnContext implements CombatContext {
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
        public void chasePlayer(Enemy chaser) {
            chaseStrategy.chase(chaser, playerHitbox, movementSpace, terrain);
        }

        @Override
        public void hitPlayer(int damage, Hitbox source) {
            GenerateMobWavesInteractor.this.hitPlayer(player, playerHitbox, damage, source);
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
     */
    private boolean keepsSpacing(Enemy mover, Hitbox current, Hitbox next, List<Enemy> others) {
        double spacing = settings.getEnemySpacing();
        for (Enemy other : others) {
            if (other == mover) {
                continue;
            }
            Hitbox otherHitbox = other.getHitbox();
            double separationAfter = next.separationFrom(otherHitbox);
            if (separationAfter >= spacing - Hitbox.CONTACT_TOLERANCE) {
                continue;
            }
            double separationBefore = current.separationFrom(otherHitbox);
            if (separationAfter < separationBefore - Hitbox.CONTACT_TOLERANCE) {
                return false;
            }
        }
        return true;
    }

    /**
     * Decides whether a wave should start this tick.
     *
     * <p>Before the first wave, the trigger is the player's first movement request (use-case
     * step 1; extension 1a covers no request). That trigger is remembered, so if the first wave
     * cannot be placed, it stays due and is retried on every later tick, even while the player
     * stands still (extension 2a). After the first wave, a new wave is due only when the current
     * one is cleared (step 8; extension 8a covers enemies remaining, alive or dying).
     */
    private boolean isWaveDue(EnemyWave wave, GenerateMobWavesInputData inputData) {
        if (!wave.hasStarted()) {
            if (isMovementRequested(inputData)) {
                wave.triggerEncounter();
            }
            return wave.isEncounterTriggered();
        }
        return wave.isCleared();
    }

    private boolean isMovementRequested(GenerateMobWavesInputData inputData) {
        return inputData.getMoveX() != 0 || inputData.getMoveY() != 0;
    }

    /**
     * Tries to place a whole wave and start it.
     *
     * @return {@code true} if the wave started; {@code false} if not every enemy fit, in which
     *     case the wave state is unchanged (no partial wave)
     */
    private boolean tryStartWave(EnemyWave wave, Hitbox playerHitbox) {
        int waveNumber = wave.getWaveNumber() + 1;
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
        wave.startNextWave(enemies);
        return true;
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

    /** Copies the live entities, alive or fading out, into immutable output values. */
    private static GenerateMobWavesOutputData buildOutputData(EnemyWave wave) {
        return buildOutputData(wave, 0);
    }

    /** Copies the live entities and how much the player healed this tick. */
    private static GenerateMobWavesOutputData buildOutputData(EnemyWave wave, int healed) {
        List<EnemyOutputData> enemyData = new ArrayList<>();
        for (Enemy enemy : wave.getRemainingEnemies()) {
            EnemyOutputData.Status status = new EnemyOutputData.Status(enemy.hasBeenHurt(),
                    enemy.getTicksSinceHurt());
            enemyData.add(new EnemyOutputData(enemy.getX(), enemy.getY(), enemy.getWidth(),
                    enemy.getHeight(), enemy.isMoving(), enemy.isFacingLeft(),
                    enemy.isDefeated(), enemy.getTicksSinceDefeat(), enemy.getHealth(),
                    enemy.getMaxHealth(), enemy.getTypeId(), enemy.isAttacking(),
                    enemy.getTicksIntoAttack(), status));
        }
        List<EnemyProjectileOutputData> missiles = new ArrayList<>();
        for (EnemyProjectile missile : wave.getEnemyProjectiles()) {
            Hitbox box = missile.getHitbox();
            missiles.add(new EnemyProjectileOutputData(box.getX(), box.getY(), box.getWidth(),
                    box.getHeight(), missile.getVelocityX(), missile.getVelocityY()));
        }
        return new GenerateMobWavesOutputData(wave.getWaveNumber(), enemyData, missiles,
                healed);
    }
}
