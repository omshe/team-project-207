package data_access;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

/** Checks that only whole, decodable PNGs of the asked size pass. */
class RunCardPngTest {
    private static final int WIDTH = TestPng.CARD_WIDTH;
    private static final int HEIGHT = TestPng.CARD_HEIGHT;
    // A small odd size, so some interlace passes are empty and rows end mid-byte.
    private static final int SMALL_WIDTH = 13;
    private static final int SMALL_HEIGHT = 3;
    private static final byte[] END = TestPng.chunk("IEND", new byte[0]);

    @Test
    void acceptsWholeCardSizedPng() {
        assertTrue(RunCardPng.isUsable(TestPng.card(), WIDTH, HEIGHT));
    }

    @Test
    void acceptsEveryLayoutTheStandardAllows() {
        int[][] layouts = {
            {1, TestPng.GREYSCALE}, {16, TestPng.GREYSCALE}, {8, TestPng.TRUE_COLOUR},
            {16, TestPng.TRUE_COLOUR}, {1, TestPng.INDEXED}, {8, TestPng.INDEXED},
            {8, TestPng.GREYSCALE_ALPHA}, {8, TestPng.TRUE_COLOUR_ALPHA},
            {16, TestPng.TRUE_COLOUR_ALPHA},
        };
        for (int[] layout : layouts) {
            for (int interlace : new int[] {TestPng.NOT_INTERLACED, TestPng.ADAM7}) {
                byte[] png = TestPng.image(SMALL_WIDTH, SMALL_HEIGHT, layout[0], layout[1],
                        interlace);
                assertTrue(RunCardPng.isUsable(png, SMALL_WIDTH, SMALL_HEIGHT),
                        "depth " + layout[0] + ", colour type " + layout[1] + ", interlace "
                                + interlace);
            }
        }
    }

    @Test
    void acceptsImageDataSplitAcrossChunksAndOtherChunksAroundIt() {
        byte[] data = TestPng.zlib(TestPng.rows(WIDTH, HEIGHT));
        int half = data.length / 2;
        byte[] png = TestPng.file(header(), TestPng.chunk("tEXt", "Title\0Run".getBytes()),
                TestPng.chunk("IDAT", Arrays.copyOfRange(data, 0, half)),
                TestPng.chunk("IDAT", Arrays.copyOfRange(data, half, data.length)),
                TestPng.chunk("tIME", new byte[7]), END);

        assertTrue(RunCardPng.isUsable(png, WIDTH, HEIGHT));
    }

    @Test
    void refusesOtherSizes() {
        assertFalse(RunCardPng.isUsable(TestPng.png(HEIGHT, WIDTH), WIDTH, HEIGHT));
        assertFalse(RunCardPng.isUsable(TestPng.png(800, 600), WIDTH, HEIGHT));
    }

    @Test
    void refusesMissingOrNonPngBytes() {
        assertFalse(RunCardPng.isUsable(null, WIDTH, HEIGHT));
        assertFalse(RunCardPng.isUsable(new byte[0], WIDTH, HEIGHT));
        assertFalse(RunCardPng.isUsable("{\"success\":false}".getBytes(), WIDTH, HEIGHT));
        byte[] wrongSignature = TestPng.card();
        wrongSignature[1] = 'X';
        assertFalse(RunCardPng.isUsable(wrongSignature, WIDTH, HEIGHT));
    }

    @Test
    void refusesTruncatedPng() {
        byte[] card = TestPng.card();
        for (int length = card.length - 1; length > 0; length -= 7) {
            assertFalse(RunCardPng.isUsable(Arrays.copyOf(card, length), WIDTH, HEIGHT),
                    "cut to " + length + " bytes");
        }
    }

    @Test
    void refusesCorruptedPng() {
        byte[] card = TestPng.card();
        // The last image data byte, just before that chunk's CRC and the end chunk.
        card[card.length - 12 - 4 - 1] ^= 1;
        assertFalse(RunCardPng.isUsable(card, WIDTH, HEIGHT));
    }

    @Test
    void refusesBytesAfterTheEnd() {
        byte[] card = TestPng.card();
        byte[] padded = Arrays.copyOf(card, card.length + 1);
        assertFalse(RunCardPng.isUsable(padded, WIDTH, HEIGHT));
    }

    @Test
    void refusesPngWithoutImageData() {
        assertFalse(RunCardPng.isUsable(TestPng.file(header(), END), WIDTH, HEIGHT));
    }

    @Test
    void refusesPngThatDoesNotStartWithItsHeader() {
        byte[] data = TestPng.chunk("IDAT", TestPng.zlib(TestPng.rows(WIDTH, HEIGHT)));
        assertFalse(RunCardPng.isUsable(TestPng.file(data, header(), END), WIDTH, HEIGHT));
        assertFalse(RunCardPng.isUsable(TestPng.file(header(), header(), data, END), WIDTH,
                HEIGHT));
    }

    @Test
    void refusesImageDataThatIsNotCompressedPixels() {
        // The bytes the first fixtures used: every chunk is whole and its CRC is right, but no
        // decoder can read the image data.
        assertFalse(RunCardPng.isUsable(TestPng.withImageData(WIDTH, HEIGHT, TestPng.NOT_ZLIB),
                WIDTH, HEIGHT));
        assertFalse(RunCardPng.isUsable(TestPng.withImageData(WIDTH, HEIGHT, new byte[0]),
                WIDTH, HEIGHT));
    }

    @Test
    void refusesImageDataThatIsDamagedOrCutShort() {
        byte[] data = TestPng.zlib(TestPng.rows(WIDTH, HEIGHT));
        byte[] wrongChecksum = data.clone();
        wrongChecksum[wrongChecksum.length - 1] ^= 1;
        assertFalse(usable(wrongChecksum), "the zlib checksum no longer matches");
        assertFalse(usable(Arrays.copyOf(data, data.length - 6)), "the stream stops early");
        byte[] damaged = data.clone();
        damaged[data.length / 2] ^= (byte) 0xFF;
        assertFalse(usable(damaged), "the compressed bytes are damaged");
    }

    @Test
    void refusesImageDataWithTheWrongNumberOfRows() {
        byte[] rows = TestPng.rows(WIDTH, HEIGHT);
        assertFalse(usable(TestPng.zlib(Arrays.copyOf(rows, rows.length - 1))), "one byte short");
        assertFalse(usable(TestPng.zlib(TestPng.rows(WIDTH, HEIGHT - 1))), "one row short");
        assertFalse(usable(TestPng.zlib(TestPng.rows(WIDTH, HEIGHT + 1))), "one row too many");
        assertFalse(usable(TestPng.zlib(Arrays.copyOf(rows, rows.length + 1))), "a byte over");
    }

    @Test
    void refusesRowsWithAnUnknownFilterType() {
        byte[] rows = TestPng.rows(WIDTH, HEIGHT);
        int lastRow = rows.length - (1 + WIDTH * 3);
        rows[lastRow] = 5;

        assertFalse(usable(TestPng.zlib(rows)));
    }

    @Test
    void refusesHeadersTheStandardDoesNotAllow() {
        assertFalse(usableWithHeader(TestPng.header(WIDTH, HEIGHT, 4, TestPng.TRUE_COLOUR, 0)),
                "true colour needs 8 or 16 bits");
        assertFalse(usableWithHeader(TestPng.header(WIDTH, HEIGHT, 16, TestPng.INDEXED, 0)),
                "palette indexes are at most 8 bits");
        assertFalse(usableWithHeader(TestPng.header(WIDTH, HEIGHT, 8, 5, 0)),
                "there is no colour type 5");
        assertFalse(usableWithHeader(TestPng.header(WIDTH, HEIGHT, 8, TestPng.TRUE_COLOUR, 2)),
                "there is no interlace method 2");
        byte[] compression = TestPng.header(WIDTH, HEIGHT, 8, TestPng.TRUE_COLOUR, 0);
        compression[10] = 1;
        assertFalse(usableWithHeader(compression), "there is no compression method 1");
        byte[] filter = TestPng.header(WIDTH, HEIGHT, 8, TestPng.TRUE_COLOUR, 0);
        filter[11] = 1;
        assertFalse(usableWithHeader(filter), "there is no filter method 1");
    }

    @Test
    void refusesPaletteImagesWithoutPaletteBeforeTheirData() {
        byte[] indexed = TestPng.image(SMALL_WIDTH, SMALL_HEIGHT, 8, TestPng.INDEXED, 0);
        // The signature (8 bytes), header chunk (25) and palette chunk (15), the image data
        // chunk, then the end chunk (12).
        byte[] header = Arrays.copyOfRange(indexed, 8, 8 + 25);
        byte[] palette = Arrays.copyOfRange(indexed, 8 + 25, 8 + 25 + 15);
        byte[] imageData = Arrays.copyOfRange(indexed, 8 + 25 + 15, indexed.length - 12);

        assertTrue(RunCardPng.isUsable(TestPng.file(header, palette, imageData, END),
                SMALL_WIDTH, SMALL_HEIGHT), "the palette before the image data");
        assertFalse(RunCardPng.isUsable(TestPng.file(header, imageData, END), SMALL_WIDTH,
                SMALL_HEIGHT), "no palette");
        assertFalse(RunCardPng.isUsable(TestPng.file(header, imageData, palette, END),
                SMALL_WIDTH, SMALL_HEIGHT), "palette after the image data");
    }

    @Test
    void refusesImageDataInterruptedByAnotherChunk() {
        byte[] data = TestPng.zlib(TestPng.rows(WIDTH, HEIGHT));
        int half = data.length / 2;
        byte[] png = TestPng.file(header(),
                TestPng.chunk("IDAT", Arrays.copyOfRange(data, 0, half)),
                TestPng.chunk("tEXt", "Title\0Run".getBytes()),
                TestPng.chunk("IDAT", Arrays.copyOfRange(data, half, data.length)), END);

        assertFalse(RunCardPng.isUsable(png, WIDTH, HEIGHT));
    }

    /** The header chunk of a run-card-sized PNG, cut from a whole one. */
    private static byte[] header() {
        return Arrays.copyOfRange(TestPng.card(), 8, 8 + 25);
    }

    private static boolean usable(byte[] imageData) {
        return RunCardPng.isUsable(TestPng.withImageData(WIDTH, HEIGHT, imageData), WIDTH,
                HEIGHT);
    }

    private static boolean usableWithHeader(byte[] headerData) {
        byte[] png = TestPng.file(TestPng.chunk("IHDR", headerData),
                TestPng.chunk("IDAT", TestPng.zlib(TestPng.rows(WIDTH, HEIGHT))), END);
        return RunCardPng.isUsable(png, WIDTH, HEIGHT);
    }
}
