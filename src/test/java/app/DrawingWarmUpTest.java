package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import use_case.prepare_spell.CapturedDrawing;
import view.GamePanel;

/** Verifies background initialization, early admission, fallback and owner-thread cleanup. */
class DrawingWarmUpTest {
    private static final int WAIT_SECONDS = 5;
    private static final int TEST_SECONDS = 10;

    /**
     * Early drawings wait in FIFO order while Swing remains responsive during initialization.
     *
     * @throws Exception if waiting on the worker or Swing's event thread fails or is interrupted
     */
    @Test
    @Timeout(TEST_SECONDS)
    void warmUpRunsBeforeDeliveryWithoutBlockingSwingOrCreatingDrawings() throws Exception {
        final CountDownLatch started = new CountDownLatch(1);
        final Semaphore proceed = new Semaphore(0);
        final Session session = new Session(() -> {
            started.countDown();
            proceed.acquireUninterruptibly();
        });
        try (session) {
            try {
                assertTrue(started.await(WAIT_SECONDS, TimeUnit.SECONDS));
                assertEquals("drawing-delivery", session.initializationThread.get().getName());
                session.submit(1);
                session.submit(10);
                assertTrue(session.completed.isEmpty());
                assertEquals(1, session.warmUps.get());

                proceed.release();
                final CapturedDrawing first =
                        session.completed.poll(WAIT_SECONDS, TimeUnit.SECONDS);
                final CapturedDrawing second =
                        session.completed.poll(WAIT_SECONDS, TimeUnit.SECONDS);
                assertNotNull(first);
                assertNotNull(second);
                assertEquals(1, first.submission().id());
                assertEquals(2, second.submission().id());
                assertSame(session.initializationThread.get(), session.deliveryThread.get());
                assertFalse(session.initializedOnEventThread);
                assertEquals(1, session.warmUps.get());
                assertTrue(session.completed.isEmpty());
            } finally {
                proceed.release();
            }
        }
        assertSame(session.initializationThread.get(), session.releaseThread.get());
    }

    /**
     * A startup failure does not kill delivery or publish a synthetic drawing.
     *
     * @throws Exception if waiting on the worker or Swing's event thread fails or is interrupted
     */
    @Test
    @Timeout(TEST_SECONDS)
    void failedWarmUpStillDeliversTheFirstRealDrawing() throws Exception {
        final Session session = new Session(() -> {
            throw new IllegalStateException("Temporary initialization failure");
        });
        try (session) {
            session.submit(1);
            final CapturedDrawing result = session.completed.poll(WAIT_SECONDS, TimeUnit.SECONDS);
            assertNotNull(result);
            assertEquals(1, result.submission().id());
            assertEquals(1, session.warmUps.get());
            assertSame(session.initializationThread.get(), session.deliveryThread.get());
            assertTrue(session.completed.isEmpty());
        }
        assertSame(session.initializationThread.get(), session.releaseThread.get());
    }

    /**
     * Closing during native startup returns promptly and defers cleanup to the owner worker.
     *
     * @throws Exception if waiting on the worker or Swing's event thread fails or is interrupted
     */
    @Test
    @Timeout(TEST_SECONDS)
    void closeDuringWarmUpDiscardsWaitingDrawingsAndReleasesOnTheWorker() throws Exception {
        final CountDownLatch started = new CountDownLatch(1);
        final Semaphore proceed = new Semaphore(0);
        final Session session = new Session(() -> {
            started.countDown();
            proceed.acquireUninterruptibly();
        });
        try (session) {
            try {
                assertTrue(started.await(WAIT_SECONDS, TimeUnit.SECONDS));
                session.submit(1);
                session.closeFeature();
                assertEquals(1, session.released.getCount());
                proceed.release();
                assertTrue(session.released.await(WAIT_SECONDS, TimeUnit.SECONDS));
                assertTrue(session.completed.isEmpty());
                assertSame(session.initializationThread.get(), session.releaseThread.get());
            } finally {
                proceed.release();
            }
        }
    }

    /** Owns a production drawing feature with controlled startup and observable delivery. */
    private static final class Session implements AutoCloseable {
        private final BlockingQueue<CapturedDrawing> completed = new LinkedBlockingQueue<>();
        private final AtomicInteger warmUps = new AtomicInteger();
        private final AtomicReference<Thread> initializationThread = new AtomicReference<>();
        private final AtomicReference<Thread> deliveryThread = new AtomicReference<>();
        private final AtomicReference<Thread> releaseThread = new AtomicReference<>();
        private final CountDownLatch released = new CountDownLatch(1);
        private volatile boolean initializedOnEventThread;
        private GamePanel panel;
        private DrawingFeature feature;

        Session(Runnable initialize) throws Exception {
            SwingUtilities.invokeAndWait(() -> {
                panel = DrawingCaptureIntegrationTest.panel();
                feature = new DrawingFeature(panel, ignored -> drawing -> {
                    deliveryThread.set(Thread.currentThread());
                    completed.add(drawing);
                }, () -> {
                    initializationThread.set(Thread.currentThread());
                    initializedOnEventThread = SwingUtilities.isEventDispatchThread();
                    warmUps.incrementAndGet();
                    initialize.run();
                }, () -> {
                    releaseThread.set(Thread.currentThread());
                    released.countDown();
                });
            });
        }

        void submit(long time) throws Exception {
            SwingUtilities.invokeAndWait(() -> {
                DrawingCaptureIntegrationTest.mouse(panel, true, 20, 16, time);
                DrawingCaptureIntegrationTest.mouse(panel, false, 40, 16, time + 1);
            });
        }

        void closeFeature() throws Exception {
            SwingUtilities.invokeAndWait(() -> feature.close());
        }

        /** {@inheritDoc} */
        @Override
        public void close() throws Exception {
            closeFeature();
            assertTrue(released.await(WAIT_SECONDS, TimeUnit.SECONDS));
        }
    }
}
