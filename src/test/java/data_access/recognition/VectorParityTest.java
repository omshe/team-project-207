package data_access.recognition;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.junit.jupiter.api.Test;

/** Checks exported images and independent original-path geometry from the public bundle. */
class VectorParityTest {
    static JsonArray fixtures(String resource) {
        try (InputStreamReader reader = new InputStreamReader(
                VectorParityTest.class.getResourceAsStream("/recognition/" + resource),
                StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("fixtures");
        } catch (java.io.IOException failure) {
            throw new AssertionError(failure);
        }
    }

    static double[][][] paths(JsonObject row) {
        return new Gson().fromJson(row.get("strokes"), double[][][].class);
    }

    static double[][][] rotated(JsonObject row) {
        final double[][][] paths = paths(row);
        final double[] box = StrokeGeometry.bounds(paths);
        final double angle = Math.toRadians(row.get("render_angle_degrees").getAsDouble());
        for (double[][] path : paths) {
            for (double[] point : path) {
                final double x = point[0] - (box[0] + box[2]) / 2;
                final double y = point[1] - (box[1] + box[3]) / 2;
                point[0] = x * Math.cos(angle) - y * Math.sin(angle);
                point[1] = x * Math.sin(angle) + y * Math.cos(angle);
            }
        }
        return paths;
    }

    @Test
    void allOriginalPathsMatchFrozenLoopFeatures() {
        for (JsonElement element : fixtures("vector-fixtures.json")) {
            final JsonObject row = element.getAsJsonObject();
            final JsonObject expected = row.getAsJsonObject("geometry_features");
            final double[] actual = StrokeGeometry.features(paths(row));
            assertEquals(expected.get("fireball_gap").getAsDouble(), actual[0], 1e-7);
            assertEquals(expected.get("fireball_coverage").getAsDouble(), actual[1], 1e-7);
            assertEquals(expected.get("fireball_area_ratio").getAsDouble(), actual[2], 1e-7);
        }
    }

    @Test
    void allRotatedFixtureImagesAreByteExact() throws Exception {
        final JsonArray fixtures = fixtures("vector-fixtures.json");
        assertEquals(18, fixtures.size());
        for (JsonElement element : fixtures) {
            final JsonObject row = element.getAsJsonObject();
            final byte[] actual = VectorRaster.render(rotated(row));
            final StringBuilder digest = new StringBuilder();
            for (byte value : MessageDigest.getInstance("SHA-256").digest(actual)) {
                digest.append(String.format("%02x", value));
            }
            assertEquals(row.get("expected_image_sha256").getAsString(), digest.toString(),
                    row.get("sample_id").getAsString());
        }
    }
}
