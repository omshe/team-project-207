package interface_adapter.shield;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import use_case.raise_shield.RaiseShieldOutputData;

/** Checks the display state the shield presenter writes to its view model. */
class ShieldPresenterTest {
    private final ShieldViewModel viewModel = new ShieldViewModel();
    private final ShieldPresenter presenter = new ShieldPresenter(viewModel);

    @Test
    void viewModelStartsLoweredReadyAndWithoutFlash() {
        ShieldState state = viewModel.getState();
        assertFalse(state.isRaised());
        assertEquals(1, state.getRechargeProgress());
        assertEquals(0, state.getFlashStrength());
    }

    @Test
    void raisedReadyShieldIsShownFullyCharged() {
        presenter.present(new RaiseShieldOutputData(true, 0, 300, false, 0));

        ShieldState state = viewModel.getState();
        assertTrue(state.isRaised());
        assertEquals(1, state.getRechargeProgress());
        assertEquals(0, state.getFlashStrength());
    }

    @Test
    void rechargeProgressGrowsAsTheBreakRunsOut() {
        presenter.present(new RaiseShieldOutputData(false, 300, 300, true, 0));
        assertEquals(0, viewModel.getState().getRechargeProgress(), 1e-9);

        presenter.present(new RaiseShieldOutputData(false, 75, 300, true, 225));
        assertEquals(0.75, viewModel.getState().getRechargeProgress(), 1e-9);
    }

    @Test
    void flashStartsFullThenFadesOutWithinQuarterSecond() {
        presenter.present(new RaiseShieldOutputData(false, 300, 300, true, 0));
        assertEquals(1, viewModel.getState().getFlashStrength(), 1e-9);

        presenter.present(new RaiseShieldOutputData(false, 295, 300, true, 5));
        assertEquals(1 - 5.0 / ShieldPresenter.FLASH_TICKS,
                viewModel.getState().getFlashStrength(), 1e-9);

        presenter.present(new RaiseShieldOutputData(false, 285, 300, true,
                ShieldPresenter.FLASH_TICKS));
        assertEquals(0, viewModel.getState().getFlashStrength());
    }
}
