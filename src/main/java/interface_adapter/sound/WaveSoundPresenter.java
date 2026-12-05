package interface_adapter.sound;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import use_case.generate_mob_waves.EnemyOutputData;
import use_case.generate_mob_waves.GenerateMobWavesOutputBoundary;
import use_case.generate_mob_waves.GenerateMobWavesOutputData;

/**
 * Gives the mob waves their sounds. It passes every tick on unchanged to the presenter that
 * draws the wave, then announces what that tick brought: a new wave, the player's wave-clear
 * heal, and each kind of mob that was hurt, defeated or landed an attack.
 *
 * <p>Each sound plays once per kind of mob per tick, so a fireball that defeats four slimes
 * at once plays one slime defeat. A tick that shows the mobs exactly as the last one did (the
 * wave stands frozen once the player is defeated) announces no mob sounds, so nothing repeats.
 */
public final class WaveSoundPresenter implements GenerateMobWavesOutputBoundary {
    /**
     * The wave counts one tick on every hurt or defeated mob before it presents, so each hurt
     * and each defeat is presented exactly once with this many ticks on its timer.
     */
    private static final int FIRST_PRESENTED_TICK = 1;

    private final GenerateMobWavesOutputBoundary display;
    private final SoundViewModel sounds;
    private final Map<String, Integer> attackSoundTicks;
    private int waveNumber;
    private List<EnemyOutputData> previousEnemies = List.of();

    /**
     * Creates the presenter.
     *
     * @param display          the presenter that draws the wave; must not be null
     * @param sounds           where wave sounds are announced; must not be null
     * @param attackSoundTicks for each kind of mob (by type ID), the tick of its attack on
     *                         which the attack sound plays, such as the tick an orc's axe lands
     *                         or an archer's arrow flies; kinds not listed make no attack sound.
     *                         The map is copied
     */
    public WaveSoundPresenter(GenerateMobWavesOutputBoundary display, SoundViewModel sounds,
                              Map<String, Integer> attackSoundTicks) {
        this.display = Objects.requireNonNull(display);
        this.sounds = Objects.requireNonNull(sounds);
        this.attackSoundTicks = Map.copyOf(attackSoundTicks);
    }

    @Override
    public void prepareSuccessView(GenerateMobWavesOutputData outputData) {
        display.prepareSuccessView(outputData);
        announce(outputData);
    }

    @Override
    public void prepareFailView(GenerateMobWavesOutputData outputData, String errorMessage) {
        display.prepareFailView(outputData, errorMessage);
        announce(outputData);
    }

    private void announce(GenerateMobWavesOutputData outputData) {
        Set<SoundCue> cues = new LinkedHashSet<>();
        if (outputData.getWaveNumber() > waveNumber) {
            cues.add(SoundCue.of(SoundEvent.WAVE_STARTED));
        }
        waveNumber = outputData.getWaveNumber();
        if (outputData.getPlayerHealed() > 0) {
            cues.add(SoundCue.of(SoundEvent.PLAYER_HEALED));
        }

        List<EnemyOutputData> enemies = outputData.getEnemies();
        if (!sameTimers(previousEnemies, enemies)) {
            for (EnemyOutputData enemy : enemies) {
                addEnemyCues(enemy, cues);
            }
        }
        previousEnemies = enemies;

        for (SoundCue cue : cues) {
            sounds.announce(cue);
        }
    }

    private void addEnemyCues(EnemyOutputData enemy, Set<SoundCue> cues) {
        String typeId = enemy.getTypeId();
        if (enemy.isDefeated()) {
            if (enemy.getTicksSinceDefeat() == FIRST_PRESENTED_TICK) {
                cues.add(SoundCue.of(SoundEvent.ENEMY_DEFEATED, typeId));
            }
            return;
        }
        if (enemy.hasBeenHurt() && enemy.getTicksSinceHurt() == FIRST_PRESENTED_TICK) {
            cues.add(SoundCue.of(SoundEvent.ENEMY_HURT, typeId));
        }
        Integer attackTick = attackSoundTicks.get(typeId);
        if (attackTick != null && enemy.isAttacking()
                && enemy.getTicksIntoAttack() == attackTick) {
            cues.add(SoundCue.of(SoundEvent.ENEMY_ATTACK, typeId));
        }
    }

    /**
     * Returns whether two ticks show the same mobs with the same timers, in which case the
     * later tick has nothing new to announce.
     */
    private static boolean sameTimers(List<EnemyOutputData> before, List<EnemyOutputData> now) {
        if (before.size() != now.size()) {
            return false;
        }
        for (int index = 0; index < now.size(); index++) {
            EnemyOutputData was = before.get(index);
            EnemyOutputData is = now.get(index);
            boolean same = was.getTypeId().equals(is.getTypeId())
                    && was.isDefeated() == is.isDefeated()
                    && was.getTicksSinceDefeat() == is.getTicksSinceDefeat()
                    && was.hasBeenHurt() == is.hasBeenHurt()
                    && was.getTicksSinceHurt() == is.getTicksSinceHurt()
                    && was.isAttacking() == is.isAttacking()
                    && was.getTicksIntoAttack() == is.getTicksIntoAttack();
            if (!same) {
                return false;
            }
        }
        return true;
    }
}
