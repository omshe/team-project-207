package data_access.recognition;

import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.nio.FloatBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Map;
import java.util.Optional;
import use_case.prepare_spell.DrawingSubmission;
import use_case.prepare_spell.RecognitionInteractor;

/** Loads and reuses the pinned local CPU session exclusively on one delivery worker. */
public final class OnnxSpellRecognizer implements RecognitionInteractor.Model, AutoCloseable {
    private static final String CONFIG_HASH =
            "949d379422dfd9acece2da9150b286ab9dc703f728f6c044ca54bfec32be5beb";
    private OrtEnvironment environment;
    private OrtSession session;
    private FrozenPolicy policy;
    private String inputName;
    private String outputName;

    /** Creates a lazy worker-owned loader. */
    public OnnxSpellRecognizer() {
    }

    /**
     * Prepares preprocessing, the native session and inference before a player submits a drawing.
     * The synthetic result is discarded; this never submits a cast or publishes feedback.
     * Call on the same delivery worker that owns {@link #predict} and {@link #close}.
     * Lazy initialization remains available when warm-up is skipped or fails.
     *
     * @throws IllegalStateException if recognition resources or native inference are unavailable
     */
    public void warmUp() {
        final double[][][] paths = {{{0, 0}, {1, 0}, {1, 1}, {0, 1}, {0, 0}}};
        decide(infer(VectorRaster.render(paths)), paths);
    }

    @Override
    public Optional<String> predict(DrawingSubmission drawing) {
        final double[][][] paths = new double[drawing.strokes().size()][][];
        for (int i = 0; i < paths.length; i++) {
            final DrawingSubmission.Stroke stroke = drawing.strokes().get(i);
            paths[i] = new double[stroke.points().size()][2];
            for (int j = 0; j < paths[i].length; j++) {
                final DrawingSubmission.Point point = stroke.points().get(j);
                paths[i][j][0] = point.horizontal();
                paths[i][j][1] = point.vertical();
            }
        }
        return decide(infer(VectorRaster.render(paths)), paths);
    }

    Optional<String> decide(float[] logits, double[][][] paths) {
        return policy.decide(logits, paths);
    }

    float[] infer(byte[] image) {
        try {
            if (session == null) {
                load();
            }
            final float[] pixels = new float[image.length];
            for (int i = 0; i < pixels.length; i++) {
                pixels[i] = Byte.toUnsignedInt(image[i]) / 255.0f;
            }
            final long[] shape = {1, 1, VectorRaster.SIZE, VectorRaster.SIZE};
            try (OnnxTensor tensor = OnnxTensor.createTensor(environment,
                    FloatBuffer.wrap(pixels), shape);
                    OrtSession.Result result = session.run(Map.of(inputName, tensor))) {
                return ((float[][]) result.get(outputName).orElseThrow().getValue())[0];
            }
        } catch (OrtException | IOException | RuntimeException | LinkageError failure) {
            throw new IllegalStateException("Spell recognition is unavailable", failure);
        }
    }

    private void load() throws IOException, OrtException {
        final JsonObject config = json(verified("recognition-config.json", CONFIG_HASH));
        if (!"vector-64-v1".equals(config.get("preprocessing").getAsString())) {
            throw new IOException("Unsupported recognition preprocessing version");
        }
        final byte[] model = verified("spellbound.onnx", config.get("onnx_sha256").getAsString());
        policy = new FrozenPolicy(config.getAsJsonArray("labels"),
                config.getAsJsonObject("thresholds"));
        inputName = config.get("input").getAsString();
        outputName = config.get("output").getAsString();
        environment = OrtEnvironment.getEnvironment();
        try (OrtSession.SessionOptions options = new OrtSession.SessionOptions()) {
            options.setIntraOpNumThreads(1);
            options.setInterOpNumThreads(1);
            session = environment.createSession(model, options);
        }
    }

    private static JsonObject json(byte[] bytes) {
        return JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static byte[] verified(String name, String expected) throws IOException {
        try (InputStream file = OnnxSpellRecognizer.class
                .getResourceAsStream("/recognition/" + name)) {
            if (file == null) {
                throw new IOException("Missing recognition resource " + name);
            }
            final byte[] bytes = file.readAllBytes();
            final StringBuilder hex = new StringBuilder();
            for (byte value : MessageDigest.getInstance("SHA-256").digest(bytes)) {
                hex.append(String.format("%02x", value));
            }
            if (!expected.contentEquals(hex)) {
                throw new IOException("Incorrect recognition resource " + name);
            }
            return bytes;
        } catch (NoSuchAlgorithmException failure) {
            throw new IllegalStateException(failure);
        }
    }

    @Override
    public void close() {
        if (session != null) {
            try {
                session.close();
            } catch (OrtException failure) {
                throw new IllegalStateException("Could not close recognition session", failure);
            } finally {
                session = null;
            }
        }
    }
}
