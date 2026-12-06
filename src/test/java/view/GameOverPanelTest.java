package view;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import interface_adapter.game_over.GameOverController;
import interface_adapter.game_over.RunCardViewModel;
import interface_adapter.game_over.RunResultsState;
import interface_adapter.game_over.RunResultsViewModel;
import interface_adapter.game_over.SaveRunCardPresenter;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import use_case.save_run_card.SaveRunCardInputData;
import use_case.save_run_card.SaveRunCardOutputData;

/** Checks the death screen's buttons, save flow, status line and preview on Swing's thread. */
class GameOverPanelTest {
    private static final int WIDTH = 960;
    private static final int HEIGHT = 640;
    private static final byte[] ARENA_PICTURE = {(byte) 0xFF, (byte) 0xD8, 42};

    private final RunResultsViewModel results = new RunResultsViewModel();
    private final RunCardViewModel card = new RunCardViewModel();
    private final SaveRunCardPresenter presenter = new SaveRunCardPresenter(card);
    private final List<SaveRunCardInputData> saves = new ArrayList<>();
    private final List<String> calls = new ArrayList<>();
    private final List<Runnable> queuedWork = new ArrayList<>();
    private String chosenDestination = "/cards/dungeon-run.png";
    private int captures;
    private Runnable saveOutcome = () -> {};
    private GameOverPanel lastPanel;

    @Test
    void cancellingTheSaveDialogSendsNothing() throws Exception {
        chosenDestination = null;
        onSwing(() -> {
            GameOverPanel panel = panel(work -> work.run());

            panel.clickSave();

            assertTrue(saves.isEmpty());
            assertEquals(0, captures, "no picture is taken for a cancelled save");
            assertTrue(panel.isSaveEnabled());
        });
    }

    @Test
    void choosingDestinationSavesTheCardWithTheArenaPicture() throws Exception {
        onSwing(() -> panel(work -> work.run()).clickSave());

        assertEquals(1, saves.size());
        assertEquals("/cards/dungeon-run.png", saves.get(0).getDestination());
        assertArrayEquals(ARENA_PICTURE, saves.get(0).getBackgroundJpeg());
    }

    @Test
    void retriesUseTheSamePictureTakenTheFirstTime() throws Exception {
        onSwing(() -> {
            GameOverPanel panel = panel(work -> work.run());
            panel.clickSave();
        });
        onSwing(() -> lastPanel.clickSave());

        assertEquals(2, saves.size());
        assertEquals(1, captures);
    }

    @Test
    void saveIsDisabledUntilTheBackgroundSaveFinishes() throws Exception {
        saveOutcome = () -> presenter.prepareFailView("The run card could not be generated.");
        onSwing(() -> {
            GameOverPanel panel = panel(work -> queuedWork.add(work));
            panel.clickSave();

            assertFalse(panel.isSaveEnabled());
            panel.clickSave();
        });
        assertEquals(1, queuedWork.size(), "a second click while saving starts nothing");

        // The worker thread runs the save; the outcome reaches the panel on Swing's thread.
        queuedWork.get(0).run();
        onSwing(() -> {
            assertTrue(lastPanel.isSaveEnabled(), "a failed save can be retried");
            assertEquals("The run card could not be generated.", lastPanel.getStatusText());
        });
    }

    @Test
    void successShowsWhereTheCardWentAndItsPreview() throws Exception {
        byte[] png = tinyPng();
        saveOutcome = () -> {
            presenter.prepareGeneratingView();
            presenter.prepareSuccessView(new SaveRunCardOutputData(chosenDestination, png));
        };
        onSwing(() -> panel(work -> work.run()).clickSave());

        onSwing(() -> {
            assertTrue(lastPanel.isPreviewShowing());
            assertEquals("Run card saved to /cards/dungeon-run.png", lastPanel.getStatusText());
            assertTrue(lastPanel.isSaveEnabled());
        });
    }

    @Test
    void quitButtonQuitsTheGame() throws Exception {
        onSwing(() -> panel(work -> work.run()).clickQuit());

        assertEquals(List.of("quit"), calls);
        assertTrue(saves.isEmpty());
    }

    @Test
    void dimsTheArenaAndShowsTheResults() throws Exception {
        results.setState(new RunResultsState("770", "27", "3m 42s", "5"));
        onSwing(() -> {
            GameOverPanel panel = panel(work -> work.run());
            panel.setSize(WIDTH, HEIGHT);
            panel.doLayout();
            BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
            Graphics2D g2 = image.createGraphics();
            try {
                g2.setColor(Color.WHITE);
                g2.fillRect(0, 0, WIDTH, HEIGHT);
                panel.paint(g2);
            } finally {
                g2.dispose();
            }

            assertNotEquals(Color.WHITE.getRGB(), image.getRGB(2, 2), "the arena is dimmed");
            assertTrue(contains(image, MenuButton.GOLD.getRGB()), "gold result values");
        });
    }

    private GameOverPanel panel(Executor worker) {
        GameOverController controller = new GameOverController(input -> {
            saves.add(input);
            saveOutcome.run();
        }, () -> calls.add("quit"));
        lastPanel = new GameOverPanel(controller, results, card, parent -> chosenDestination,
                () -> {
                    captures++;
                    return ARENA_PICTURE.clone();
                }, worker);
        return lastPanel;
    }

    /** Runs the checks on Swing's thread, then lets any work they queued there finish. */
    private static void onSwing(Runnable checks) throws Exception {
        SwingUtilities.invokeAndWait(checks);
        SwingUtilities.invokeAndWait(() -> {});
    }

    private static byte[] tinyPng() {
        BufferedImage image = new BufferedImage(12, 6, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try {
            ImageIO.write(image, "png", bytes);
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
        return bytes.toByteArray();
    }

    private static boolean contains(BufferedImage image, int rgb) {
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                if (image.getRGB(x, y) == rgb) {
                    return true;
                }
            }
        }
        return false;
    }
}
