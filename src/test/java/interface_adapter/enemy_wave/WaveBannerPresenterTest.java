package interface_adapter.enemy_wave;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import use_case.generate_mob_waves.EnemyOutputData;
import use_case.generate_mob_waves.GenerateMobWavesOutputData;

/**
 * Checks the announcement the presenter writes as each wave starts: the wave's heading, how
 * long ago it started, and the warning line naming the boss when the wave brings one.
 */
class WaveBannerPresenterTest {
    private static final int SIZE = 40;

    private final EnemyWaveViewModel viewModel = new EnemyWaveViewModel();
    private final EnemyWavePresenter presenter = new EnemyWavePresenter(viewModel);

    private static GenerateMobWavesOutputData tick(int waveNumber, EnemyOutputData... enemies) {
        return new GenerateMobWavesOutputData(waveNumber, Arrays.asList(enemies), List.of(), 0);
    }

    private static EnemyOutputData slime() {
        return new EnemyOutputData(0, 0, SIZE, SIZE, true, false, false, 0, 1, 1, "slime",
                false, 0);
    }

    private static EnemyOutputData boss(String typeId, boolean defeated) {
        return new EnemyOutputData(0, 0, SIZE, SIZE, true, false, defeated, 0, 20, 20, typeId,
                false, 0, new EnemyOutputData.Status("", false, 0, false, true));
    }

    private WaveBannerDisplayData banner() {
        return viewModel.getState().getWaveBanner();
    }

    @Test
    void nothingIsAnnouncedBeforeTheFirstWave() {
        assertEquals("", banner().getHeadline());
        assertFalse(banner().hasBossWarning());

        presenter.prepareSuccessView(tick(0));

        assertEquals("", banner().getHeadline());
        assertFalse(banner().hasBossWarning());
    }

    @Test
    void newWaveIsAnnouncedFromTheTickItStarts() {
        presenter.prepareSuccessView(tick(0));
        presenter.prepareSuccessView(tick(1, slime()));
        assertEquals("Wave 1", banner().getHeadline());
        assertEquals(0, banner().getTicksSinceStart());

        presenter.prepareSuccessView(tick(1, slime()));
        presenter.prepareSuccessView(tick(1, slime()));
        assertEquals(2, banner().getTicksSinceStart());

        presenter.prepareSuccessView(tick(2, slime()));
        assertEquals("Wave 2", banner().getHeadline());
        assertEquals(0, banner().getTicksSinceStart());
    }

    @Test
    void ordinaryWaveHasNoBossWarning() {
        presenter.prepareSuccessView(tick(4, slime(), slime()));

        assertFalse(banner().hasBossWarning());
        assertEquals("", banner().getBossWarning());
    }

    @Test
    void bossWaveWarnsThatItsBossApproaches() {
        presenter.prepareSuccessView(tick(5, slime(), boss("werebear", false)));

        assertTrue(banner().hasBossWarning());
        assertEquals("The Werebear approaches", banner().getBossWarning());
        assertEquals("Wave 5", banner().getHeadline());
    }

    @Test
    void bossNameIsWrittenOutFromItsTypeId() {
        presenter.prepareSuccessView(tick(5, boss("big_orc", false)));

        assertEquals("The Big orc approaches", banner().getBossWarning());
    }

    @Test
    void warningStaysWithItsWaveAndEndsWithTheNext() {
        presenter.prepareSuccessView(tick(5, boss("werebear", false)));
        presenter.prepareSuccessView(tick(5, boss("werebear", true)));
        assertTrue(banner().hasBossWarning(), "still the boss wave after the boss falls");
        assertEquals(1, banner().getTicksSinceStart());

        presenter.prepareSuccessView(tick(6, slime()));
        assertFalse(banner().hasBossWarning());
    }

    @Test
    void failedTickKeepsCountingTheCurrentWave() {
        presenter.prepareSuccessView(tick(3, slime()));
        presenter.prepareFailView(tick(3), "Wave 4 could not start.");

        assertEquals("Wave 3", banner().getHeadline());
        assertEquals(1, banner().getTicksSinceStart());
    }

    @Test
    void displayDataRejectsNegativeAgesAndMissingText() {
        assertThrows(IllegalArgumentException.class,
                () -> new WaveBannerDisplayData("Wave 1", "", -1));
        assertThrows(NullPointerException.class,
                () -> new WaveBannerDisplayData(null, "", 0));
        assertThrows(NullPointerException.class,
                () -> new WaveBannerDisplayData("Wave 1", null, 0));
    }

    @Test
    void stateWithoutAnAnnouncementUsesNone() {
        EnemyWaveState state = new EnemyWaveState("Wave 2", "", List.of(), 0, List.of(), "", 0);

        assertSame(WaveBannerDisplayData.none(), state.getWaveBanner());
        assertThrows(NullPointerException.class, () -> new EnemyWaveState("Wave 2", "",
                List.of(), 0, List.of(), "", 0, null, null));
    }
}
