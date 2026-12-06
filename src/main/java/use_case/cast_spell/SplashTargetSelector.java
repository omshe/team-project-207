package use_case.cast_spell;

import entity.Enemy;
import entity.Hitbox;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

/** Shared strict square-overlap selection; callers retain their spell-specific exclusions. */
final class SplashTargetSelector {
    private SplashTargetSelector() {
    }

    static List<Enemy> select(List<Enemy> enemies, Hitbox splash) {
        List<Enemy> result = new ArrayList<>();
        Set<Enemy> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        for (Enemy enemy : enemies) {
            if (!enemy.isDefeated() && seen.add(enemy) && enemy.getHitbox().overlaps(splash)) {
                result.add(enemy);
            }
        }
        return List.copyOf(result);
    }
}
