package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import interface_adapter.cast_spell.CastSpellViewModel;
import interface_adapter.enemy_wave.EnemyWaveViewModel;
import interface_adapter.game.GameState;
import interface_adapter.game.GameViewModel;
import interface_adapter.game.PlayerAnimation;
import interface_adapter.map.MapViewModel;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.image.BufferedImage;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import use_case.prepare_spell.CapturedDrawing;
import view.ArrowSprite;
import view.EnemyHealthBar;
import view.EnemyWaveLayer;
import view.GamePanel;
import view.HealEffectSprite;
import view.MapLayer;
import view.MapRenderer;
import view.PlayerHealthHud;
import view.PlayerSprite;
import view.ProjectileLayer;
import view.SlimeSprite;

/** Checks the drawing behavior at this layer. */
class DrawingCaptureIntegrationTest {
    @Test
    void productionPanelRoutesGesturesToOneWorkerWithSurfacePixelsAndFixedAim()
            throws Exception {
        final BlockingQueue<CapturedDrawing> completed = new LinkedBlockingQueue<>();
        final AtomicBoolean onEventThread = new AtomicBoolean(true);
        final DrawingFeature[] feature = new DrawingFeature[1];
        try {
            SwingUtilities.invokeAndWait(() -> {
                final GamePanel panel = panel();
                feature[0] = new DrawingFeature(panel, result -> {
                    onEventThread.set(SwingUtilities.isEventDispatchThread());
                    completed.add(result);
                });
                shift(panel, true, 10);
                mouse(panel, true, 20, 16, 11);
                mouse(panel, false, 40, 16, 12);
                mouse(panel, true, 54, 48, 13);
                mouse(panel, false, 62, 48, 14);
                assertEquals(0, completed.size());
                shift(panel, false, 15);
                shift(panel, false, 16);
                shift(panel, true, 20);
                mouse(panel, true, 30, 32, 21);
                shift(panel, false, 22);
            });
            final CapturedDrawing first = completed.poll(5, TimeUnit.SECONDS);
            final CapturedDrawing second = completed.poll(5, TimeUnit.SECONDS);
            assertNotNull(first);
            assertNotNull(second);
            assertFalse(onEventThread.get());
            assertEquals(first.submission().sessionId(), second.submission().sessionId());
            assertEquals(1, first.submission().id());
            assertEquals(2, second.submission().id());
            assertEquals(2, first.submission().strokes().size());
            assertEquals(41, first.submission().aim().horizontal());
            assertEquals(32, first.submission().aim().vertical());
            assertEquals(96, first.cleanImage().width());
            assertEquals(72, first.cleanImage().height());
            final byte[] gray = first.cleanImage().grayscale();
            assertNotEquals(0, gray[16 * 96 + 30]);
            assertEquals(0, gray[32 * 96 + 48]);
        } finally {
            SwingUtilities.invokeAndWait(() -> {
                if (feature[0] != null) {
                    feature[0].close();
                }
            });
        }
    }

    static GamePanel panel() {
        return panel(new GameViewModel(playerAt(4, 4)));
    }

    static GamePanel panel(GameViewModel game) {
        final MapLayer map = new MapLayer(new MapViewModel(), new MapRenderer(path -> null));
        final GamePanel panel = new GamePanel(game, PlayerSprite.wizard(), map,
                new EnemyWaveLayer(new EnemyWaveViewModel(), Map.of("slime", new SlimeSprite()),
                        new EnemyHealthBar(), new ArrowSprite()),
                new ProjectileLayer(new CastSpellViewModel(), Map.of()), new PlayerHealthHud(),
                new HealEffectSprite(), 96, 72);
        panel.setSize(96, 72);
        paintFrame(panel);
        return panel;
    }

    static GameState playerAt(int x, int y) {
        return new GameState(x, y, 16, PlayerAnimation.IDLE, false, 0, 10, 10);
    }

    static void paintFrame(GamePanel panel) {
        BufferedImage image = new BufferedImage(panel.getWidth(), panel.getHeight(),
                BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        try {
            panel.paint(graphics);
        } finally {
            graphics.dispose();
        }
    }

    static void shift(GamePanel panel, boolean held, long time) {
        final int id = held ? KeyEvent.KEY_PRESSED : KeyEvent.KEY_RELEASED;
        final KeyEvent event = new KeyEvent(panel, id, time, 0, KeyEvent.VK_SHIFT,
                KeyEvent.CHAR_UNDEFINED, KeyEvent.KEY_LOCATION_LEFT);
        for (KeyListener keys : panel.getKeyListeners()) {
            if (held) {
                keys.keyPressed(event);
            } else {
                keys.keyReleased(event);
            }
        }
    }

    static void mouse(GamePanel panel, boolean held, int x, int y, long time) {
        final int id = held ? MouseEvent.MOUSE_PRESSED : MouseEvent.MOUSE_RELEASED;
        final MouseEvent event = new MouseEvent(panel, id, time, 0, x, y, 1, false,
                MouseEvent.BUTTON1);
        for (MouseListener listener : panel.getMouseListeners()) {
            if (held) {
                listener.mousePressed(event);
            } else {
                listener.mouseReleased(event);
            }
        }
    }
}
