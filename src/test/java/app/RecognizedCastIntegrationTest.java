package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import data_access.InMemoryCastSpellDataAccessObject;
import entity.EnemyWave;
import entity.FireballSpell;
import entity.Player;
import interface_adapter.cast_spell.CastSpellController;
import interface_adapter.cast_spell.CastSpellPresenter;
import interface_adapter.cast_spell.CastSpellViewModel;
import interface_adapter.game.GameViewModel;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionListener;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import use_case.cast_spell.CastSpellInputData;
import use_case.cast_spell.CastSpellInteractor;
import use_case.cast_spell.TerminalImpactBehavior;
import use_case.cast_spell.UpdateProjectilesInteractor;
import view.GamePanel;

/** Plays two gestures through production Swing input, native recognition and the cast queue. */
class RecognizedCastIntegrationTest {
    @Test
    void circleQueuesOneFireballAfterRejectedTap() throws Exception {
        final BlockingQueue<CastSpellInputData> requests = new LinkedBlockingQueue<>();
        final FireballSpell fireball = new FireballSpell();
        final CastSpellViewModel castModel = new CastSpellViewModel();
        final CastSpellPresenter output = new CastSpellPresenter(castModel);
        final InMemoryCastSpellDataAccessObject storage = new InMemoryCastSpellDataAccessObject(
                new Player(8, 8, 16, 4), new EnemyWave());
        final CastSpellInteractor launch = new CastSpellInteractor(storage, output,
                Map.of(fireball.getId(), fireball), 8, 24, 16);
        final CastSpellController casts = new CastSpellController(request -> {
            requests.add(request);
            launch.execute(request);
        }, new UpdateProjectilesInteractor(storage, output, 960, 640,
                Map.of(fireball.getId(), new TerminalImpactBehavior())));
        final CountDownLatch enqueued = new CountDownLatch(1);
        final DrawingFeature[] feature = new DrawingFeature[1];
        try {
            SwingUtilities.invokeAndWait(() -> {
                GameViewModel game = new GameViewModel(
                        DrawingCaptureIntegrationTest.playerAt(4, 4));
                final GamePanel panel = DrawingCaptureIntegrationTest.panel(game);
                panel.followPlayer();
                DrawingCaptureIntegrationTest.paintFrame(panel);
                feature[0] = DrawingFeature.installRecognition(panel, new MouseAdapter() {},
                        Set.of("fireball"), (id, x, y) -> {
                            casts.queueCast(id, x, y);
                            enqueued.countDown();
                        }).orElseThrow();
                DrawingCaptureIntegrationTest.shift(panel, true, 1);
                DrawingCaptureIntegrationTest.mouse(panel, true, 4, 4, 2);
                DrawingCaptureIntegrationTest.shift(panel, false, 3);
                DrawingCaptureIntegrationTest.shift(panel, true, 4);
                DrawingCaptureIntegrationTest.mouse(panel, true, 72, 36, 5);
                for (int i = 1; i <= 48; i++) {
                    final double angle = 2 * Math.PI * i / 48;
                    final int x = 48 + (int) Math.round(24 * Math.cos(angle));
                    final int y = 36 + (int) Math.round(24 * Math.sin(angle));
                    final MouseEvent drag = new MouseEvent(panel, MouseEvent.MOUSE_DRAGGED,
                            5 + i, MouseEvent.BUTTON1_DOWN_MASK, x, y, 0, false);
                    for (MouseMotionListener input : panel.getMouseMotionListeners()) {
                        input.mouseDragged(drag);
                    }
                }
                // Move the displayed camera during the gesture, then publish an unpainted tick.
                game.setState(DrawingCaptureIntegrationTest.playerAt(240, 100));
                DrawingCaptureIntegrationTest.paintFrame(panel);
                game.setState(DrawingCaptureIntegrationTest.playerAt(340, 200));
                DrawingCaptureIntegrationTest.shift(panel, false, 60);
                DrawingCaptureIntegrationTest.paintFrame(panel);
            });
            assertTrue(enqueued.await(5, TimeUnit.SECONDS));
            assertTrue(requests.isEmpty());
            casts.tick();
            casts.tick();
            assertEquals(1, requests.size());
            assertEquals(1, storage.getProjectiles().size());
            assertEquals("Cast Fireball.", castModel.getState().getStatusMessage());
            final CastSpellInputData cast = requests.remove();
            assertEquals("fireball", cast.getSpellId());
            assertEquals(248, cast.getTargetWorldX());
            assertEquals(108, cast.getTargetWorldY());
        } finally {
            SwingUtilities.invokeAndWait(() -> {
                if (feature[0] != null) {
                    feature[0].close();
                }
            });
        }
    }
}
