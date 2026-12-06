package interface_adapter.game_over;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import use_case.save_run_card.SaveRunCardInputData;

/** Checks that the death screen's controllers pass each choice to the right use case. */
class GameOverControllerTest {
    private final List<String> calls = new ArrayList<>();
    private final List<SaveRunCardInputData> saves = new ArrayList<>();

    @Test
    void saveRunCardSendsTheDestinationAndBackground() {
        GameOverController controller = controller();

        controller.saveRunCard("/cards/run.png", new byte[] {7});

        assertEquals(1, saves.size());
        assertEquals("/cards/run.png", saves.get(0).getDestination());
        assertArrayEquals(new byte[] {7}, saves.get(0).getBackgroundJpeg());
        assertEquals(List.of(), calls);
    }

    @Test
    void quitQuitsTheGame() {
        GameOverController controller = controller();

        controller.quit();

        assertEquals(List.of("quit"), calls);
        assertEquals(List.of(), saves);
    }

    @Test
    void retryAsksForFreshRun() {
        GameOverController controller = controller();

        controller.retry();

        assertEquals(List.of("retry"), calls);
        assertEquals(List.of(), saves);
    }

    @Test
    void endRunControllerRunsTheUseCaseOncePerTick() {
        EndRunController controller = new EndRunController(() -> calls.add("tick"));

        controller.tick();
        controller.tick();

        assertEquals(List.of("tick", "tick"), calls);
    }

    private GameOverController controller() {
        return new GameOverController(input -> saves.add(input), () -> calls.add("retry"),
                () -> calls.add("quit"));
    }
}
