package interface_adapter.sound;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import use_case.generate_mob_waves.EnemyOutputData;
import use_case.generate_mob_waves.GenerateMobWavesOutputBoundary;
import use_case.generate_mob_waves.GenerateMobWavesOutputData;

/**
 * Checks that wave ticks reach the display and sound once for each new wave, heal, hurt, defeat
 * and attack, and never again while the wave stands frozen.
 */
class WaveSoundPresenterTest {
    private static final String SLIME = "slime";
    private static final String ORC = "armored_orc";
    private static final int ORC_STRIKE_TICK = 24;
    private static final String WEREBEAR = "werebear";
    private static final String COMBO = "combo";
    private static final int FIRST_CLAW_TICK = 24;
    private static final int SECOND_CLAW_TICK = 54;
    private static final String ROAR = "roar";
    private static final int ROAR_START_TICK = 0;
    private static final int SIZE = 40;

    private final List<Object> displayed = new ArrayList<>();
    private final CueRecorder recorder = new CueRecorder();
    private final WaveSoundPresenter presenter = new WaveSoundPresenter(
            new GenerateMobWavesOutputBoundary() {
                @Override
                public void prepareSuccessView(GenerateMobWavesOutputData outputData) {
                    displayed.add(outputData);
                }

                @Override
                public void prepareFailView(GenerateMobWavesOutputData outputData,
                                            String errorMessage) {
                    displayed.add(errorMessage);
                }
            }, recorder.sounds(), Map.of(
                    SoundCue.of(SoundEvent.ENEMY_ATTACK, ORC), Set.of(ORC_STRIKE_TICK),
                    SoundCue.of(SoundEvent.ENEMY_ATTACK, WEREBEAR, COMBO),
                    Set.of(FIRST_CLAW_TICK, SECOND_CLAW_TICK),
                    SoundCue.of(SoundEvent.ENEMY_ATTACK, WEREBEAR, ROAR),
                    Set.of(ROAR_START_TICK)));

    private static GenerateMobWavesOutputData tick(int waveNumber, int healed,
                                                   EnemyOutputData... enemies) {
        return new GenerateMobWavesOutputData(waveNumber, Arrays.asList(enemies), List.of(),
                healed);
    }

    private static EnemyOutputData calm(String typeId) {
        return new EnemyOutputData(0, 0, SIZE, SIZE, true, false, false, 0, 1, 1, typeId, false,
                0);
    }

    private static EnemyOutputData defeated(String typeId, int ticksSinceDefeat) {
        return new EnemyOutputData(0, 0, SIZE, SIZE, false, false, true, ticksSinceDefeat, 0, 1,
                typeId, false, 0);
    }

    private static EnemyOutputData hurt(String typeId, int ticksSinceHurt) {
        return new EnemyOutputData(0, 0, SIZE, SIZE, false, false, false, 0, 2, 5, typeId, false,
                0, new EnemyOutputData.Status("", true, ticksSinceHurt, false, false));
    }

    private static EnemyOutputData attacking(String typeId, int ticksIntoAttack) {
        return new EnemyOutputData(0, 0, SIZE, SIZE, false, false, false, 0, 1, 1, typeId, true,
                ticksIntoAttack);
    }

    private static EnemyOutputData using(String typeId, String attackId, int ticksIntoAttack) {
        return new EnemyOutputData(0, 0, SIZE, SIZE, false, false, false, 0, 1, 1, typeId, true,
                ticksIntoAttack, new EnemyOutputData.Status(attackId, false, 0, false, false));
    }

    private static EnemyOutputData boss(String typeId) {
        return new EnemyOutputData(0, 0, SIZE, SIZE, true, false, false, 0, 20, 20, typeId,
                false, 0, new EnemyOutputData.Status("", false, 0, false, true));
    }

    private static SoundCue cue(SoundEvent event, String subjectId) {
        return SoundCue.of(event, subjectId);
    }

    @Test
    void ticksStillReachTheDisplay() {
        GenerateMobWavesOutputData output = tick(1, 0, calm(SLIME));

        presenter.prepareSuccessView(output);

        assertSame(output, displayed.get(0));
    }

    @Test
    void newWaveSoundsOnlyOnTheTickItStarts() {
        presenter.prepareSuccessView(tick(0, 0));
        presenter.prepareSuccessView(tick(1, 0, calm(SLIME)));
        presenter.prepareSuccessView(tick(1, 0, calm(SLIME)));

        assertEquals(List.of(SoundCue.of(SoundEvent.WAVE_STARTED)), recorder.take());
    }

    @Test
    void bossWaveSoundsTheBossWarningInsteadOfTheWaveStart() {
        presenter.prepareSuccessView(tick(4, 0));
        recorder.take();

        presenter.prepareSuccessView(tick(5, 0, calm(SLIME), boss(WEREBEAR)));
        presenter.prepareSuccessView(tick(5, 0, calm(SLIME), boss(WEREBEAR)));

        assertEquals(List.of(cue(SoundEvent.BOSS_APPROACHING, WEREBEAR)), recorder.take());
    }

    @Test
    void waveClearHealSoundsWithTheNextWave() {
        presenter.prepareSuccessView(tick(1, 0));
        recorder.take();

        presenter.prepareSuccessView(tick(2, 1, calm(SLIME)));

        assertEquals(List.of(SoundCue.of(SoundEvent.WAVE_STARTED),
                SoundCue.of(SoundEvent.PLAYER_HEALED)), recorder.take());
    }

    @Test
    void defeatSoundsOnceOnItsFirstPresentedTick() {
        presenter.prepareSuccessView(tick(1, 0, calm(SLIME)));
        recorder.take();

        presenter.prepareSuccessView(tick(1, 0, defeated(SLIME, 1)));
        presenter.prepareSuccessView(tick(1, 0, defeated(SLIME, 2)));
        presenter.prepareSuccessView(tick(1, 0, defeated(SLIME, 3)));

        assertEquals(List.of(cue(SoundEvent.ENEMY_DEFEATED, SLIME)), recorder.take());
    }

    @Test
    void severalDefeatsInOneTickSoundOncePerKind() {
        presenter.prepareSuccessView(tick(1, 0));
        recorder.take();

        presenter.prepareSuccessView(tick(1, 0, defeated(SLIME, 1), defeated(SLIME, 1),
                defeated(ORC, 1), defeated(SLIME, 1)));

        assertEquals(List.of(cue(SoundEvent.ENEMY_DEFEATED, SLIME),
                cue(SoundEvent.ENEMY_DEFEATED, ORC)), recorder.take());
    }

    @Test
    void survivedHitSoundsAsHurtOnce() {
        presenter.prepareSuccessView(tick(1, 0, calm(ORC)));
        recorder.take();

        presenter.prepareSuccessView(tick(1, 0, hurt(ORC, 1)));
        presenter.prepareSuccessView(tick(1, 0, hurt(ORC, 2)));

        assertEquals(List.of(cue(SoundEvent.ENEMY_HURT, ORC)), recorder.take());
    }

    @Test
    void attackSoundsOnItsKindsStrikeTickOnly() {
        presenter.prepareSuccessView(tick(1, 0, attacking(ORC, ORC_STRIKE_TICK - 1),
                attacking(SLIME, ORC_STRIKE_TICK)));
        recorder.take();

        presenter.prepareSuccessView(tick(1, 0, attacking(ORC, ORC_STRIKE_TICK),
                attacking(SLIME, ORC_STRIKE_TICK + 1)));
        presenter.prepareSuccessView(tick(1, 0, attacking(ORC, ORC_STRIKE_TICK + 1),
                attacking(SLIME, ORC_STRIKE_TICK + 2)));

        assertEquals(List.of(cue(SoundEvent.ENEMY_ATTACK, ORC)), recorder.take());
    }

    @Test
    void namedAttackIsAnnouncedWithItsNameAndTimedByItsMob() {
        presenter.prepareSuccessView(tick(1, 0, using(ORC, "attack", ORC_STRIKE_TICK - 1)));
        recorder.take();

        presenter.prepareSuccessView(tick(1, 0, using(ORC, "attack", ORC_STRIKE_TICK)));

        assertEquals(List.of(SoundCue.of(SoundEvent.ENEMY_ATTACK, ORC, "attack")),
                recorder.take());
    }

    @Test
    void comboSoundsOnBothOfItsClaws() {
        presenter.prepareSuccessView(tick(1, 0, using(WEREBEAR, COMBO, 1)));
        recorder.take();
        SoundCue combo = SoundCue.of(SoundEvent.ENEMY_ATTACK, WEREBEAR, COMBO);

        for (int ticksIntoCombo = 2; ticksIntoCombo <= SECOND_CLAW_TICK + 1; ticksIntoCombo++) {
            presenter.prepareSuccessView(tick(1, 0, using(WEREBEAR, COMBO, ticksIntoCombo)));
        }

        assertEquals(List.of(combo, combo), recorder.take());
    }

    @Test
    void roarSoundsOnItsFirstTick() {
        presenter.prepareSuccessView(tick(1, 0, calm(WEREBEAR)));
        recorder.take();

        presenter.prepareSuccessView(tick(1, 0, using(WEREBEAR, ROAR, ROAR_START_TICK)));
        presenter.prepareSuccessView(tick(1, 0, using(WEREBEAR, ROAR, ROAR_START_TICK + 1)));

        assertEquals(List.of(SoundCue.of(SoundEvent.ENEMY_ATTACK, WEREBEAR, ROAR)),
                recorder.take());
    }

    @Test
    void movesWithoutTimingAreSilent() {
        presenter.prepareSuccessView(tick(1, 0, calm(WEREBEAR)));
        recorder.take();

        for (int ticksIntoSwipe = 0; ticksIntoSwipe <= SECOND_CLAW_TICK; ticksIntoSwipe++) {
            presenter.prepareSuccessView(tick(1, 0, using(WEREBEAR, "swipe", ticksIntoSwipe)));
        }

        assertEquals(List.of(), recorder.take());
    }

    @Test
    void frozenWaveRepeatsNothing() {
        presenter.prepareSuccessView(tick(1, 0, calm(SLIME), calm(ORC)));
        recorder.take();

        // Once the player is defeated the wave presents the same mobs every tick.
        for (int frozenTick = 0; frozenTick < 3; frozenTick++) {
            presenter.prepareSuccessView(tick(1, 0, defeated(SLIME, 1),
                    attacking(ORC, ORC_STRIKE_TICK)));
        }

        assertEquals(List.of(cue(SoundEvent.ENEMY_DEFEATED, SLIME),
                cue(SoundEvent.ENEMY_ATTACK, ORC)), recorder.take());
    }

    @Test
    void waveThatCannotStartReachesTheDisplayQuietly() {
        presenter.prepareFailView(tick(0, 0), "Wave 1 could not start.");

        assertEquals(List.of("Wave 1 could not start."), displayed);
        assertEquals(List.of(), recorder.take());
    }
}
