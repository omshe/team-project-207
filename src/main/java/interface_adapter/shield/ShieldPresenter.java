package interface_adapter.shield;

import java.util.Objects;
import use_case.raise_shield.RaiseShieldOutputBoundary;
import use_case.raise_shield.RaiseShieldOutputData;

/**
 * Turns the shield's state into what the view draws: whether the shield shows, how full its
 * recharge icon is, and how strong the absorb flash is. It holds no game rules.
 */
public class ShieldPresenter implements RaiseShieldOutputBoundary {
    /** How long the absorb flash lasts: a quarter of a second at 60 ticks per second. */
    static final int FLASH_TICKS = 15;

    private final ShieldViewModel viewModel;

    /**
     * Creates the presenter.
     *
     * @param viewModel where each tick's display state is written
     * @throws NullPointerException if {@code viewModel} is null
     */
    public ShieldPresenter(ShieldViewModel viewModel) {
        this.viewModel = Objects.requireNonNull(viewModel);
    }

    @Override
    public void present(RaiseShieldOutputData outputData) {
        double recharged = outputData.getBreakTicks() - outputData.getBrokenTicksLeft();
        double rechargeProgress = recharged / outputData.getBreakTicks();
        viewModel.setState(new ShieldState(outputData.isRaised(), rechargeProgress,
                flashStrength(outputData)));
    }

    /** Fades the absorb flash from full to nothing over {@link #FLASH_TICKS} ticks. */
    private static double flashStrength(RaiseShieldOutputData outputData) {
        if (!outputData.hasAbsorbed() || outputData.getTicksSinceAbsorb() >= FLASH_TICKS) {
            return 0;
        }
        return 1 - (double) outputData.getTicksSinceAbsorb() / FLASH_TICKS;
    }
}
