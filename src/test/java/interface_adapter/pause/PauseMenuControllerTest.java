package interface_adapter.pause;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Checks that each pause action runs its own use case and only that one. */
class PauseMenuControllerTest {
    private final List<String> calls = new ArrayList<>();
    private final PauseMenuController controller = new PauseMenuController(
            () -> calls.add("pause"), () -> calls.add("resume"), () -> calls.add("quit"));

    @Test
    void pausePausesTheGame() {
        controller.pause();

        assertEquals(List.of("pause"), calls);
    }

    @Test
    void resumeResumesTheGame() {
        controller.resume();

        assertEquals(List.of("resume"), calls);
    }

    @Test
    void quitQuitsTheGame() {
        controller.quit();

        assertEquals(List.of("quit"), calls);
    }
}
