package interface_adapter.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.update_game.UpdateGameOutputData;

/** Checks that the presenter picks the right animation and counts its ticks. */
class GamePresenterTest {
    private GameViewModel viewModel;
    private GamePresenter presenter;

    @BeforeEach
    void setUp() {
        viewModel = new GameViewModel(
                new GameState(0, 0, 48, PlayerAnimation.IDLE, false, 0, 10, 10));
        presenter = new GamePresenter(viewModel);
    }

    @Test
    void standingStillPlaysIdleAndAdvancesItsTick() {
        presenter.present(new UpdateGameOutputData(0, 0, 48, false, false, 10, 10, false));
        presenter.present(new UpdateGameOutputData(0, 0, 48, false, false, 10, 10, false));

        assertEquals(PlayerAnimation.IDLE, viewModel.getState().getPlayerAnimation());
        assertEquals(2, viewModel.getState().getPlayerAnimationTick());
    }

    @Test
    void startingToMoveSwitchesToWalkFromTheFirstFrame() {
        presenter.present(new UpdateGameOutputData(0, 0, 48, false, false, 10, 10, false));
        presenter.present(new UpdateGameOutputData(4, 0, 48, true, false, 10, 10, false));

        assertEquals(PlayerAnimation.WALK, viewModel.getState().getPlayerAnimation());
        assertEquals(0, viewModel.getState().getPlayerAnimationTick());
    }

    @Test
    void walkingKeepsCountingPastOneLoop() {
        for (int tick = 0; tick < 50; tick++) {
            presenter.present(new UpdateGameOutputData(0, 0, 48, true, false, 10, 10, false));
        }

        // First walking tick is 0, so 50 walking ticks end on 49. The view does the looping.
        assertEquals(PlayerAnimation.WALK, viewModel.getState().getPlayerAnimation());
        assertEquals(49, viewModel.getState().getPlayerAnimationTick());
    }

    @Test
    void stoppingSwitchesBackToIdleFromTheFirstFrame() {
        presenter.present(new UpdateGameOutputData(0, 0, 48, true, false, 10, 10, false));
        presenter.present(new UpdateGameOutputData(4, 0, 48, true, false, 10, 10, false));
        presenter.present(new UpdateGameOutputData(4, 0, 48, false, false, 10, 10, false));

        assertEquals(PlayerAnimation.IDLE, viewModel.getState().getPlayerAnimation());
        assertEquals(0, viewModel.getState().getPlayerAnimationTick());
    }

    @Test
    void continuesTheAnimationAlreadyInTheViewModel() {
        GameViewModel walking = new GameViewModel(
                new GameState(0, 0, 48, PlayerAnimation.WALK, false, 10, 10, 10));
        GamePresenter continuing = new GamePresenter(walking);

        continuing.present(new UpdateGameOutputData(4, 0, 48, true, false, 10, 10, false));

        assertEquals(11, walking.getState().getPlayerAnimationTick());
    }

    @Test
    void positionIsRoundedAndFacingIsPassedThrough() {
        presenter.present(new UpdateGameOutputData(10.6, 20.4, 48, true, true, 10, 10, false));

        assertEquals(11, viewModel.getState().getPlayerX());
        assertEquals(20, viewModel.getState().getPlayerY());
        assertTrue(viewModel.getState().isPlayerFacingLeft());
    }

    @Test
    void knockbackPlaysTheHurtAnimationFromItsFirstFrame() {
        presenter.present(new UpdateGameOutputData(0, 0, 48, true, false, 10, 10, false));
        presenter.present(new UpdateGameOutputData(0, 0, 48, false, false, 9, 10, true));

        assertEquals(PlayerAnimation.HURT, viewModel.getState().getPlayerAnimation());
        assertEquals(0, viewModel.getState().getPlayerAnimationTick());

        presenter.present(new UpdateGameOutputData(0, 0, 48, false, false, 9, 10, true));
        assertEquals(1, viewModel.getState().getPlayerAnimationTick());

        presenter.present(new UpdateGameOutputData(0, 0, 48, false, false, 9, 10, false));
        assertEquals(PlayerAnimation.IDLE, viewModel.getState().getPlayerAnimation());
    }

    @Test
    void passesHealthThroughAndReportsDefeatAtZero() {
        presenter.present(new UpdateGameOutputData(0, 0, 48, false, false, 7, 10, false));

        assertEquals(7, viewModel.getState().getPlayerHealth());
        assertEquals(10, viewModel.getState().getPlayerMaxHealth());
        assertFalse(viewModel.getState().isPlayerDefeated());

        presenter.present(new UpdateGameOutputData(0, 0, 48, false, false, 0, 10, false));

        assertTrue(viewModel.getState().isPlayerDefeated());
    }
}
