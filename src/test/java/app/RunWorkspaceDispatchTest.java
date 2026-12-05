package app;

import static org.junit.jupiter.api.Assertions.assertTrue;

import interface_adapter.screen.Screen;
import interface_adapter.screen.ScreenViewModel;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import view.ScreenDeck;

/** Checks that session snapshots can be requested safely from either lifecycle thread. */
class RunWorkspaceDispatchTest {
    @Test
    void menuSnapshotCanBeCapturedFromTheEventThread() throws Exception {
        RunWorkspace workspace = emptyWorkspace();
        AtomicBoolean empty = new AtomicBoolean();

        SwingUtilities.invokeAndWait(() -> {
            try {
                empty.set(workspace.freeze().isEmpty());
            } catch (Exception error) {
                throw new AssertionError(error);
            }
        });

        assertTrue(empty.get());
    }

    @Test
    void interruptedCallerStillObservesTheCompletedSnapshotAndKeepsInterruptStatus()
            throws Exception {
        RunWorkspace workspace = emptyWorkspace();
        Thread.currentThread().interrupt();
        try {
            assertTrue(workspace.freeze().isEmpty());
            assertTrue(Thread.currentThread().isInterrupted());
        } finally {
            Thread.interrupted();
        }
    }

    private RunWorkspace emptyWorkspace() {
        ScreenViewModel screens = new ScreenViewModel(Screen.MAIN_MENU);
        return new RunWorkspace(() -> null, new RunRestoration(progress -> null),
                run -> null, new ScreenDeck(screens), screens);
    }
}
