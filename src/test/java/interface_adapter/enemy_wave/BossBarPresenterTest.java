package interface_adapter.enemy_wave;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import use_case.generate_mob_waves.EnemyOutputData;
import use_case.generate_mob_waves.GenerateMobWavesOutputData;

/** Checks the boss bar and the attack, hurt and rage values the presenter passes on. */
class BossBarPresenterTest {
    private final EnemyWaveViewModel viewModel = new EnemyWaveViewModel();
    private final EnemyWavePresenter presenter = new EnemyWavePresenter(viewModel);

    private static EnemyOutputData mob(String typeId, boolean defeated, int health,
                                       EnemyOutputData.Status status) {
        return new EnemyOutputData(10, 20, 63, 57, false, false, defeated, 0, health, 25,
                typeId, false, 0, status);
    }

    private void present(EnemyOutputData... enemies) {
        presenter.prepareSuccessView(
                new GenerateMobWavesOutputData(5, Arrays.asList(enemies), List.of(), 0));
    }

    @Test
    void livingBossGetsBarWithItsNameHealthAndRage() {
        present(mob("slime", false, 1, EnemyOutputData.Status.ordinary()),
                mob("werebear", false, 12, new EnemyOutputData.Status("", false, 0, true, true)));

        EnemyWaveState state = viewModel.getState();
        assertTrue(state.hasBossBar());
        BossBarDisplayData bar = state.getBossBar();
        assertEquals("werebear", bar.getTypeId());
        assertEquals("Werebear", bar.getName());
        assertEquals(12, bar.getHealth());
        assertEquals(25, bar.getMaxHealth());
        assertTrue(bar.isEnraged());
        assertFalse(state.getEnemies().get(0).isBoss());
        assertTrue(state.getEnemies().get(1).isBoss());
    }

    @Test
    void noBossOrDefeatedBossMeansNoBar() {
        present(mob("slime", false, 1, EnemyOutputData.Status.ordinary()));
        assertFalse(viewModel.getState().hasBossBar());

        present(mob("werebear", true, 0, new EnemyOutputData.Status("", false, 0, false, true)));

        assertFalse(viewModel.getState().hasBossBar());
        assertNull(viewModel.getState().getBossBar());
        assertFalse(EnemyWaveState.empty().hasBossBar());
    }

    @Test
    void bossNamesAreCapitalisedWithSpacesForUnderscores() {
        present(mob("big_orc", false, 5, new EnemyOutputData.Status("", false, 0, false, true)));
        assertEquals("Big orc", viewModel.getState().getBossBar().getName());

        present(mob("", false, 5, new EnemyOutputData.Status("", false, 0, false, true)));
        assertEquals("", viewModel.getState().getBossBar().getName());
    }

    @Test
    void attackHurtAndRageReachTheDisplayData() {
        present(mob("werebear", false, 20,
                new EnemyOutputData.Status("slam", true, 7, true, true)));

        EnemyDisplayData enemy = viewModel.getState().getEnemies().get(0);
        assertEquals("slam", enemy.getAttackId());
        assertTrue(enemy.hasBeenHurt());
        assertEquals(7, enemy.getTicksSinceHurt());
        assertTrue(enemy.isEnraged());
    }

    @Test
    void displayDataWithoutStatusIsCalm() {
        EnemyDisplayData enemy = new EnemyDisplayData(0, 0, 1, 1, false, false, false, 0, 1, 1,
                "slime", false, 0);

        assertEquals("", enemy.getAttackId());
        assertFalse(enemy.hasBeenHurt());
        assertEquals(0, enemy.getTicksSinceHurt());
        assertFalse(enemy.isEnraged());
    }
}
