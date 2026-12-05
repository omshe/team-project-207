package interface_adapter.shield;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Checks that the shield controller passes each tick's key state to the use case. */
class ShieldControllerTest {
    @Test
    void eachTickSendsWhetherTheKeyIsHeld() {
        List<Boolean> received = new ArrayList<>();
        ShieldController controller = new ShieldController(
                input -> received.add(input.isHeld()));

        controller.tick(true);
        controller.tick(false);

        assertEquals(List.of(true, false), received);
    }

    @Test
    void rejectsMissingUseCase() {
        assertThrows(NullPointerException.class, () -> new ShieldController(null));
    }
}
