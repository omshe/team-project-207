package use_case.cast_spell;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Verifies immutable registration and single-owner outcomes. */
class CastSpellDispatcherTest {
    @Test
    void delegatesUnchangedAndDoesNotPresentSecondSuccess() {
        List<CastSpellInputData> calls = new ArrayList<>();
        List<String> results = new ArrayList<>();
        CastSpellOutputBoundary output = output(results);
        Map<String, CastSpellInputBoundary> handlers = new HashMap<>();
        handlers.put("chain_lightning", input -> {
            calls.add(input);
            output.prepareSuccessView(new CastSpellOutputData("chain_lightning", "Lightning"));
        });
        CastSpellDispatcher dispatcher = new CastSpellDispatcher(handlers, output);
        handlers.clear();
        CastSpellInputData request = new CastSpellInputData("chain_lightning", 12, 34);
        dispatcher.execute(request);
        assertEquals(List.of(request), calls);
        assertEquals(List.of("success"), results);
        assertThrows(UnsupportedOperationException.class,
                () -> dispatcher.getAvailableSpellIds().clear());
    }

    @Test
    void unavailableAndNullIdentitiesProduceOnlyLookupFailure() {
        List<String> results = new ArrayList<>();
        CastSpellDispatcher dispatcher = new CastSpellDispatcher(Map.of(), output(results));
        dispatcher.execute(new CastSpellInputData(null, 0, 0));
        dispatcher.execute(new CastSpellInputData("unknown", 0, 0));
        assertEquals(List.of("failure", "failure"), results);
    }

    private static CastSpellOutputBoundary output(List<String> results) {
        return new CastSpellOutputBoundary() {
            @Override
            public void prepareSuccessView(CastSpellOutputData data) {
                results.add("success");
            }

            @Override
            public void prepareFailView(String message) {
                results.add("failure");
            }
        };
    }
}
