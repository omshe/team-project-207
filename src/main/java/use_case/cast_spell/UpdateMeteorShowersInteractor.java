package use_case.cast_spell;

import entity.Enemy;
import entity.Hitbox;
import entity.MeteorShower;
import entity.MeteorShowerSettings;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Resolves scheduled ground impacts on the game-loop thread, never during rendering. */
public final class UpdateMeteorShowersInteractor implements UpdateMeteorShowersInputBoundary {
    private final UpdateMeteorShowersDataAccessInterface storage;
    private final EnemyTargetingDataAccessInterface targets;
    private final UpdateMeteorShowersOutputBoundary presenter;
    private final double worldWidth;
    private final double worldHeight;
    private long tick;

    /**
     * Receives narrow storage and the existing shared player/enemy targeting port.
     *
     * @param storage active shower collection
     * @param targets current player and living-enemy access
     * @param presenter immutable meteor output destination
     * @param worldWidth positive finite world width
     * @param worldHeight positive finite world height
     * @throws NullPointerException if a collaborator is null
     * @throws IllegalArgumentException if either world dimension is invalid
     */
    public UpdateMeteorShowersInteractor(UpdateMeteorShowersDataAccessInterface storage,
                                        EnemyTargetingDataAccessInterface targets,
                                        UpdateMeteorShowersOutputBoundary presenter,
                                        double worldWidth, double worldHeight) {
        this.storage = Objects.requireNonNull(storage);
        this.targets = Objects.requireNonNull(targets);
        this.presenter = Objects.requireNonNull(presenter);
        if (!Double.isFinite(worldWidth) || !Double.isFinite(worldHeight)
                || worldWidth <= 0 || worldHeight <= 0) {
            throw new IllegalArgumentException("World dimensions must be positive and finite");
        }
        this.worldWidth = worldWidth;
        this.worldHeight = worldHeight;
    }

    /** {@inheritDoc} */
    @Override
    public void execute() {
        List<MeteorShowerOutputData> showers = new ArrayList<>();
        List<MeteorImpactOutputData> impacts = new ArrayList<>();
        boolean frozen = !targets.getPlayer().isAlive();
        for (MeteorShower shower : storage.getMeteorShowers()) {
            if (!frozen) {
                shower.beginTick();
                if (shower.isExpired()) {
                    storage.removeMeteorShower(shower);
                    continue;
                }
                for (MeteorShowerSettings.Landing landing : shower.takeDueLandings()) {
                    double x = shower.getCenterX() + landing.getOffsetX();
                    double y = shower.getCenterY() + landing.getOffsetY();
                    resolve(shower, x, y);
                    impacts.add(new MeteorImpactOutputData(shower.getId(), x, y));
                }
            }
            showers.add(snapshot(shower));
        }
        if (!frozen) {
            // Continue while empty so the view can finish retained impact playback.
            tick++;
        }
        presenter.present(new UpdateMeteorShowersOutputData(tick, showers, impacts));
    }

    private void resolve(MeteorShower shower, double x, double y) {
        if (x < 0 || y < 0 || x >= worldWidth || y >= worldHeight) {
            return;
        }
        double side = shower.getSettings().getSplashSize();
        Hitbox splash = new Hitbox(x - side / 2, y - side / 2, side, side);
        List<Enemy> selected = new ArrayList<>();
        for (Enemy enemy : SplashTargetSelector.select(targets.getEnemies(), splash)) {
            if (shower.overlapsArea(enemy.getHitbox())) {
                selected.add(enemy);
            }
        }
        for (Enemy enemy : selected) {
            enemy.takeDamage(shower.getSettings().getDamage());
        }
    }

    private static MeteorShowerOutputData snapshot(MeteorShower shower) {
        List<MeteorShowerOutputData.Landing> landings = new ArrayList<>();
        for (MeteorShowerSettings.Landing landing : shower.getSettings().getLandings()) {
            landings.add(new MeteorShowerOutputData.Landing(
                    shower.getCenterX() + landing.getOffsetX(),
                    shower.getCenterY() + landing.getOffsetY(), landing.getDueTick()));
        }
        return new MeteorShowerOutputData(shower.getId(), shower.getCenterX(),
                shower.getCenterY(), shower.getSettings().getRadius(), shower.getAgeTicks(),
                landings);
    }
}
