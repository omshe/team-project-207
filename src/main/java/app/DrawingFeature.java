package app;

import data_access.InMemoryDrawingDataAccessObject;
import data_access.recognition.OnnxSpellRecognizer;
import interface_adapter.camera.CameraViewport;
import interface_adapter.drawing.DrawingController;
import interface_adapter.drawing.DrawingController.Surface;
import interface_adapter.drawing.DrawingImageHandoffAdapter;
import interface_adapter.drawing.DrawingPresenter;
import interface_adapter.drawing.DrawingViewModel;
import interface_adapter.drawing.RecognitionPresenter;
import interface_adapter.sound.RecognitionSoundPresenter;
import interface_adapter.sound.SoundViewModel;
import java.awt.GraphicsConfiguration;
import java.awt.Window;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.HierarchyEvent;
import java.awt.event.HierarchyListener;
import java.awt.event.MouseListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.AffineTransform;
import java.beans.PropertyChangeListener;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import use_case.prepare_spell.CapturedDrawing;
import use_case.prepare_spell.DrawingCaptureInteractor;
import use_case.prepare_spell.DrawingSubmission;
import use_case.prepare_spell.RecognitionInteractor;
import view.CleanDrawingRasterizer;
import view.DrawingInput;
import view.DrawingLayer;
import view.GamePanel;

/** Assembles one drawing session and owns its Swing bindings and delivery worker. */
final class DrawingFeature {
    private static final int PREVIEW_INTERVAL_MILLIS = 16;
    private static final String GRAPHICS_CONFIGURATION = "graphicsConfiguration";

    private final GamePanel panel;
    private final DrawingViewModel model = new DrawingViewModel();
    private final InMemoryDrawingDataAccessObject queue = new InMemoryDrawingDataAccessObject();
    private final DrawingImageHandoffAdapter image =
            new DrawingImageHandoffAdapter(new CleanDrawingRasterizer());
    private final DrawingPresenter presenter = new DrawingPresenter(model, () -> System.nanoTime());
    private final Runnable initializeWorker;
    private final Runnable releaseWorker;
    private final DrawingController controller = new DrawingController(
            new DrawingCaptureInteractor(presenter, queue));
    private final DrawingInput input;
    private final Timer preview;
    private final CapturedDrawing.Consumer consumer;
    private final Thread worker;
    private final PropertyChangeListener repaintListener = event -> panelRepaint();
    private final PropertyChangeListener scaleListener = event -> refresh();
    private final ComponentAdapter componentListener = new ComponentAdapter() {
        @Override
        public void componentResized(ComponentEvent event) {
            refresh();
        }

        @Override
        public void componentHidden(ComponentEvent event) {
            interruptCapture();
        }
    };
    private final HierarchyListener hierarchyListener = event -> {
        final long visibility = HierarchyEvent.SHOWING_CHANGED
                | HierarchyEvent.DISPLAYABILITY_CHANGED;
        if ((event.getChangeFlags() & visibility) != 0 && !event.getComponent().isShowing()) {
            interruptCapture();
        }
    };
    private final WindowAdapter windowListener = new WindowAdapter() {
        @Override
        public void windowDeactivated(WindowEvent event) {
            interruptCapture();
        }

        @Override
        public void windowLostFocus(WindowEvent event) {
            interruptCapture();
        }

        @Override
        public void windowClosed(WindowEvent event) {
            close();
        }
    };
    private Window window;
    private volatile boolean closed;

    DrawingFeature(GamePanel panel, CapturedDrawing.Consumer consumer) {
        this(panel, ignored -> consumer, () -> {}, () -> {});
    }

    DrawingFeature(GamePanel panel, Function<DrawingPresenter, CapturedDrawing.Consumer> factory,
                   Runnable initializeWorker, Runnable releaseWorker) {
        this.initializeWorker = Objects.requireNonNull(initializeWorker);
        this.releaseWorker = Objects.requireNonNull(releaseWorker);
        this.panel = Objects.requireNonNull(panel);
        this.consumer = Objects.requireNonNull(factory.apply(presenter));
        input = new DrawingInput(controller, () -> displayedSurface(),
                () -> model.state().penDown());
        preview = new Timer(PREVIEW_INTERVAL_MILLIS, event -> refresh());
        worker = new Thread(() -> deliver(), "drawing-delivery");
        worker.setDaemon(true);

        panel.setDrawingLayer(new DrawingLayer(model, () -> System.nanoTime()));
        model.addListener(repaintListener);
        panel.addKeyListener(input.keys());
        panel.addFocusListener(input.focus());
        panel.addMouseListener(input);
        panel.addMouseMotionListener(input);
        panel.addComponentListener(componentListener);
        panel.addHierarchyListener(hierarchyListener);
        panel.addPropertyChangeListener(GRAPHICS_CONFIGURATION, scaleListener);
        preview.start();
        worker.start();
    }

    /**
     * Installs recognition whose fizzles make no sound, such as in tests of the casting.
     *
     * @param panel the game surface that drawings are captured on
     * @param developmentInput the mouse casting input installed instead in development casting mode
     * @param spells identifiers of the spells a recognized drawing may cast
     * @param casts where accepted casts are queued for the next game tick
     * @return the installed feature, or empty in development casting mode, where {@code
     *     developmentInput} is installed instead
     */
    static Optional<DrawingFeature> installRecognition(GamePanel panel,
            MouseListener developmentInput, Set<String> spells,
            RecognitionPresenter.CastQueue casts) {
        return installRecognition(panel, developmentInput, spells, casts, new SoundViewModel());
    }

    /**
     * Installs recognition like the overload above; a drawing that does not become a spell
     * also announces the fizzle on {@code sounds}.
     *
     * @param panel the game surface that drawings are captured on
     * @param developmentInput the mouse casting input installed instead in development casting mode
     * @param spells identifiers of the spells a recognized drawing may cast
     * @param casts where accepted casts are queued for the next game tick
     * @param sounds where a fizzled drawing's sound cue is announced
     * @return the installed feature, or empty in development casting mode, where {@code
     *     developmentInput} is installed instead
     */
    static Optional<DrawingFeature> installRecognition(GamePanel panel,
            MouseListener developmentInput, Set<String> spells,
            RecognitionPresenter.CastQueue casts, SoundViewModel sounds) {
        if (Boolean.getBoolean("spellbound.developmentCasting")) {
            panel.addMouseListener(developmentInput);
            return Optional.empty();
        }
        final OnnxSpellRecognizer recognizer = new OnnxSpellRecognizer();
        final DrawingFeature feature = new DrawingFeature(panel,
                display -> new RecognitionInteractor(recognizer, spells,
                        new RecognitionSoundPresenter(new RecognitionPresenter(display,
                                SwingUtilities::invokeLater, casts), sounds)),
                recognizer::warmUp, recognizer::close);
        return Optional.of(feature);
    }

    void watchWindow(Window gameWindow) {
        window = gameWindow;
        window.addWindowListener(windowListener);
        window.addWindowFocusListener(windowListener);
    }

    void close() {
        if (closed) {
            return;
        }
        closed = true;
        presenter.closeSession();
        preview.stop();
        queue.close();
        worker.interrupt();
        input.interruptCapture();
        panel.removeKeyListener(input.keys());
        panel.removeFocusListener(input.focus());
        panel.removeMouseListener(input);
        panel.removeMouseMotionListener(input);
        panel.removeComponentListener(componentListener);
        panel.removeHierarchyListener(hierarchyListener);
        panel.removePropertyChangeListener(GRAPHICS_CONFIGURATION, scaleListener);
        model.removeListener(repaintListener);
        if (window != null) {
            window.removeWindowListener(windowListener);
            window.removeWindowFocusListener(windowListener);
        }
        panel.setDrawingLayer(null);
    }

    private void panelRepaint() {
        panel.repaint();
    }

    private void refresh() {
        input.refresh();
    }

    private void interruptCapture() {
        input.interruptCapture();
    }

    private Surface displayedSurface() {
        final CameraViewport viewport = panel.getDisplayedViewport();
        if (viewport == null) {
            return null;
        }
        final GraphicsConfiguration config = panel.getGraphicsConfiguration();
        AffineTransform transform = new AffineTransform();
        if (config != null) {
            transform = config.getDefaultTransform();
        }
        return new Surface(viewport.getWidth(), viewport.getHeight(), transform.getScaleX(),
                transform.getScaleY(), viewport.getOriginX(), viewport.getOriginY(), 1, 1);
    }

    /** Tries startup work on the owner thread; real submissions retain normal failure handling. */
    private void warmUp() {
        if (closed) {
            return;
        }
        try {
            initializeWorker.run();
        } catch (RuntimeException unavailable) {
            // Best effort: a real submission can retry lazy loading and report its own outcome.
        }
    }

    private void deliver() {
        try {
            warmUp();
            DrawingSubmission next = queue.take();
            while (next != null) {
                deliver(next);
                next = queue.take();
            }
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        } finally {
            releaseWorker.run();
        }
    }

    private void deliver(DrawingSubmission submission) {
        if (closed) {
            return;
        }
        try {
            final CapturedDrawing result = image.prepare(submission);
            if (!closed) {
                consumer.accept(result);
            }
        } catch (RuntimeException failure) {
            SwingUtilities.invokeLater(() -> {
                if (!closed) {
                    controller.deliveryFailed(submission.id());
                }
            });
        }
    }
}
