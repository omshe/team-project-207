package use_case.generate_mob_waves;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.Enemy;
import entity.EnemyProjectile;
import entity.Hitbox;
import entity.MovementSpace;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Checks the slime's behaviour: chase, then hit by touching, with a cooldown. */
class ContactBehaviorTest {
    private final Hitbox player = new Hitbox(200, 100, 48, 48);
    private final List<Integer> hits = new ArrayList<>();
    private final List<Hitbox> sources = new ArrayList<>();

    private final CombatContext context = new CombatContext() {
        @Override
        public Hitbox getPlayerHitbox() {
            return player;
        }

        @Override
        public MovementSpace getMovementSpace() {
            return (current, next) -> true;
        }

        @Override
        public MovementSpace getGroundSpace() {
            return (current, next) -> true;
        }

        @Override
        public void chasePlayer(Enemy chaser) {
            chaser.pursue(player, getMovementSpace());
        }

        @Override
        public void shovePlayer(Hitbox source) {
            throw new AssertionError("slimes never shove");
        }

        @Override
        public boolean hasGroundPath(Hitbox from, Hitbox to) {
            return true;
        }

        @Override
        public void hitPlayer(int damage, Hitbox source) {
            hits.add(damage);
            sources.add(source);
        }

        @Override
        public void fireProjectile(EnemyProjectile projectile) {
            throw new AssertionError("melee mobs never shoot");
        }
    };

    @Test
    void chasesThePlayerUntilTouchingThenHits() {
        Enemy slime = new Enemy(140, 107, 56, 34, 2);
        ContactBehavior behavior = new ContactBehavior(1, 60);

        behavior.act(slime, context);
        assertEquals(142, slime.getX(), 1e-9);
        assertTrue(hits.isEmpty());

        behavior.act(slime, context);
        assertEquals(List.of(1), hits);
        assertEquals(slime.getX(), sources.get(0).getX(), 1e-9);
    }

    @Test
    void waitsForItsCooldownBeforeHittingAgain() {
        Enemy slime = new Enemy(144, 107, 56, 34, 2);
        ContactBehavior behavior = new ContactBehavior(2, 3);

        for (int tick = 0; tick < 7; tick++) {
            behavior.act(slime, context);
        }

        // Hits on ticks 1, 4 and 7.
        assertEquals(List.of(2, 2, 2), hits);
    }

    @Test
    void zeroDamageNeverHits() {
        Enemy slime = new Enemy(144, 107, 56, 34, 2);

        new ContactBehavior(0, 0).act(slime, context);

        assertTrue(hits.isEmpty());
        assertSame(player, context.getPlayerHitbox());
    }

    @Test
    void rejectsNegativeValues() {
        assertThrows(IllegalArgumentException.class, () -> new ContactBehavior(-1, 0));
        assertThrows(IllegalArgumentException.class, () -> new ContactBehavior(1, -1));
    }
}
