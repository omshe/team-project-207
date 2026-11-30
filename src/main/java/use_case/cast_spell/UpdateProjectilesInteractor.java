package use_case.cast_spell;

import entity.Enemy;
import entity.Hitbox;
import entity.Projectile;
import entity.ProjectileSpawn;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Advances projectiles and reports the earliest enemy contact before world exit.
 *
 * <p>A projectile that reaches an enemy damages it by the projectile's damage and then
 * disappears; an enemy whose health reaches 0 is defeated. Only the first enemy along its path
 * is hit, and enemies already defeated are ignored, so they never absorb a second projectile.
 * A projectile with a blast (a positive blast size) also damages every other living enemy whose
 * hitbox overlaps the blast square centred on the point of impact. Each enemy takes the damage
 * at most once per impact.
 *
 * <p>Secondary projectiles (such as Crystal Burst shards) pass through the enemy their parent
 * hit, so one cast never strikes the same enemy with both the core and its shards.
 *
 * <p>Once the player has been defeated the game is over, so projectiles freeze: nothing moves,
 * hits, splits or expires, the tick count stops, and the frozen projectiles are presented as
 * they are.
 */
public final class UpdateProjectilesInteractor
        implements UpdateProjectilesInputBoundary {

    private final UpdateProjectilesDataAccessInterface dataAccess;
    private final UpdateProjectilesOutputBoundary presenter;
    private final double worldWidth;
    private final double worldHeight;
    private final Map<String, ProjectileImpactBehavior> impactBehaviors;
    private long tick;

    /**
     * Creates a simulation using the same storage as projectile launching.
     *
     * @param dataAccess shared projectiles and enemies
     * @param presenter receives the result of each tick
     * @param worldWidth positive, finite world width in pixels
     * @param worldHeight positive, finite world height in pixels
     * @param impactBehaviors strategies indexed by domain projectile type
     * @throws NullPointerException if a collaborator is null
     * @throws IllegalArgumentException if either world dimension is not positive and finite
     */
    public UpdateProjectilesInteractor(
            UpdateProjectilesDataAccessInterface dataAccess,
            UpdateProjectilesOutputBoundary presenter,
            double worldWidth,
            double worldHeight,
            Map<String, ProjectileImpactBehavior> impactBehaviors) {
        this.dataAccess = Objects.requireNonNull(dataAccess);
        this.presenter = Objects.requireNonNull(presenter);
        this.impactBehaviors = Map.copyOf(impactBehaviors);

        if (!Double.isFinite(worldWidth) || worldWidth <= 0
                || !Double.isFinite(worldHeight) || worldHeight <= 0) {
            throw new IllegalArgumentException(
                    "World dimensions must be positive and finite");
        }

        this.worldWidth = worldWidth;
        this.worldHeight = worldHeight;
    }

    /** {@inheritDoc} */
    @Override
    public void execute() {
        if (dataAccess.isPlayerDefeated()) {
            presentFrozen();
            return;
        }
        List<ProjectileOutputData> survivors = new ArrayList<>();
        List<ProjectileImpactOutputData> impacts = new ArrayList<>();
        List<Enemy> enemies = dataAccess.getEnemies();
        List<Projectile> originals = dataAccess.getProjectiles();
        List<Projectile> pending = new ArrayList<>();
        for (Projectile projectile : originals) {
            if (!impactBehaviors.containsKey(projectile.getProjectileTypeId())) {
                throw new IllegalStateException("No impact behavior for "
                        + projectile.getProjectileTypeId());
            }
        }

        for (Projectile projectile : originals) {
            Hitbox start = projectile.getHitbox();

            if (!start.isInsideWorld(worldWidth, worldHeight)) {
                dataAccess.removeProjectile(projectile);
                continue;
            }

            projectile.move();

            Hitbox end = projectile.getHitbox();
            double deltaX = end.getX() - start.getX();
            double deltaY = end.getY() - start.getY();

            double exitTime = Math.min(
                    axisExit(start.getX(), deltaX,
                            0, worldWidth - start.getWidth()),
                    axisExit(start.getY(), deltaY,
                            0, worldHeight - start.getHeight()));

            double contactTime = Double.POSITIVE_INFINITY;
            Enemy hitEnemy = null;

            for (Enemy enemy : enemies) {
                // An enemy defeated earlier this tick is no longer a target, and a shard flies
                // through the enemy its parent already hit.
                if (enemy.isDefeated() || projectile.ignores(enemy)) {
                    continue;
                }
                double enemyContactTime =
                        firstContact(start, deltaX, deltaY, enemy.getHitbox());
                if (enemyContactTime < contactTime) {
                    contactTime = enemyContactTime;
                    hitEnemy = enemy;
                }
            }

            if (hitEnemy != null && contactTime <= 1 && contactTime <= exitTime) {
                double centerX = start.getCenterX() + deltaX * contactTime;
                double centerY = start.getCenterY() + deltaY * contactTime;
                ProjectileImpactContext context = new ProjectileImpactContext(centerX, centerY,
                        projectile.getVelocityX(), projectile.getVelocityY());
                List<Projectile> children = resolveChildren(projectile, context);
                for (Projectile child : children) {
                    child.ignoreEnemy(hitEnemy);
                }
                dataAccess.removeProjectile(projectile);
                damageEnemies(projectile, hitEnemy, centerX, centerY, enemies);
                pending.addAll(children);
                impacts.add(new ProjectileImpactOutputData(projectile.getSpell().getId(),
                        projectile.getProjectileTypeId(), centerX, centerY));
                continue;
            }

            if (!end.isInsideWorld(worldWidth, worldHeight)) {
                dataAccess.removeProjectile(projectile);
                continue;
            }

            survivors.add(snapshot(projectile));
        }

        // Born at the end of this update: visible now, first movement next tick.
        for (Projectile child : pending) {
            dataAccess.addProjectile(child);
            survivors.add(snapshot(child));
        }

        tick++;
        presenter.present(new UpdateProjectilesOutputData(
                tick, survivors, impacts));
    }

    /** Presents every projectile where it is, without moving it or advancing the tick. */
    private void presentFrozen() {
        List<ProjectileOutputData> frozen = new ArrayList<>();
        for (Projectile projectile : dataAccess.getProjectiles()) {
            frozen.add(snapshot(projectile));
        }
        presenter.present(new UpdateProjectilesOutputData(tick, frozen, List.of()));
    }

    /**
     * Applies one impact's damage: to the enemy hit, and, for a blast, to every other living
     * enemy that overlaps the blast square centred on the impact.
     */
    private static void damageEnemies(Projectile projectile, Enemy hitEnemy,
                                      double centerX, double centerY, List<Enemy> enemies) {
        List<Enemy> targets = new ArrayList<>();
        targets.add(hitEnemy);
        double blastSize = projectile.getBlastSize();
        if (blastSize > 0) {
            Hitbox blast = new Hitbox(centerX - blastSize / 2, centerY - blastSize / 2,
                    blastSize, blastSize);
            for (Enemy enemy : enemies) {
                if (enemy != hitEnemy && !enemy.isDefeated() && !projectile.ignores(enemy)
                        && enemy.getHitbox().overlaps(blast)) {
                    targets.add(enemy);
                }
            }
        }
        // Damage only after choosing every target, so the blast's reach does not depend on
        // which enemies the same hit has already defeated.
        for (Enemy target : targets) {
            target.takeDamage(projectile.getDamage());
        }
    }

    /** Validates every requested child before applying this contact's mutations. */
    private List<Projectile> resolveChildren(Projectile parent, ProjectileImpactContext context) {
        List<ProjectileSpawn> spawns = List.copyOf(impactBehaviors.get(
                parent.getProjectileTypeId()).resolve(context));
        List<Projectile> children = new ArrayList<>();
        for (ProjectileSpawn spawn : spawns) {
            Projectile child = spawn.createProjectile();
            if (!impactBehaviors.containsKey(child.getProjectileTypeId())) {
                throw new IllegalStateException("No impact behavior for "
                        + child.getProjectileTypeId());
            }
            if (child.getHitbox().isInsideWorld(worldWidth, worldHeight)) {
                children.add(child);
            }
        }
        return children;
    }

    /** Copies actual velocity, including for a newborn projectile that has not moved. */
    private static ProjectileOutputData snapshot(Projectile projectile) {
        Hitbox box = projectile.getHitbox();
        return new ProjectileOutputData(projectile.getSpell().getId(),
                projectile.getProjectileTypeId(), box.getX(), box.getY(),
                box.getWidth(), box.getHeight(),
                projectile.getVelocityX(), projectile.getVelocityY());
    }

    /**
     * Returns first contact in the interval [0, 1], or infinity when the path misses.
     */
    private static double firstContact(
            Hitbox start, double deltaX, double deltaY, Hitbox enemy) {
        double tolerance = Hitbox.CONTACT_TOLERANCE;

        // Expand the enemy by the projectile's size, then follow the projectile's
        // top-left corner as a point along this tick's segment.
        double left = enemy.getX() - start.getWidth() - tolerance;
        double right = enemy.getRight() + tolerance;
        double top = enemy.getY() - start.getHeight() - tolerance;
        double bottom = enemy.getBottom() + tolerance;

        double entry = Math.max(0, Math.max(
                axisEntry(start.getX(), deltaX, left, right),
                axisEntry(start.getY(), deltaY, top, bottom)));

        double exit = Math.min(1, Math.min(
                axisExit(start.getX(), deltaX, left, right),
                axisExit(start.getY(), deltaY, top, bottom)));

        if (entry <= exit) {
            return entry;
        }

        return Double.POSITIVE_INFINITY;
    }

    /**
     * Returns the first time a moving point enters an axis interval.
     */
    private static double axisEntry(
            double position, double movement, double lower, double upper) {
        if (movement == 0) {
            if (position < lower || position > upper) {
                return Double.POSITIVE_INFINITY;
            }
            return Double.NEGATIVE_INFINITY;
        }

        return Math.min(
                (lower - position) / movement,
                (upper - position) / movement);
    }

    /**
     * Returns the last time a moving point remains in an axis interval.
     */
    private static double axisExit(
            double position, double movement, double lower, double upper) {
        if (movement == 0) {
            return Double.POSITIVE_INFINITY;
        }

        return Math.max(
                (lower - position) / movement,
                (upper - position) / movement);
    }
}