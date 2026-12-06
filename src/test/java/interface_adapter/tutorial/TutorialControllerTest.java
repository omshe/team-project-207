package interface_adapter.tutorial;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Checks that Back runs the close-tutorial use case and only that one. */
class TutorialControllerTest {
    private final List<String> calls = new ArrayList<>();

    @Test
    void backClosesTheTutorial() {
        new TutorialController(() -> calls.add("close tutorial")).back();

        assertEquals(List.of("close tutorial"), calls);
    }
}
