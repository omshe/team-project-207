package data_access.recognition;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.Arrays;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Checks the native CPU session, model policy and fixture-specific render angles end to end. */
class OnnxParityTest {
    @Test
    void matchesAllExportedLogitsLabelsAndDecisions() {
        final JsonArray vectors = VectorParityTest.fixtures("vector-fixtures.json");
        final JsonArray expected = VectorParityTest.fixtures("expected-decisions.json");
        final long[] times = new long[vectors.size()];
        try (OnnxSpellRecognizer model = new OnnxSpellRecognizer()) {
            model.infer(new byte[64 * 64]);
            for (int i = 0; i < vectors.size(); i++) {
                final JsonObject source = vectors.get(i).getAsJsonObject();
                final JsonObject answer = expected.get(i).getAsJsonObject();
                assertEquals(source.get("sample_id"), answer.get("sample_id"));
                final double[][][] paths = VectorParityTest.rotated(source);
                final long start = System.nanoTime();
                final float[] logits = model.infer(VectorRaster.render(paths));
                final Optional<String> decision = model.decide(logits, paths);
                times[i] = System.nanoTime() - start;
                final JsonArray scores = answer.getAsJsonArray("expected_logits");
                int top = 0;
                for (int j = 0; j < logits.length; j++) {
                    final double target = scores.get(j).getAsDouble();
                    assertEquals(target, logits[j], 1e-5 + Math.abs(target) * 1e-4);
                    if (logits[j] > logits[top]) {
                        top = j;
                    }
                }
                assertEquals(answer.get("raw_prediction_index").getAsInt(), top);
                assertEquals(answer.get("accepted").getAsBoolean(), decision.isPresent());
                assertEquals(answer.get("cast_label").getAsString(), decision.orElseThrow());
            }
        }
        Arrays.sort(times);
        System.out.printf("Warm render, inference and policy (18 fixtures): "
                + "median %.2f ms, p95 %.2f ms%n", times[8] / 1e6, times[17] / 1e6);
    }

    @Test
    void rejectsUncertainScoresAndIncompleteFireballWithoutFallback() {
        try (OnnxSpellRecognizer model = new OnnxSpellRecognizer()) {
            model.infer(new byte[64 * 64]);
            final double[][][] openArc = {{{5, 0}, {0, 5}, {5, 10}}};
            final float[] scores = new float[8];
            assertTrue(model.decide(scores, openArc).isEmpty());
            scores[5] = 20;
            assertTrue(model.decide(scores, openArc).isEmpty());
            final double[][] ring = new double[33][2];
            for (int i = 0; i < ring.length; i++) {
                final double angle = 2 * Math.PI * i / (ring.length - 1);
                ring[i][0] = Math.cos(angle) * 24;
                ring[i][1] = Math.sin(angle) * 24;
            }
            final double[][][] smallGaps = {Arrays.copyOfRange(ring, 0, 16),
                Arrays.copyOfRange(ring, 17, ring.length)};
            assertEquals(Optional.of("fireball"), model.decide(scores, smallGaps));
            final double[][][] openHalf = {Arrays.copyOfRange(ring, 0, 17)};
            assertTrue(model.decide(scores, openHalf).isEmpty());
            scores[5] = Float.NaN;
            assertThrows(IllegalStateException.class, () -> model.decide(scores, openArc));
        }
    }
}
