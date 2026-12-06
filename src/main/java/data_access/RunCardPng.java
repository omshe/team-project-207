package data_access;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.zip.CRC32;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;

/**
 * Checks that bytes are a PNG of an exact size that an image viewer can decode, using only the
 * PNG format itself (no imaging library). It checks:
 *
 * <ul>
 *   <li>the file's layout: the PNG signature, then chunks that each fit in the bytes and pass
 *       their checksum, starting with the header chunk ({@code IHDR}) and ending with the end
 *       chunk ({@code IEND}) as the last bytes;</li>
 *   <li>the header: the size asked for, and a colour type, bit depth, compression, filter and
 *       interlace method that the PNG standard allows, plus a palette ({@code PLTE}) before the
 *       image data when the colours come from one;</li>
 *   <li>the image data: one run of {@code IDAT} chunks whose zlib stream inflates without error,
 *       ends with a matching checksum, and holds exactly the bytes every row (of every
 *       interlace pass) needs, each row starting with a valid filter type.</li>
 * </ul>
 *
 * <p>Bytes that pass can be decoded into a whole image: a download that was cut short, damaged,
 * not a PNG, or whose compressed pixels are garbage fails the check.
 */
final class RunCardPng {
    private static final byte[] SIGNATURE = {
        (byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n',
    };
    private static final String HEADER = "IHDR";
    private static final String PALETTE = "PLTE";
    private static final String IMAGE_DATA = "IDAT";
    private static final String END = "IEND";
    // Each chunk is a 4-byte length, a 4-byte type, the data, then a 4-byte CRC of type + data.
    private static final int INT_BYTES = 4;
    private static final int CHUNK_OVERHEAD = 3 * INT_BYTES;
    private static final int BYTE_MASK = 0xFF;
    private static final int BITS_PER_BYTE = 8;
    private static final long UNSIGNED_INT_MASK = 0xFFFFFFFFL;

    // The header's 13 data bytes: width, height, then one byte each for the rest.
    private static final int HEADER_DATA_BYTES = 13;
    private static final int HEIGHT_OFFSET = 4;
    private static final int BIT_DEPTH_OFFSET = 8;
    private static final int COLOUR_TYPE_OFFSET = 9;
    private static final int COMPRESSION_OFFSET = 10;
    private static final int FILTER_METHOD_OFFSET = 11;
    private static final int INTERLACE_OFFSET = 12;

    // Colour types and the bit depths each allows (PNG standard, table 11.1).
    private static final int GREYSCALE = 0;
    private static final int TRUE_COLOUR = 2;
    private static final int INDEXED = 3;
    private static final int GREYSCALE_ALPHA = 4;
    private static final int TRUE_COLOUR_ALPHA = 6;
    private static final int[] ALL_DEPTHS = {1, 2, 4, 8, 16};
    private static final int[] INDEXED_DEPTHS = {1, 2, 4, 8};
    private static final int[] WIDE_DEPTHS = {8, 16};
    private static final int GREY_ALPHA_CHANNELS = 2;
    private static final int RGB_CHANNELS = 3;
    private static final int RGBA_CHANNELS = 4;
    private static final int MAX_PALETTE_BYTES = 256 * RGB_CHANNELS;

    // Compression and filter method 0 are the only ones defined; interlace is none or Adam7.
    private static final int NO_INTERLACE = 0;
    private static final int ADAM7 = 1;
    private static final int LAST_FILTER_TYPE = 4;
    // Adam7's seven passes: where each starts and how far apart its pixels are.
    private static final int[] PASS_START_X = {0, 4, 0, 2, 0, 1, 0};
    private static final int[] PASS_START_Y = {0, 0, 4, 0, 2, 0, 1};
    private static final int[] PASS_STEP_X = {8, 8, 4, 4, 2, 2, 1};
    private static final int[] PASS_STEP_Y = {8, 8, 8, 4, 4, 2, 2};

    private RunCardPng() {
    }

    /**
     * Returns whether the bytes are a decodable PNG of exactly the given size.
     *
     * @param png    the bytes to check; may be null
     * @param width  the width the image must have, in pixels; positive
     * @param height the height the image must have, in pixels; positive
     * @return {@code true} only for a whole, undamaged, decodable PNG of that size;
     *     {@code false} for null, truncated, corrupted, undecodable or differently sized bytes
     */
    static boolean isUsable(byte[] png, int width, int height) {
        if (png == null || !startsWithSignature(png)) {
            return false;
        }
        Header header = null;
        boolean sawPalette = false;
        ByteArrayOutputStream imageData = new ByteArrayOutputStream();
        // The image data chunks must follow one another: once another chunk comes after them,
        // the image data is over.
        boolean inImageData = false;
        boolean imageDataOver = false;
        int position = SIGNATURE.length;
        while (position + CHUNK_OVERHEAD <= png.length) {
            long length = readInt(png, position) & UNSIGNED_INT_MASK;
            if (length > png.length - position - CHUNK_OVERHEAD) {
                return false;
            }
            int dataStart = position + 2 * INT_BYTES;
            int dataLength = (int) length;
            String type = new String(png, position + INT_BYTES, INT_BYTES,
                    StandardCharsets.US_ASCII);
            if (!checksumMatches(png, position + INT_BYTES, dataLength)) {
                return false;
            }
            boolean first = position == SIGNATURE.length;
            if (first != HEADER.equals(type)) {
                return false;
            }
            if (first) {
                header = Header.read(png, dataStart, dataLength);
                if (header == null || header.width != width || header.height != height) {
                    return false;
                }
            }
            if (PALETTE.equals(type)) {
                if (inImageData || imageDataOver || !paletteFits(dataLength)) {
                    return false;
                }
                sawPalette = true;
            }
            if (IMAGE_DATA.equals(type)) {
                if (imageDataOver) {
                    return false;
                }
                inImageData = true;
                imageData.write(png, dataStart, dataLength);
            } else if (inImageData) {
                inImageData = false;
                imageDataOver = true;
            }
            position = dataStart + dataLength + INT_BYTES;
            if (END.equals(type)) {
                return position == png.length && imageDataOver
                        && (header.colourType != INDEXED || sawPalette)
                        && pixelsDecode(imageData.toByteArray(), header);
            }
        }
        return false;
    }

    private static boolean startsWithSignature(byte[] png) {
        if (png.length < SIGNATURE.length) {
            return false;
        }
        for (int i = 0; i < SIGNATURE.length; i++) {
            if (png[i] != SIGNATURE[i]) {
                return false;
            }
        }
        return true;
    }

    /** Checks the CRC that follows a chunk's type and data, which together start at typeStart. */
    private static boolean checksumMatches(byte[] png, int typeStart, int dataLength) {
        CRC32 crc = new CRC32();
        crc.update(png, typeStart, INT_BYTES + dataLength);
        long expected = readInt(png, typeStart + INT_BYTES + dataLength) & UNSIGNED_INT_MASK;
        return crc.getValue() == expected;
    }

    private static boolean paletteFits(int dataLength) {
        return dataLength > 0 && dataLength <= MAX_PALETTE_BYTES
                && dataLength % RGB_CHANNELS == 0;
    }

    /**
     * Inflates the image data and checks it holds exactly the rows the header needs, each
     * starting with a valid filter type. Unfiltering such rows always succeeds, so the image
     * decodes.
     */
    private static boolean pixelsDecode(byte[] compressed, Header header) {
        long expected = header.imageDataBytes();
        if (expected > Integer.MAX_VALUE - 1) {
            return false;
        }
        // One byte more than needed, so data that runs on past the last row is caught.
        byte[] pixels = new byte[(int) expected + 1];
        Inflater inflater = new Inflater();
        try {
            inflater.setInput(compressed);
            int filled = 0;
            while (filled < pixels.length && !inflater.finished()) {
                int inflated = inflater.inflate(pixels, filled, pixels.length - filled);
                if (inflated == 0 && !inflater.finished()) {
                    // Out of compressed data before the end of the stream, or stuck on a
                    // preset dictionary, which PNG never uses.
                    return false;
                }
                filled = filled + inflated;
            }
            return inflater.finished() && filled == expected && rowsStartWithFilters(pixels,
                    header);
        } catch (DataFormatException error) {
            return false;
        } finally {
            inflater.end();
        }
    }

    private static boolean rowsStartWithFilters(byte[] pixels, Header header) {
        int position = 0;
        for (int pass = 0; pass < header.passCount(); pass++) {
            long passWidth = header.passWidth(pass);
            long passHeight = header.passHeight(pass);
            if (passWidth == 0 || passHeight == 0) {
                continue;
            }
            long rowBytes = 1 + header.rowBytes(passWidth);
            for (long row = 0; row < passHeight; row++) {
                if ((pixels[position] & BYTE_MASK) > LAST_FILTER_TYPE) {
                    return false;
                }
                position = position + (int) rowBytes;
            }
        }
        return true;
    }

    private static int readInt(byte[] bytes, int offset) {
        int value = 0;
        for (int i = 0; i < INT_BYTES; i++) {
            value = (value << BITS_PER_BYTE) | (bytes[offset + i] & BYTE_MASK);
        }
        return value;
    }

    private static boolean contains(int[] values, int value) {
        for (int candidate : values) {
            if (candidate == value) {
                return true;
            }
        }
        return false;
    }

    /** The header chunk's fields, read only when every one of them is allowed. */
    private static final class Header {
        private final long width;
        private final long height;
        private final int bitDepth;
        private final int colourType;
        private final int interlace;

        private Header(long width, long height, int bitDepth, int colourType, int interlace) {
            this.width = width;
            this.height = height;
            this.bitDepth = bitDepth;
            this.colourType = colourType;
            this.interlace = interlace;
        }

        /** Reads the header chunk's data, or returns null if any field is not allowed. */
        private static Header read(byte[] png, int dataStart, int dataLength) {
            if (dataLength != HEADER_DATA_BYTES) {
                return null;
            }
            long width = readInt(png, dataStart) & UNSIGNED_INT_MASK;
            long height = readInt(png, dataStart + HEIGHT_OFFSET) & UNSIGNED_INT_MASK;
            int bitDepth = png[dataStart + BIT_DEPTH_OFFSET] & BYTE_MASK;
            int colourType = png[dataStart + COLOUR_TYPE_OFFSET] & BYTE_MASK;
            int compression = png[dataStart + COMPRESSION_OFFSET] & BYTE_MASK;
            int filterMethod = png[dataStart + FILTER_METHOD_OFFSET] & BYTE_MASK;
            int interlace = png[dataStart + INTERLACE_OFFSET] & BYTE_MASK;
            if (width == 0 || height == 0 || compression != 0 || filterMethod != 0
                    || (interlace != NO_INTERLACE && interlace != ADAM7)
                    || !contains(allowedDepths(colourType), bitDepth)) {
                return null;
            }
            return new Header(width, height, bitDepth, colourType, interlace);
        }

        private static int[] allowedDepths(int colourType) {
            switch (colourType) {
                case GREYSCALE:
                    return ALL_DEPTHS;
                case INDEXED:
                    return INDEXED_DEPTHS;
                case TRUE_COLOUR:
                case GREYSCALE_ALPHA:
                case TRUE_COLOUR_ALPHA:
                    return WIDE_DEPTHS;
                default:
                    return new int[0];
            }
        }

        private int channels() {
            switch (colourType) {
                case TRUE_COLOUR:
                    return RGB_CHANNELS;
                case GREYSCALE_ALPHA:
                    return GREY_ALPHA_CHANNELS;
                case TRUE_COLOUR_ALPHA:
                    return RGBA_CHANNELS;
                default:
                    return 1;
            }
        }

        /** Bytes in one row of the given width, not counting its filter-type byte. */
        private long rowBytes(long rowWidth) {
            long bits = rowWidth * channels() * bitDepth;
            return (bits + BITS_PER_BYTE - 1) / BITS_PER_BYTE;
        }

        private int passCount() {
            if (interlace == ADAM7) {
                return PASS_START_X.length;
            }
            return 1;
        }

        private long passWidth(int pass) {
            if (interlace != ADAM7) {
                return width;
            }
            return pixelsFrom(width, PASS_START_X[pass], PASS_STEP_X[pass]);
        }

        private long passHeight(int pass) {
            if (interlace != ADAM7) {
                return height;
            }
            return pixelsFrom(height, PASS_START_Y[pass], PASS_STEP_Y[pass]);
        }

        /** How many of {@code size} pixels lie at {@code start}, {@code start + step}, .... */
        private static long pixelsFrom(long size, int start, int step) {
            if (size <= start) {
                return 0;
            }
            return (size - start + step - 1) / step;
        }

        /** Bytes the inflated image data must hold: every row of every pass, with filters. */
        private long imageDataBytes() {
            long total = 0;
            for (int pass = 0; pass < passCount(); pass++) {
                long passWidth = passWidth(pass);
                long passHeight = passHeight(pass);
                if (passWidth > 0 && passHeight > 0) {
                    total = total + passHeight * (1 + rowBytes(passWidth));
                }
            }
            return total;
        }
    }
}
