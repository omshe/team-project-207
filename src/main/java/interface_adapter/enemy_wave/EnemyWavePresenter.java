package interface_adapter.enemy_wave;

import java.util.ArrayList;
import java.util.List;
import use_case.generate_mob_waves.EnemyOutputData;
import use_case.generate_mob_waves.EnemyProjectileOutputData;
import use_case.generate_mob_waves.GenerateMobWavesOutputBoundary;
import use_case.generate_mob_waves.GenerateMobWavesOutputData;

/**
 * Turns each Generate Mob Waves result into a new {@link EnemyWaveState}: rounds positions to
 * whole pixels, writes the wave heading, message and wave-clear reward text (such as "+1 HP"),
 * builds the boss bar for the first living boss (its name is its type ID with a capital first
 * letter, such as "Werebear"), and counts presented ticks for animation timing. It holds no game
 * rules.
 *
 * <p>It also notes when each wave starts (the first result with a higher wave number), so the
 * view can announce it once. A wave that starts with a boss in it is announced with a warning
 * line naming the boss, such as "The Werebear approaches".
 */
public class EnemyWavePresenter implements GenerateMobWavesOutputBoundary {
    private final EnemyWaveViewModel viewModel;
    private long presentedTicks;
    /** The latest wave-clear reward, shown briefly by the view, and when it happened. */
    private String healText = "";
    private long healedOnTick;
    /** The latest wave seen, when it started and the warning line for its boss, if any. */
    private int waveNumber;
    private long waveStartedOnTick;
    private String bossWarning = "";

    /**
     * Creates the presenter.
     *
     * @param viewModel where new snapshots are published
     */
    public EnemyWavePresenter(EnemyWaveViewModel viewModel) {
        this.viewModel = viewModel;
    }

    @Override
    public void prepareSuccessView(GenerateMobWavesOutputData outputData) {
        publish(outputData, "");
    }

    @Override
    public void prepareFailView(GenerateMobWavesOutputData outputData, String errorMessage) {
        publish(outputData, errorMessage);
    }

    /** Builds and publishes one snapshot. Called exactly once per simulation tick. */
    private void publish(GenerateMobWavesOutputData outputData, String statusMessage) {
        presentedTicks = presentedTicks + 1;

        List<EnemyDisplayData> enemies = new ArrayList<>();
        for (EnemyOutputData enemy : outputData.getEnemies()) {
            enemies.add(new EnemyDisplayData(
                    (int) Math.round(enemy.getX()),
                    (int) Math.round(enemy.getY()),
                    (int) Math.round(enemy.getWidth()),
                    (int) Math.round(enemy.getHeight()),
                    enemy.isMoving(),
                    enemy.isFacingLeft(),
                    enemy.isDefeated(),
                    enemy.getTicksSinceDefeat(),
                    enemy.getHealth(),
                    enemy.getMaxHealth(),
                    enemy.getTypeId(),
                    enemy.isAttacking(),
                    enemy.getTicksIntoAttack(),
                    new EnemyDisplayData.Status(enemy.getAttackId(), enemy.hasBeenHurt(),
                            enemy.getTicksSinceHurt(), enemy.isEnraged(),
                            (int) Math.round(enemy.getLift()), toScreen(enemy),
                            enemy.isBoss())));
        }

        List<EnemyProjectileDisplayData> projectiles = new ArrayList<>();
        for (EnemyProjectileOutputData projectile : outputData.getProjectiles()) {
            projectiles.add(new EnemyProjectileDisplayData(projectile.getTypeId(),
                    (int) Math.round(projectile.getCenterX()),
                    (int) Math.round(projectile.getCenterY()),
                    Math.atan2(projectile.getVelocityY(), projectile.getVelocityX()),
                    projectile.getTicksInFlight()));
        }

        if (outputData.getPlayerHealed() > 0) {
            healText = "+" + outputData.getPlayerHealed() + " HP";
            healedOnTick = presentedTicks;
        }

        if (outputData.getWaveNumber() > waveNumber) {
            waveStartedOnTick = presentedTicks;
            bossWarning = bossWarningFor(outputData.getEnemies());
        }
        waveNumber = outputData.getWaveNumber();
        String waveLabel = formatWaveLabel(waveNumber);
        WaveBannerDisplayData banner = new WaveBannerDisplayData(waveLabel, bossWarning,
                presentedTicks - waveStartedOnTick);

        viewModel.setState(new EnemyWaveState(waveLabel, statusMessage, enemies, presentedTicks,
                projectiles, healText, presentedTicks - healedOnTick,
                bossBarFor(outputData.getEnemies()), banner));
    }

    /**
     * The line announcing the first living boss of a wave that has just started, or an empty
     * string if it has none.
     */
    private static String bossWarningFor(List<EnemyOutputData> enemies) {
        for (EnemyOutputData enemy : enemies) {
            if (enemy.isBoss() && !enemy.isDefeated()) {
                return "The " + formatBossName(enemy.getTypeId()) + " approaches";
            }
        }
        return "";
    }

    /** The bar for the first living boss, or {@code null} if no boss is alive. */
    private static BossBarDisplayData bossBarFor(List<EnemyOutputData> enemies) {
        for (EnemyOutputData enemy : enemies) {
            if (enemy.isBoss() && !enemy.isDefeated()) {
                String typeId = enemy.getTypeId();
                return new BossBarDisplayData(typeId, formatBossName(typeId),
                        enemy.getHealth(), enemy.getMaxHealth(), enemy.isEnraged());
            }
        }
        return null;
    }

    /** "werebear" becomes "Werebear"; an underscore becomes a space ("big_orc" -> "Big orc"). */
    private static String formatBossName(String typeId) {
        String words = typeId.replace('_', ' ');
        if (words.isEmpty()) {
            return words;
        }
        return Character.toUpperCase(words.charAt(0)) + words.substring(1);
    }

    /** Wave 0 means no wave has started, so there is no heading to show. */
    private static String formatWaveLabel(int waveNumber) {
        if (waveNumber == 0) {
            return "";
        }
        return "Wave " + waveNumber;
    }

    /** Rounds an enemy's danger zone to screen pixels, or gives {@code null} if it has none. */
    private static EnemyDisplayData.Area toScreen(EnemyOutputData enemy) {
        if (!enemy.hasDangerZone()) {
            return null;
        }
        EnemyOutputData.Area zone = enemy.getDangerZone();
        return new EnemyDisplayData.Area((int) Math.round(zone.getLeft()),
                (int) Math.round(zone.getTop()), (int) Math.round(zone.getWidth()),
                (int) Math.round(zone.getHeight()));
    }
}
