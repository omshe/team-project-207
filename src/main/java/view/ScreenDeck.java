package view;

import interface_adapter.screen.Screen;
import interface_adapter.screen.ScreenViewModel;
import java.awt.CardLayout;
import java.awt.Window;
import java.awt.event.WindowEvent;
import java.util.EnumMap;
import java.util.Map;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

/**
 * Shows one registered screen at a time, switching whenever the screen view model's active
 * screen changes, and closes its window when the view model asks. Use it on Swing's thread.
 */
public class ScreenDeck extends JPanel {
    private final CardLayout cards = new CardLayout();
    private final Map<Screen, JComponent> screens = new EnumMap<>(Screen.class);
    private final ScreenViewModel viewModel;

    /**
     * Creates an empty deck that follows the given view model.
     *
     * @param viewModel the active screen and close requests to follow; must not be null
     */
    public ScreenDeck(ScreenViewModel viewModel) {
        this.viewModel = viewModel;
        setLayout(cards);
        viewModel.addPropertyChangeListener(ScreenViewModel.ACTIVE_SCREEN,
                event -> showActiveScreen());
        viewModel.addPropertyChangeListener(ScreenViewModel.CLOSE_REQUESTED,
                event -> closeWindow());
    }

    /**
     * Registers the component that draws a screen. The active screen stays the one showing.
     *
     * @param screen    which screen the component draws; register each screen only once
     * @param component the screen's view; must not be null
     */
    public void addScreen(Screen screen, JComponent component) {
        screens.put(screen, component);
        add(component, screen.name());
        cards.show(this, viewModel.getActiveScreen().name());
    }

    /**
     * Shows the active screen and gives it keyboard focus. Does nothing if that screen was
     * never registered. Call it again after the window becomes visible for focus to take.
     */
    public void showActiveScreen() {
        Screen active = viewModel.getActiveScreen();
        JComponent component = screens.get(active);
        if (component == null) {
            return;
        }
        cards.show(this, active.name());
        component.requestFocusInWindow();
    }

    /** Closes the window as its close button would, so its close operation runs. */
    private void closeWindow() {
        Window window = SwingUtilities.getWindowAncestor(this);
        if (window != null) {
            window.dispatchEvent(new WindowEvent(window, WindowEvent.WINDOW_CLOSING));
        }
    }
}
