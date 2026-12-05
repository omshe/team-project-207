package interface_adapter.load_run;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import use_case.load_run.LoadRunInputData;

/** Checks that load actions reach the input boundary without controller-side rules. */
class LoadRunControllerTest {
    private static final int TWO_REQUESTS = 2;

    @Test
    void forwardsOneImmutableRequestForEachLoadAction() {
        List<LoadRunInputData> requests = new ArrayList<>();
        LoadRunController controller = new LoadRunController(input -> requests.add(input));

        controller.load();
        controller.load();

        assertEquals(TWO_REQUESTS, requests.size());
        for (LoadRunInputData request : requests) {
            assertNotNull(request);
        }
    }
}
