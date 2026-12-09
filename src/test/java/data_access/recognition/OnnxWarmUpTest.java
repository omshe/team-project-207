package data_access.recognition;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.google.gson.JsonObject;
import java.lang.reflect.Field;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Checks that startup prepares the real native session without altering recognition results. */
class OnnxWarmUpTest {
    /**
     * Repeated warm-up and real inference reuse the initialized native session.
     *
     * @throws Exception if the model, its session field or the test fixtures cannot be loaded
     */
    @Test
    void warmUpPreparesAndReusesTheSessionForRealRecognition() throws Exception {
        final Field sessionField = OnnxSpellRecognizer.class.getDeclaredField("session");
        sessionField.setAccessible(true);
        try (OnnxSpellRecognizer model = new OnnxSpellRecognizer()) {
            model.warmUp();
            final Object preparedSession = sessionField.get(model);
            assertNotNull(preparedSession);

            model.warmUp();
            assertSame(preparedSession, sessionField.get(model));

            final JsonObject source = VectorParityTest.fixtures("vector-fixtures.json")
                    .get(0).getAsJsonObject();
            final JsonObject answer = VectorParityTest.fixtures("expected-decisions.json")
                    .get(0).getAsJsonObject();
            final double[][][] paths = VectorParityTest.rotated(source);
            final float[] logits = model.infer(VectorRaster.render(paths));
            assertEquals(Optional.of(answer.get("cast_label").getAsString()),
                    model.decide(logits, paths));
            assertSame(preparedSession, sessionField.get(model));
        }
    }
}
