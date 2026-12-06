package use_case.save_run_card;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.RunSummary;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Checks Save Run Card's main scenario and every extension with a fake renderer, an in-memory
 * writer and a recording presenter: no network, no files and no Swing.
 */
class SaveRunCardInteractorTest {
    private static final byte[] BACKGROUND = {1, 2, 3};
    private static final byte[] CARD = {9, 8, 7};

    private RunSummary finishedRun = new RunSummary(27, 5, Duration.ofSeconds(222));
    private final FakeRenderer renderer = new FakeRenderer();
    private final FakeWriter writer = new FakeWriter();
    private final RecordingPresenter presenter = new RecordingPresenter();
    private final SaveRunCardInteractor interactor = new SaveRunCardInteractor(
            () -> finishedRun, renderer, writer, presenter);

    @Test
    void rendersTheFinishedRunOnceAndSavesItWhereThePlayerChose() {
        interactor.execute(new SaveRunCardInputData("/cards/dungeon-run.png", BACKGROUND));

        assertEquals(1, renderer.calls);
        assertSame(finishedRun, renderer.lastSummary);
        assertArrayEquals(BACKGROUND, renderer.lastBackground);
        assertEquals(List.of("/cards/dungeon-run.png"), writer.destinations);
        assertArrayEquals(CARD, writer.lastPng);
        assertEquals(List.of("generating", "saving", "success"), presenter.events);
        assertEquals("/cards/dungeon-run.png", presenter.saved.getDestination());
        assertArrayEquals(CARD, presenter.saved.getPng());
    }

    @Test
    void renderFailureSavesNothingAndRetryRendersTheSameRun() {
        renderer.failure = new RunCardException("The image service is busy right now.");
        interactor.execute(new SaveRunCardInputData("a.png", BACKGROUND));

        assertEquals(List.of("generating", "fail"), presenter.events);
        assertTrue(presenter.failMessage.contains("could not be generated"));
        assertTrue(presenter.failMessage.contains("The image service is busy right now."));
        assertTrue(writer.destinations.isEmpty());

        renderer.failure = null;
        interactor.execute(new SaveRunCardInputData("a.png", BACKGROUND));

        assertEquals(2, renderer.calls);
        assertSame(finishedRun, renderer.lastSummary);
        assertArrayEquals(BACKGROUND, renderer.lastBackground);
        assertEquals(List.of("a.png"), writer.destinations);
    }

    @Test
    void writeFailureKeepsTheCardSoAnotherDestinationNeedsNoNewRender() {
        writer.failure = new RunCardException("The folder /gone does not exist.");
        interactor.execute(new SaveRunCardInputData("/gone/a.png", BACKGROUND));

        assertTrue(presenter.failMessage.contains("could not be saved"));
        assertTrue(presenter.failMessage.contains("Choose another location"));
        assertEquals("fail", presenter.events.get(presenter.events.size() - 1));

        writer.failure = null;
        presenter.events.clear();
        interactor.execute(new SaveRunCardInputData("/ok/b.png", BACKGROUND));

        assertEquals(1, renderer.calls, "the card already generated is reused");
        assertEquals(List.of("saving", "success"), presenter.events);
        assertEquals(List.of("/ok/b.png"), writer.destinations);
        assertArrayEquals(CARD, writer.lastPng);
    }

    @Test
    void savingAgainReusesTheCardForTheSameRun() {
        interactor.execute(new SaveRunCardInputData("a.png", BACKGROUND));
        interactor.execute(new SaveRunCardInputData("b.png", BACKGROUND));

        assertEquals(1, renderer.calls);
        assertEquals(List.of("a.png", "b.png"), writer.destinations);
    }

    @Test
    void differentRunGetsNewCard() {
        interactor.execute(new SaveRunCardInputData("a.png", BACKGROUND));
        finishedRun = new RunSummary(1, 0, Duration.ofSeconds(4));

        interactor.execute(new SaveRunCardInputData("b.png", BACKGROUND));

        assertEquals(2, renderer.calls);
        assertSame(finishedRun, renderer.lastSummary);
    }

    @Test
    void requestDuringAnotherSaveIsIgnored() {
        renderer.duringRender = () -> interactor.execute(
                new SaveRunCardInputData("second.png", BACKGROUND));

        interactor.execute(new SaveRunCardInputData("first.png", BACKGROUND));

        assertEquals(1, renderer.calls);
        assertEquals(List.of("first.png"), writer.destinations);
        assertEquals(List.of("generating", "saving", "success"), presenter.events);
    }

    @Test
    void failedSaveDoesNotBlockTheNextOne() {
        renderer.failure = new RunCardException("The image service could not be reached.");
        interactor.execute(new SaveRunCardInputData("a.png", BACKGROUND));
        renderer.failure = null;

        interactor.execute(new SaveRunCardInputData("a.png", BACKGROUND));

        assertEquals("success", presenter.events.get(presenter.events.size() - 1));
    }

    @Test
    void withoutFinishedRunNothingIsRenderedOrWritten() {
        finishedRun = null;

        interactor.execute(new SaveRunCardInputData("a.png", BACKGROUND));

        assertEquals(List.of("fail"), presenter.events);
        assertEquals(0, renderer.calls);
        assertTrue(writer.destinations.isEmpty());
    }

    @Test
    void inputDataNeedsDestinationAndBackgroundAndCopiesIt() {
        assertThrows(IllegalArgumentException.class,
                () -> new SaveRunCardInputData(" ", BACKGROUND));
        assertThrows(IllegalArgumentException.class,
                () -> new SaveRunCardInputData("a.png", new byte[0]));
        byte[] picture = {5};
        SaveRunCardInputData input = new SaveRunCardInputData("a.png", picture);
        picture[0] = 6;

        assertArrayEquals(new byte[] {5}, input.getBackgroundJpeg());
    }

    /** Returns {@link #CARD}, or fails, and records what it was asked to render. */
    private static final class FakeRenderer implements RunCardRenderer {
        private int calls;
        private RunSummary lastSummary;
        private byte[] lastBackground;
        private RunCardException failure;
        private Runnable duringRender = () -> {};

        @Override
        public byte[] render(RunSummary summary, byte[] backgroundJpeg)
                throws RunCardException {
            calls++;
            lastSummary = summary;
            lastBackground = backgroundJpeg;
            duringRender.run();
            if (failure != null) {
                throw failure;
            }
            return CARD.clone();
        }
    }

    /** Records each destination written to, or fails. */
    private static final class FakeWriter implements RunCardWriter {
        private final List<String> destinations = new ArrayList<>();
        private byte[] lastPng;
        private RunCardException failure;

        @Override
        public void write(byte[] png, String destination) throws RunCardException {
            if (failure != null) {
                throw failure;
            }
            destinations.add(destination);
            lastPng = png;
        }
    }

    /** Records which views were prepared, in order. */
    private static final class RecordingPresenter implements SaveRunCardOutputBoundary {
        private final List<String> events = new ArrayList<>();
        private SaveRunCardOutputData saved;
        private String failMessage;

        @Override
        public void prepareGeneratingView() {
            events.add("generating");
        }

        @Override
        public void prepareSavingView() {
            events.add("saving");
        }

        @Override
        public void prepareSuccessView(SaveRunCardOutputData outputData) {
            events.add("success");
            saved = outputData;
        }

        @Override
        public void prepareFailView(String message) {
            events.add("fail");
            failMessage = message;
        }
    }
}
