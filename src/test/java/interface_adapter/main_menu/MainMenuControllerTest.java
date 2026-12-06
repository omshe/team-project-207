package interface_adapter.main_menu;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Checks that each menu choice runs its own use case and only that one. */
class MainMenuControllerTest {
    private final List<String> calls = new ArrayList<>();
    private final MainMenuController controller = new MainMenuController(
            () -> calls.add("start run"), () -> calls.add("quit game"),
            () -> calls.add("open tutorial"));

    @Test
    void playStartsRun() {
        controller.play();

        assertEquals(List.of("start run"), calls);
    }

    @Test
    void tutorialOpensTheTutorial() {
        controller.tutorial();

        assertEquals(List.of("open tutorial"), calls);
    }

    @Test
    void exitQuitsTheGame() {
        controller.exit();

        assertEquals(List.of("quit game"), calls);
    }
}
