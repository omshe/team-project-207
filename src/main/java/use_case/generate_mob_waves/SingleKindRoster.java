package use_case.generate_mob_waves;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** A roster whose waves are made of one kind of mob only, such as all slimes. */
public final class SingleKindRoster implements WaveRoster {
    private final EnemyKind kind;

    /**
     * Creates the roster.
     *
     * @param kind the only kind of mob
     * @throws NullPointerException if the kind is null
     */
    public SingleKindRoster(EnemyKind kind) {
        this.kind = Objects.requireNonNull(kind);
    }

    @Override
    public List<EnemyKind> chooseKinds(int waveNumber, int enemyCount) {
        List<EnemyKind> kinds = new ArrayList<>();
        for (int index = 0; index < enemyCount; index++) {
            kinds.add(kind);
        }
        return kinds;
    }

    @Override
    public List<EnemyKind> getKinds() {
        return List.of(kind);
    }
}
