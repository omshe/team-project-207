package view;

import interface_adapter.screen.Screen;
import interface_adapter.screen.ScreenViewModel;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Window;
import java.util.EnumMap;
import java.util.Map;
import javax.swing.JComponent;
import javax.swing.JLayeredPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

/**
 * Shows the screen the screen view model says is active, and closes its window when the view
 * model asks. A full screen replaces the others; an overlay screen (such as the pause menu) is
 * drawn on top of the screen it belongs to, which stays visible underneath. Use it on Swing's
 * thread. The view model may change from another thread (for example the game loop ending a
 * run); the deck then switches screens on Swing's thread.
 */
public class ScreenDeck extends JLayeredPane {
    private final CardLayout cards = new CardLayout();
    private final JPanel cardPanel = new JPanel(cards);
    private final Map<Screen, JComponent> screens = new EnumMap<>(Screen.class);
    private final Map<Screen, JComponent> overlays = new EnumMap<>(Screen.class);
    private final Map<Screen, Screen> overlayBases = new EnumMap<>(Screen.class);
    private final ScreenViewModel viewModel;

    /**
     * Creates an empty deck that follows the given view model.
     *
     * @param viewModel the active screen and close requests to follow; must not be null
     */
    public ScreenDeck(ScreenViewModel viewModel) {
        this.viewModel = viewModel;
        add(cardPanel, JLayeredPane.DEFAULT_LAYER);
        viewModel.addPropertyChangeListener(ScreenViewModel.ACTIVE_SCREEN,
                event -> onSwingThread(() -> showActiveScreen()));
        viewModel.addPropertyChangeListener(ScreenViewModel.CLOSE_REQUESTED,
                event -> onSwingThread(() -> closeWindow()));
    }

    /**
     * Registers the component that draws a full screen. The active screen stays the one showing.
     *
     * @param screen    which screen the component draws; replaces any previous full screen
     * @param component the screen's view; must not be null
     */
    public void addScreen(Screen screen, JComponent component) {
        JComponent previous = screens.put(screen, component);
        if (previous != null) {
            cardPanel.remove(previous);
        }
        cardPanel.add(component, screen.name());
        arrange();
        revalidate();
    }

    /**
     * Registers the component that draws an overlay screen. While the overlay is active, its
     * base screen shows underneath it, so the overlay should be at least partly transparent.
     *
     * @param screen    which screen the overlay draws; replaces any previous overlay for it
     * @param base      the full screen shown underneath; should also be registered
     * @param component the overlay's view; must not be null
     */
    public void addOverlay(Screen screen, Screen base, JComponent component) {
        JComponent previous = overlays.put(screen, component);
        if (previous != null) {
            remove(previous);
        }
        overlayBases.put(screen, base);
        add(component, JLayeredPane.PALETTE_LAYER);
        arrange();
        revalidate();
    }

    /**
     * Shows the active screen and gives it keyboard focus. Does nothing if that screen was
     * never registered. Call it again after the window becomes visible for focus to take.
     */
    public void showActiveScreen() {
        Screen active = viewModel.getActiveScreen();
        JComponent component = screens.get(active);
        if (component == null) {
            component = overlays.get(active);
        }
        if (component == null) {
            return;
        }
        arrange();
        component.requestFocusInWindow();
    }

    @Override
    public Dimension getPreferredSize() {
        return cardPanel.getPreferredSize();
    }

    @Override
    public void doLayout() {
        // Every layer fills the deck.
        for (Component child : getComponents()) {
            child.setBounds(0, 0, getWidth(), getHeight());
        }
    }

    /** Shows the active screen's card (or its base's) and only the active overlay. */
    private void arrange() {
        Screen active = viewModel.getActiveScreen();
        Screen card = overlayBases.getOrDefault(active, active);
        cards.show(cardPanel, card.name());
        for (Map.Entry<Screen, JComponent> overlay : overlays.entrySet()) {
            overlay.getValue().setVisible(overlay.getKey() == active);
        }
        repaint();
    }

    private static void onSwingThread(Runnable work) {
        if (SwingUtilities.isEventDispatchThread()) {
            work.run();
        } else {
            SwingUtilities.invokeLater(work);
        }
    }

    /** Disposes the window after an approved close without requesting another exit save. */
    private void closeWindow() {
        Window window = SwingUtilities.getWindowAncestor(this);
        if (window != null) {
            window.dispose();
        }
    }
}
