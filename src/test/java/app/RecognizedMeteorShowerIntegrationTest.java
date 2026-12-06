package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import entity.CrystalBurstSpell;
import entity.EnemyWave;
import entity.FireballSpell;
import entity.Player;
import interface_adapter.cast_spell.CastSpellViewModel;
import interface_adapter.game.GameViewModel;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionListener;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import use_case.cast_spell.CastSpellInputData;
import view.GamePanel;

/** Sends an existing star fixture through mouse capture, native ONNX and shared dispatch. */
class RecognizedMeteorShowerIntegrationTest {
    @Test
    void starUsesPinnedLabelAndFrozenReleaseAimWithoutProjectileLaunch() throws Exception {
        final double[][] points = star();
        final double[] aim = boundsCenter(points);
        final CastSpellViewModel model = new CastSpellViewModel();
        final CastSpellConfiguration casting = Main.createCastConfiguration(
                new Player(20, 20, 10, 4), new EnemyWave(), ChainLightningWiringTest.terrain(),
                model, Main.createProjectileConfiguration(new FireballSpell(),
                        new CrystalBurstSpell()));
        final AtomicReference<CastSpellInputData> received = new AtomicReference<>();
        final CountDownLatch enqueued = new CountDownLatch(1);
        final DrawingFeature[] feature = new DrawingFeature[1];
        final String property = "spellbook.developmentCasting";
        final String previous = System.getProperty(property);
        try {
            System.clearProperty(property);
            SwingUtilities.invokeAndWait(() -> {
                GameViewModel game = new GameViewModel(
                        DrawingCaptureIntegrationTest.playerAt(240, 100));
                GamePanel panel = DrawingCaptureIntegrationTest.panel(game);
                panel.setSize(512, 512);
                panel.followPlayer();
                DrawingCaptureIntegrationTest.paintFrame(panel);
                feature[0] = DrawingFeature.installRecognition(panel, new MouseAdapter() {},
                        casting.getAvailableSpellIds(), (id, x, y) -> {
                            received.set(new CastSpellInputData(id, x, y));
                            casting.getController().queueCast(id, x, y);
                            enqueued.countDown();
                        }).orElseThrow();
                DrawingCaptureIntegrationTest.mouse(panel, true,
                        (int) points[0][0], (int) points[0][1], 1);
                for (int i = 1; i < points.length; i++) {
                    MouseEvent drag = new MouseEvent(panel, MouseEvent.MOUSE_DRAGGED, i + 2,
                            MouseEvent.BUTTON1_DOWN_MASK, (int) points[i][0],
                            (int) points[i][1], 0, false);
                    for (MouseMotionListener listener : panel.getMouseMotionListeners()) {
                        listener.mouseDragged(drag);
                    }
                }
                game.setState(DrawingCaptureIntegrationTest.playerAt(500, 300));
                DrawingCaptureIntegrationTest.paintFrame(panel);
                DrawingCaptureIntegrationTest.mouse(panel, false,
                        (int) points[points.length - 1][0],
                        (int) points[points.length - 1][1], 100);
                game.setState(DrawingCaptureIntegrationTest.playerAt(900, 500));
                DrawingCaptureIntegrationTest.paintFrame(panel);
            });
            assertTrue(enqueued.await(5, TimeUnit.SECONDS));
            assertEquals("starburst", received.get().getSpellId());
            assertEquals(aim[0] + 252, received.get().getTargetWorldX());
            assertEquals(aim[1] + 52, received.get().getTargetWorldY());
            assertTrue(model.getState().getMeteorShowers().isEmpty());
            casting.getController().tick();
            assertEquals(1, model.getState().getMeteorShowers().size());
            assertEquals(received.get().getTargetWorldX(),
                    model.getState().getMeteorShowers().get(0).getCenterX());
            assertEquals(240, model.getState().getMeteorShowers().get(0).getRadius());
            assertEquals(0, model.getState().getMeteorShowers().get(0).getAgeTicks());
            assertTrue(model.getState().getProjectiles().isEmpty());
            assertTrue(model.drainPaths().isEmpty());
            assertTrue(model.drainMeteorImpacts().isEmpty());
            assertEquals("Cast Meteor Shower.", model.getState().getStatusMessage());
        } finally {
            SwingUtilities.invokeAndWait(() -> {
                if (feature[0] != null) {
                    feature[0].close();
                }
            });
            if (previous == null) {
                System.clearProperty(property);
            } else {
                System.setProperty(property, previous);
            }
        }
    }

    private static double[][] star() throws Exception {
        try (InputStreamReader reader = new InputStreamReader(
                RecognizedMeteorShowerIntegrationTest.class.getResourceAsStream(
                        "/recognition/vector-fixtures.json"), StandardCharsets.UTF_8)) {
            JsonObject fixture = JsonParser.parseReader(reader).getAsJsonObject()
                    .getAsJsonArray("fixtures").get(2).getAsJsonObject();
            assertEquals("star", fixture.get("source_class").getAsString());
            double[][] points = new Gson().fromJson(fixture.get("strokes"), double[][][].class)[0];
            double[] center = boundsCenter(points);
            double angle = Math.toRadians(fixture.get("render_angle_degrees").getAsDouble());
            for (double[] point : points) {
                double x = point[0] - center[0];
                double y = point[1] - center[1];
                point[0] = Math.round(256 + x * Math.cos(angle) - y * Math.sin(angle));
                point[1] = Math.round(256 + x * Math.sin(angle) + y * Math.cos(angle));
            }
            return points;
        }
    }

    private static double[] boundsCenter(double[][] points) {
        double minX = Double.POSITIVE_INFINITY;
        double minY = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY;
        double maxY = Double.NEGATIVE_INFINITY;
        for (double[] point : points) {
            minX = Math.min(minX, point[0]);
            minY = Math.min(minY, point[1]);
            maxX = Math.max(maxX, point[0]);
            maxY = Math.max(maxY, point[1]);
        }
        return new double[] {(minX + maxX) / 2, (minY + maxY) / 2};
    }
}
