package use_case.cast_spell;

import entity.ChainLightningSettings;
import entity.Enemy;
import entity.Hitbox;
import entity.Player;
import entity.Spell;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Selects one complete lightning chain and applies its numeric hits before presentation.
 *
 * <p>Lightning cannot pass walls or water: the bolt reaches its first enemy, and jumps on to
 * each next one, only along a straight line that terrain leaves clear. Unlike Fireball, which
 * flies over them, it has to be cast where the player can see the mobs.
 */
public final class ChainLightningCastInteractor implements CastSpellInputBoundary {
    private final EnemyTargetingDataAccessInterface dataAccess;
    private final LineOfSightDataAccessInterface lineOfSight;
    private final CastSpellOutputBoundary presenter;
    private final Spell spell;
    private final ChainLightningSettings settings;

    /**
     * Creates an immediate spell handler without projectile storage or graphics dependencies.
     *
     * @param dataAccess the shared player and living-enemy access
     * @param lineOfSight which straight lines the arena's walls and water leave clear
     * @param presenter receives exactly one result per non-null request
     * @param spell the registered identity handled by this instance
     * @param settings validated targeting limits and damage
     * @throws NullPointerException if a collaborator is null
     */
    public ChainLightningCastInteractor(EnemyTargetingDataAccessInterface dataAccess,
                                       LineOfSightDataAccessInterface lineOfSight,
                                       CastSpellOutputBoundary presenter, Spell spell,
                                       ChainLightningSettings settings) {
        this.dataAccess = Objects.requireNonNull(dataAccess);
        this.lineOfSight = Objects.requireNonNull(lineOfSight);
        this.presenter = Objects.requireNonNull(presenter);
        this.spell = Objects.requireNonNull(spell);
        this.settings = Objects.requireNonNull(settings);
    }

    /** {@inheritDoc} */
    @Override
    public void execute(CastSpellInputData inputData) {
        Objects.requireNonNull(inputData);
        if (!spell.getId().equals(inputData.getSpellId())) {
            presenter.prepareFailView("That spell is unavailable.");
            return;
        }
        double aimX = inputData.getTargetWorldX();
        double aimY = inputData.getTargetWorldY();
        if (!Double.isFinite(aimX) || !Double.isFinite(aimY)) {
            presenter.prepareFailView("Choose a finite aim point.");
            return;
        }
        Player player = dataAccess.getPlayer();
        if (!player.isAlive()) {
            presenter.prepareFailView("You cannot cast while defeated.");
            return;
        }
        double originX = player.getX() + player.getSize() / 2.0;
        double originY = player.getY() + player.getSize() / 2.0;
        List<Enemy> enemies = dataAccess.getEnemies();
        List<Enemy> nearAim = enemiesNearAim(enemies, originX, originY, aimX, aimY);
        if (nearAim.isEmpty()) {
            presenter.prepareFailView("No enemy is close enough to that aim point.");
            return;
        }
        Enemy first = firstInSight(nearAim, originX, originY);
        if (first == null) {
            // Enemies are near the aim, but terrain hides them all: lightning needs a clear line.
            presenter.prepareFailView("Walls or water block the lightning.");
            return;
        }
        List<Enemy> chain = new ArrayList<>();
        Set<Enemy> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        Enemy current = first;
        while (current != null && chain.size() < settings.getMaxTargets()) {
            chain.add(current);
            visited.add(current);
            current = nearest(enemies, visited, current.getHitbox());
        }
        List<SpellPathOutputData.Point> points = new ArrayList<>();
        points.add(new SpellPathOutputData.Point(originX, originY));
        for (Enemy enemy : chain) {
            Hitbox box = enemy.getHitbox();
            points.add(new SpellPathOutputData.Point(box.getCenterX(), box.getCenterY()));
        }
        SpellPathOutputData path = new SpellPathOutputData(spell.getId(), points);
        for (Enemy enemy : chain) {
            enemy.takeDamage(settings.getDamage());
        }
        presenter.prepareSuccessView(new CastSpellOutputData(
                spell.getId(), spell.getName(), List.of(path)));
    }

    /**
     * Returns the living enemies within the aim tolerance and the initial reach, nearest the
     * aim first; enemies equally near keep their roster order.
     */
    private List<Enemy> enemiesNearAim(List<Enemy> enemies, double originX, double originY,
                                       double aimX, double aimY) {
        List<Enemy> nearAim = new ArrayList<>();
        for (Enemy enemy : enemies) {
            if (enemy.isDefeated()) {
                continue;
            }
            Hitbox box = enemy.getHitbox();
            if (distance(box, aimX, aimY) <= settings.getAimTolerance()
                    && distance(box, originX, originY) <= settings.getInitialReach()) {
                nearAim.add(enemy);
            }
        }
        // List.sort is stable, so ties stay in roster order.
        nearAim.sort(Comparator.comparingDouble(
                (Enemy enemy) -> distance(enemy.getHitbox(), aimX, aimY)));
        return nearAim;
    }

    /** Returns the first enemy in the list that the player can see, or null if none. */
    private Enemy firstInSight(List<Enemy> candidates, double originX, double originY) {
        for (Enemy enemy : candidates) {
            if (isInSight(originX, originY, enemy.getHitbox())) {
                return enemy;
            }
        }
        return null;
    }

    /** Returns the nearest unvisited living enemy that the bolt can jump to from the last one. */
    private Enemy nearest(List<Enemy> enemies, Set<Enemy> visited, Hitbox previous) {
        Enemy nearest = null;
        double best = Double.POSITIVE_INFINITY;
        for (Enemy enemy : enemies) {
            if (enemy.isDefeated() || visited.contains(enemy)) {
                continue;
            }
            double distance = distance(enemy.getHitbox(),
                    previous.getCenterX(), previous.getCenterY());
            boolean inRange = distance <= settings.getJumpRange() && distance < best;
            if (inRange && isInSight(previous.getCenterX(), previous.getCenterY(),
                    enemy.getHitbox())) {
                best = distance;
                nearest = enemy;
            }
        }
        return nearest;
    }

    /** Returns whether a straight line from a point to an enemy's centre is clear. */
    private boolean isInSight(double fromX, double fromY, Hitbox target) {
        return lineOfSight.hasLineOfSight(fromX, fromY, target.getCenterX(), target.getCenterY());
    }

    private static double distance(Hitbox box, double x, double y) {
        return Math.hypot(box.getCenterX() - x, box.getCenterY() - y);
    }
}
