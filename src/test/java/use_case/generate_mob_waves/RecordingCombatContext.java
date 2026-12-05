package use_case.generate_mob_waves;

import entity.Enemy;
import entity.EnemyProjectile;
import entity.Hitbox;
import entity.MovementSpace;
import java.util.ArrayList;
import java.util.List;

/**
 * A combat context for behaviour tests: open ground everywhere (unless a test closes it),
 * chasing heads straight for the player, and every hit, shove, missile and chase step is
 * recorded.
 */
final class RecordingCombatContext implements BossCombatContext {
    final List<Integer> hits = new ArrayList<>();
    final List<EnemyProjectile> missiles = new ArrayList<>();
    int chaseSteps;
    int shoves;
    Hitbox player;
    /** Whether straight paths along the ground are clear; tests may close them. */
    boolean groundClear = true;
    /** Where mobs may stand; tests may narrow it. */
    MovementSpace space = (current, next) -> true;
    /** Where mobs may stand ignoring other mobs; tests may narrow it. */
    MovementSpace groundSpace = (current, next) -> true;

    RecordingCombatContext(Hitbox player) {
        this.player = player;
    }

    @Override
    public Hitbox getPlayerHitbox() {
        return player;
    }

    @Override
    public MovementSpace getMovementSpace() {
        return space;
    }

    @Override
    public MovementSpace getGroundSpace() {
        return groundSpace;
    }

    @Override
    public void chasePlayer(Enemy chaser) {
        chaseSteps = chaseSteps + 1;
        chaser.pursue(player, getMovementSpace());
    }

    @Override
    public void hitPlayer(int damage, Hitbox source) {
        hits.add(damage);
    }

    @Override
    public void shovePlayer(Hitbox source) {
        shoves = shoves + 1;
    }

    @Override
    public boolean hasGroundPath(Hitbox from, Hitbox to) {
        return groundClear;
    }

    @Override
    public void fireProjectile(EnemyProjectile projectile) {
        missiles.add(projectile);
    }
}
