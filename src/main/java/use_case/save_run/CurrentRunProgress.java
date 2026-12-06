package use_case.save_run;

import entity.EnemyWave;
import entity.Player;
import entity.RunProgress;
import entity.RunTimer;
import java.util.Objects;
import java.util.Optional;

/** Captures authoritative run values at a completed simulation boundary. */
public final class CurrentRunProgress implements SaveRunProgressAccessInterface {
    private final String runId;
    private final Player player;
    private final EnemyWave wave;
    private final RunTimer timer;

    /**
     * Connects a stable identity to the live entities for one run.
     *
     * @param runId non-blank identity shared across saves and continuations
     * @param player non-null authoritative player
     * @param wave non-null authoritative wave
     * @param timer non-null active-time accumulator
     * @throws IllegalArgumentException if runId is null or blank
     * @throws NullPointerException if an entity is null
     */
    public CurrentRunProgress(String runId, Player player, EnemyWave wave, RunTimer timer) {
        if (runId == null || runId.isBlank()) {
            throw new IllegalArgumentException("Run identity must not be blank.");
        }
        this.runId = runId;
        this.player = Objects.requireNonNull(player);
        this.wave = Objects.requireNonNull(wave);
        this.timer = Objects.requireNonNull(timer);
    }

    @Override
    public Optional<RunProgress> getCurrentProgress() {
        if (!timer.hasStarted()) {
            return Optional.empty();
        }
        return Optional.of(new RunProgress(runId, Math.max(1, wave.getWaveNumber()),
                player.getHealth(), timer.getElapsedMillis(), wave.getEnemiesDefeated()));
    }
}
