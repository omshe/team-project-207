package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.io.File;
import org.junit.jupiter.api.Test;

/** Checks how the save dialog's chosen name gets its {@code .png} extension. */
class SwingRunCardDestinationChooserTest {

    @Test
    void addsTheExtensionWhenItIsMissing() {
        File chosen = new File("/cards", "my-run");

        assertEquals(new File("/cards", "my-run.png"),
                SwingRunCardDestinationChooser.withPngExtension(chosen));
    }

    @Test
    void keepsNameAlreadyEndingInPngInAnyCase() {
        File lower = new File("/cards", "run.png");
        File upper = new File("/cards", "RUN.PNG");

        assertSame(lower, SwingRunCardDestinationChooser.withPngExtension(lower));
        assertSame(upper, SwingRunCardDestinationChooser.withPngExtension(upper));
    }

    @Test
    void addsTheExtensionAfterAnotherOne() {
        assertEquals(new File("/cards", "run.jpg.png"),
                SwingRunCardDestinationChooser.withPngExtension(new File("/cards", "run.jpg")));
    }
}
