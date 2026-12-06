package data_access;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.zip.CRC32;
import java.util.zip.Deflater;

/**
 * Builds PNG files for tests, with correct chunk checksums. {@link #png(int, int)} and
 * {@link #card()} are genuine images any decoder can read: their image data is a real zlib
 * stream holding every row, each with a filter type. Other builders make specific mistakes on
 * purpose.
 */
final class TestPng {
    /** The width of a run card, in pixels. */
    static final int CARD_WIDTH = 1200;
    /** The height of a run card, in pixels. */
    static final int CARD_HEIGHT = 630;
    /** Colour type of greyscale images. */
    static final int GREYSCALE = 0;
    /** Colour type of red, green and blue images. */
    static final int TRUE_COLOUR = 2;
    /** Colour type of images whose colours come from a palette. */
    static final int INDEXED = 3;
    /** Colour type of greyscale images with transparency. */
    static final int GREYSCALE_ALPHA = 4;
    /** Colour type of red, green and blue images with transparency. */
    static final int TRUE_COLOUR_ALPHA = 6;
    /** Interlace method of images drawn in one pass. */
    static final int NOT_INTERLACED = 0;
    /** Interlace method of images drawn in seven passes (Adam7). */
    static final int ADAM7 = 1;
    /**
     * Image data that is not a zlib stream at all: the 4 bytes the first fixtures used, which
     * a chunk-only check accepted but no decoder can read.
     */
    static final byte[] NOT_ZLIB = {1, 2, 3, 4};

    private static final byte[] SIGNATURE = {
        (byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n',
    };
    private static final int HEADER_BYTES = 13;
    private static final int BITS_PER_BYTE = 8;
    private static final int[] PASS_START_X = {0, 4, 0, 2, 0, 1, 0};
    private static final int[] PASS_START_Y = {0, 0, 4, 0, 2, 0, 1};
    private static final int[] PASS_STEP_X = {8, 8, 4, 4, 2, 2, 1};
    private static final int[] PASS_STEP_Y = {8, 8, 8, 4, 4, 2, 2};
    private static final byte[] CARD = png(CARD_WIDTH, CARD_HEIGHT);

    private TestPng() {
    }

    /**
     * Returns a genuine 8-bit red, green and blue PNG: a header, one image data chunk holding
     * every row, and an end chunk.
     *
     * @param width  the image's width, in pixels; positive
     * @param height the image's height, in pixels; positive
     * @return the PNG bytes
     */
    static byte[] png(int width, int height) {
        return image(width, height, BITS_PER_BYTE, TRUE_COLOUR, NOT_INTERLACED);
    }

    /**
     * Returns a genuine run-card-sized PNG.
     *
     * @return a new copy of a decodable 1200 x 630 PNG
     */
    static byte[] card() {
        return CARD.clone();
    }

    /**
     * Returns a genuine PNG of any allowed layout, with a one-colour palette when its colours
     * come from one.
     *
     * @param width      the image's width, in pixels; positive
     * @param height     the image's height, in pixels; positive
     * @param bitDepth   bits per channel (per palette index for indexed images)
     * @param colourType one of the colour type constants
     * @param interlace  {@link #NOT_INTERLACED} or {@link #ADAM7}
     * @return the PNG bytes
     */
    static byte[] image(int width, int height, int bitDepth, int colourType, int interlace) {
        byte[] header = header(width, height, bitDepth, colourType, interlace);
        byte[] data = zlib(rows(width, height, bitDepth, colourType, interlace));
        if (colourType == INDEXED) {
            return file(chunk("IHDR", header), chunk("PLTE", new byte[3]), chunk("IDAT", data),
                    chunk("IEND", new byte[0]));
        }
        return file(chunk("IHDR", header), chunk("IDAT", data), chunk("IEND", new byte[0]));
    }

    /**
     * Returns an 8-bit red, green and blue PNG whose single image data chunk holds the given
     * bytes, with a correct checksum, so only the image data itself can be wrong.
     *
     * @param width     the width written in the header
     * @param height    the height written in the header
     * @param imageData what the image data chunk holds
     * @return the PNG bytes
     */
    static byte[] withImageData(int width, int height, byte[] imageData) {
        return file(chunk("IHDR", header(width, height, BITS_PER_BYTE, TRUE_COLOUR,
                NOT_INTERLACED)), chunk("IDAT", imageData), chunk("IEND", new byte[0]));
    }

    /**
     * Returns the rows an 8-bit red, green and blue image of this size holds before
     * compression: each a filter-type byte of 0, then black pixels.
     *
     * @param width  the image's width, in pixels
     * @param height the image's height, in pixels
     * @return the uncompressed image data
     */
    static byte[] rows(int width, int height) {
        return rows(width, height, BITS_PER_BYTE, TRUE_COLOUR, NOT_INTERLACED);
    }

    private static byte[] rows(int width, int height, int bitDepth, int colourType,
                               int interlace) {
        int bitsPerPixel = channels(colourType) * bitDepth;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        int passes = 1;
        if (interlace == ADAM7) {
            passes = PASS_START_X.length;
        }
        for (int pass = 0; pass < passes; pass++) {
            int passWidth = width;
            int passHeight = height;
            if (interlace == ADAM7) {
                passWidth = pixelsFrom(width, PASS_START_X[pass], PASS_STEP_X[pass]);
                passHeight = pixelsFrom(height, PASS_START_Y[pass], PASS_STEP_Y[pass]);
            }
            if (passWidth == 0 || passHeight == 0) {
                continue;
            }
            int rowBytes = (passWidth * bitsPerPixel + BITS_PER_BYTE - 1) / BITS_PER_BYTE;
            for (int row = 0; row < passHeight; row++) {
                out.write(0);
                out.writeBytes(new byte[rowBytes]);
            }
        }
        return out.toByteArray();
    }

    /**
     * Compresses bytes into a zlib stream, as PNG image data is.
     *
     * @param raw the bytes to compress
     * @return the zlib stream
     */
    static byte[] zlib(byte[] raw) {
        Deflater deflater = new Deflater();
        deflater.setInput(raw);
        deflater.finish();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        while (!deflater.finished()) {
            out.write(buffer, 0, deflater.deflate(buffer));
        }
        deflater.end();
        return out.toByteArray();
    }

    /**
     * Returns the 13 data bytes of a header chunk.
     *
     * @param width      the width to write
     * @param height     the height to write
     * @param bitDepth   the bit depth to write
     * @param colourType the colour type to write
     * @param interlace  the interlace method to write
     * @return the header chunk's data, with compression and filter method 0
     */
    static byte[] header(int width, int height, int bitDepth, int colourType, int interlace) {
        return ByteBuffer.allocate(HEADER_BYTES).putInt(width).putInt(height)
                .put((byte) bitDepth).put((byte) colourType).put((byte) 0).put((byte) 0)
                .put((byte) interlace).array();
    }

    /**
     * Joins the PNG signature and the given chunks into a file.
     *
     * @param chunks the encoded chunks, in order
     * @return the PNG bytes
     */
    static byte[] file(byte[]... chunks) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.writeBytes(SIGNATURE);
        for (byte[] chunk : chunks) {
            out.writeBytes(chunk);
        }
        return out.toByteArray();
    }

    /**
     * Returns one chunk: its length, type, data and the CRC of type and data.
     *
     * @param type the four-letter chunk type
     * @param data the chunk's data
     * @return the encoded chunk
     */
    static byte[] chunk(String type, byte[] data) {
        byte[] typeBytes = type.getBytes(StandardCharsets.US_ASCII);
        CRC32 crc = new CRC32();
        crc.update(typeBytes);
        crc.update(data);
        ByteBuffer chunk = ByteBuffer.allocate(Integer.BYTES * 3 + data.length);
        chunk.putInt(data.length).put(typeBytes).put(data).putInt((int) crc.getValue());
        return chunk.array();
    }

    private static int pixelsFrom(int size, int start, int step) {
        if (size <= start) {
            return 0;
        }
        return (size - start + step - 1) / step;
    }

    private static int channels(int colourType) {
        switch (colourType) {
            case TRUE_COLOUR:
                return 3;
            case GREYSCALE_ALPHA:
                return 2;
            case TRUE_COLOUR_ALPHA:
                return 4;
            default:
                return 1;
        }
    }
}
