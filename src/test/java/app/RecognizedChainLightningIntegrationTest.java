package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import entity.CrystalBurstSpell;
import entity.Enemy;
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
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import view.GamePanel;

/** Sends the frozen zigzag fixture through real capture, native recognition and dispatch. */
class RecognizedChainLightningIntegrationTest {
    @Test
    void zigzagQueuesOnceWithFrozenWorldAimAndDamagesOnlyWhenTickProcessesIt() throws Exception {
        final double[][] trace = zigzag();
        final double[] aim = boundsCentre(trace);
        final Enemy target = new Enemy(aim[0] + 195, aim[1] + 67, 10, 10, 0, 10);
        final EnemyWave wave = new EnemyWave();
        wave.startNextWave(List.of(target));
        final CastSpellViewModel model = new CastSpellViewModel();
        final CastSpellConfiguration casting = Main.createCastConfiguration(
                new Player(195, 67, 10, 4), wave, ChainLightningWiringTest.terrain(), model,
                Main.createProjectileConfiguration(new FireballSpell(), new CrystalBurstSpell()));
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
                panel.followPlayer();
                DrawingCaptureIntegrationTest.paintFrame(panel);
                feature[0] = DrawingFeature.installRecognition(panel, new MouseAdapter() {},
                        casting.getAvailableSpellIds(), (id, x, y) -> {
                            assertEquals("chain_lightning", id);
                            assertEquals(aim[0] + 200, x);
                            assertEquals(aim[1] + 72, y);
                            casting.getController().queueCast(id, x, y);
                            enqueued.countDown();
                        }).orElseThrow();
                DrawingCaptureIntegrationTest.mouse(panel, true,
                        (int) trace[0][0], (int) trace[0][1], 2);
                for (int i = 1; i < trace.length; i++) {
                    MouseEvent drag = new MouseEvent(panel, MouseEvent.MOUSE_DRAGGED,
                            i + 2, MouseEvent.BUTTON1_DOWN_MASK, (int) trace[i][0],
                            (int) trace[i][1], 0, false);
                    for (MouseMotionListener listener : panel.getMouseMotionListeners()) {
                        listener.mouseDragged(drag);
                    }
                }
                assertEquals(1, enqueued.getCount());
                final double[] lastPoint = trace[trace.length - 1];
                DrawingCaptureIntegrationTest.mouse(panel, false,
                        (int) lastPoint[0], (int) lastPoint[1], trace.length + 2L);
                game.setState(DrawingCaptureIntegrationTest.playerAt(500, 300));
                DrawingCaptureIntegrationTest.paintFrame(panel);
            });
            assertTrue(enqueued.await(5, TimeUnit.SECONDS));
            assertEquals(10, target.getHealth());
            casting.getController().tick();
            assertEquals(8, target.getHealth());
            assertEquals(1, model.drainPaths().size());
            assertTrue(model.getState().getProjectiles().isEmpty());
            assertEquals("Cast Chain Lightning.", model.getState().getStatusMessage());
            casting.getController().tick();
            assertEquals(8, target.getHealth());
            assertTrue(model.drainPaths().isEmpty());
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

    private static double[][] zigzag() throws Exception {
        try (InputStreamReader reader = new InputStreamReader(
                RecognizedChainLightningIntegrationTest.class.getResourceAsStream(
                        "/recognition/vector-fixtures.json"), StandardCharsets.UTF_8)) {
            JsonObject fixture = JsonParser.parseReader(reader).getAsJsonObject()
                    .getAsJsonArray("fixtures").get(0).getAsJsonObject();
            assertEquals("zigzag", fixture.get("source_class").getAsString());
            double[][] points = new Gson().fromJson(fixture.get("strokes"), double[][][].class)[0];
            double angle = Math.toRadians(fixture.get("render_angle_degrees").getAsDouble());
            for (double[] point : points) {
                double x = point[0] - 128;
                double y = point[1] - 60;
                point[0] = Math.round(48 + (x * Math.cos(angle) - y * Math.sin(angle)) * .18);
                point[1] = Math.round(36 + (x * Math.sin(angle) + y * Math.cos(angle)) * .18);
            }
            return points;
        }
    }

    private static double[] boundsCentre(double[][] points) {
        double minX = Double.POSITIVE_INFINITY;
        double minY = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY;
        double maxY = Double.NEGATIVE_INFINITY;
        for (double[] point : points) {
            minX = Math.min(minX, point[0]);
            maxX = Math.max(maxX, point[0]);
            minY = Math.min(minY, point[1]);
            maxY = Math.max(maxY, point[1]);
        }
        return new double[] {(minX + maxX) / 2, (minY + maxY) / 2};
    }
}
