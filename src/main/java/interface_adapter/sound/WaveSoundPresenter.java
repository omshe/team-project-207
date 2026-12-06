package interface_adapter.sound;

import java.util.HashMap;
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
 * draws the wave, then announces what that tick brought: a new wave (or, when the new wave
 * brings a boss, the boss warning in its place), the player's wave-clear heal, and each kind of
 * mob that was hurt, defeated or reached a timed moment of one of its attacks (an axe landing,
 * an arrow flying, the werebear's slam or roar). An attack is announced with its name as the
 * cue's detail, such as {@code ENEMY_ATTACK(werebear/slam)}.
 *
 * <p>Each sound plays once per kind of mob (and attack) per tick, so a fireball that defeats
 * four slimes at once plays one slime defeat. A tick that shows the mobs exactly as the last one
 * did (the wave stands frozen once the player is defeated) announces no mob sounds, so nothing
 * repeats.
 */
public final class WaveSoundPresenter implements GenerateMobWavesOutputBoundary {
    /**
     * The wave counts one tick on every hurt or defeated mob before it presents, so each hurt
     * and each defeat is presented exactly once with this many ticks on its timer.
     */
    private static final int FIRST_PRESENTED_TICK = 1;

    private final GenerateMobWavesOutputBoundary display;
    private final SoundViewModel sounds;
    private final Map<SoundCue, Set<Integer>> attackSoundTicks;
    private int waveNumber;
    private List<EnemyOutputData> previousEnemies = List.of();

    /**
     * Creates the presenter.
     *
     * @param display          the presenter that draws the wave; must not be null
     * @param sounds           where wave sounds are announced; must not be null
     * @param attackSoundTicks the ticks into an attack on which its sound plays, such as the
     *                         tick an orc's axe lands or an archer's arrow flies, keyed by the
     *                         attack's cue: {@code ENEMY_ATTACK} with the mob's type ID and the
     *                         attack's name, as in {@code ENEMY_ATTACK(werebear/combo)}, or with
     *                         the type ID alone to time all of that mob's attacks. Tick 0 is the
     *                         attack's first tick. Attacks not listed make no sound. The map and
     *                         its sets are copied
     */
    public WaveSoundPresenter(GenerateMobWavesOutputBoundary display, SoundViewModel sounds,
                              Map<SoundCue, Set<Integer>> attackSoundTicks) {
        this.display = Objects.requireNonNull(display);
        this.sounds = Objects.requireNonNull(sounds);
        Map<SoundCue, Set<Integer>> copy = new HashMap<>();
        for (Map.Entry<SoundCue, Set<Integer>> attack : attackSoundTicks.entrySet()) {
            copy.put(attack.getKey(), Set.copyOf(attack.getValue()));
        }
        this.attackSoundTicks = Map.copyOf(copy);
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
            cues.add(waveStartCue(outputData.getEnemies()));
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

    /** The boss warning for the first living boss of a new wave, or the plain wave start. */
    private static SoundCue waveStartCue(List<EnemyOutputData> enemies) {
        for (EnemyOutputData enemy : enemies) {
            if (enemy.isBoss() && !enemy.isDefeated()) {
                return SoundCue.of(SoundEvent.BOSS_APPROACHING, enemy.getTypeId());
            }
        }
        return SoundCue.of(SoundEvent.WAVE_STARTED);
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
        if (enemy.isAttacking()) {
            SoundCue attack = attackCue(enemy);
            Set<Integer> soundTicks = attackSoundTicks.get(attack);
            if (soundTicks == null) {
                soundTicks = attackSoundTicks.get(attack.withoutDetail());
            }
            if (soundTicks != null && soundTicks.contains(enemy.getTicksIntoAttack())) {
                cues.add(attack);
            }
        }
    }

    /** Returns the cue for the attack an enemy is playing, named when the attack has a name. */
    private static SoundCue attackCue(EnemyOutputData enemy) {
        if (enemy.getAttackId().isEmpty()) {
            return SoundCue.of(SoundEvent.ENEMY_ATTACK, enemy.getTypeId());
        }
        return SoundCue.of(SoundEvent.ENEMY_ATTACK, enemy.getTypeId(), enemy.getAttackId());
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
                    && was.getAttackId().equals(is.getAttackId())
                    && was.getTicksIntoAttack() == is.getTicksIntoAttack();
            if (!same) {
                return false;
            }
        }
        return true;
    }
}
