package data_access;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

/** Checks that only whole, undamaged run-card-sized PNGs pass. */
class RunCardPngTest {
    private static final int WIDTH = TestPng.CARD_WIDTH;
    private static final int HEIGHT = TestPng.CARD_HEIGHT;

    @Test
    void acceptsWholeCardSizedPng() {
        assertTrue(RunCardPng.isComplete(TestPng.card(), WIDTH, HEIGHT));
    }

    @Test
    void refusesOtherSizes() {
        assertFalse(RunCardPng.isComplete(TestPng.png(HEIGHT, WIDTH), WIDTH, HEIGHT));
        assertFalse(RunCardPng.isComplete(TestPng.png(800, 600), WIDTH, HEIGHT));
    }

    @Test
    void refusesMissingOrNonPngBytes() {
        assertFalse(RunCardPng.isComplete(null, WIDTH, HEIGHT));
        assertFalse(RunCardPng.isComplete(new byte[0], WIDTH, HEIGHT));
        assertFalse(RunCardPng.isComplete("{\"success\":false}".getBytes(), WIDTH, HEIGHT));
        byte[] wrongSignature = TestPng.card();
        wrongSignature[1] = 'X';
        assertFalse(RunCardPng.isComplete(wrongSignature, WIDTH, HEIGHT));
    }

    @Test
    void refusesTruncatedPng() {
        byte[] card = TestPng.card();
        for (int length = card.length - 1; length > 0; length -= 7) {
            assertFalse(RunCardPng.isComplete(Arrays.copyOf(card, length), WIDTH, HEIGHT),
                    "cut to " + length + " bytes");
        }
    }

    @Test
    void refusesCorruptedPng() {
        byte[] card = TestPng.card();
        // The last image data byte, just before that chunk's CRC and the end chunk.
        card[card.length - 12 - 4 - 1] ^= 1;
        assertFalse(RunCardPng.isComplete(card, WIDTH, HEIGHT));
    }

    @Test
    void refusesBytesAfterTheEnd() {
        byte[] card = TestPng.card();
        byte[] padded = Arrays.copyOf(card, card.length + 1);
        assertFalse(RunCardPng.isComplete(padded, WIDTH, HEIGHT));
    }

    @Test
    void refusesPngWithoutImageData() {
        assertFalse(RunCardPng.isComplete(withChunks(header(), TestPng.chunk("IEND",
                new byte[0])), WIDTH, HEIGHT));
    }

    @Test
    void refusesPngThatDoesNotStartWithItsHeader() {
        byte[] data = TestPng.chunk("IDAT", new byte[] {1});
        byte[] end = TestPng.chunk("IEND", new byte[0]);
        assertFalse(RunCardPng.isComplete(withChunks(data, header(), end), WIDTH, HEIGHT));
        assertFalse(RunCardPng.isComplete(withChunks(header(), header(), data, end), WIDTH,
                HEIGHT));
    }

    /** The header chunk of a run-card-sized PNG, cut from a whole one. */
    private static byte[] header() {
        return Arrays.copyOfRange(TestPng.card(), 8, 8 + 25);
    }

    private static byte[] withChunks(byte[]... chunks) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.writeBytes(Arrays.copyOf(TestPng.card(), 8));
        for (byte[] chunk : chunks) {
            out.writeBytes(chunk);
        }
        return out.toByteArray();
    }
}
