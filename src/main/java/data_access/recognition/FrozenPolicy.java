package data_access.recognition;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

/** Applies the matching model's score thresholds and original-path Fireball gate. */
final class FrozenPolicy {
    private final List<String> labels;
    private final double confidence;
    private final double margin;
    private final double maxGap;
    private final double minCoverage;
    private final double minArea;

    FrozenPolicy(JsonArray names, JsonObject thresholds) {
        labels = StreamSupport.stream(names.spliterator(), false)
                .map(value -> value.getAsString()).collect(Collectors.toUnmodifiableList());
        confidence = thresholds.get("min_confidence").getAsDouble();
        margin = thresholds.get("min_margin").getAsDouble();
        final JsonObject gate = thresholds.getAsJsonObject("fireball_gate");
        maxGap = gate.get("max_gap").getAsDouble();
        minCoverage = gate.get("min_coverage").getAsDouble();
        minArea = gate.get("min_area_ratio").getAsDouble();
    }

    Optional<String> decide(float[] logits, double[][][] paths) {
        if (logits.length != labels.size()) {
            throw new IllegalStateException("Unexpected classifier output size");
        }
        int best = 0;
        for (int i = 0; i < logits.length; i++) {
            if (!Float.isFinite(logits[i])) {
                throw new IllegalStateException("Nonfinite classifier output");
            }
            if (logits[i] > logits[best]) {
                best = i;
            }
        }
        double sum = 0;
        double second = 0;
        for (int i = 0; i < logits.length; i++) {
            final double score = Math.exp((double) logits[i] - logits[best]);
            sum += score;
            if (i != best) {
                second = Math.max(second, score);
            }
        }
        if (1 / sum < confidence || (1 - second) / sum < margin) {
            return Optional.empty();
        }
        final String label = labels.get(best);
        if ("fireball".equals(label)) {
            final double[] geometry = StrokeGeometry.features(paths);
            if (!(geometry[0] <= maxGap && geometry[1] >= minCoverage
                    && geometry[2] >= minArea)) {
                return Optional.empty();
            }
        }
        return Optional.of(label);
    }
}
