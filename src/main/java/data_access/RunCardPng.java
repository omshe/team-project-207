package data_access;

import java.nio.charset.StandardCharsets;
import java.util.zip.CRC32;

/**
 * Checks that bytes are a complete, undamaged PNG of an exact size, without decoding the image:
 * the PNG signature, then chunks that each fit in the bytes and pass their checksum, starting
 * with the header chunk ({@code IHDR}), containing image data ({@code IDAT}), and ending with the
 * end chunk ({@code IEND}) as the last bytes. A download that was cut short, damaged, or is not
 * a PNG at all fails the check.
 */
final class RunCardPng {
    private static final byte[] SIGNATURE = {
        (byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n',
    };
    private static final String HEADER = "IHDR";
    private static final String IMAGE_DATA = "IDAT";
    private static final String END = "IEND";
    // Each chunk is a 4-byte length, a 4-byte type, the data, then a 4-byte CRC of type + data.
    private static final int INT_BYTES = 4;
    private static final int CHUNK_OVERHEAD = 3 * INT_BYTES;
    private static final int HEADER_DATA_BYTES = 13;
    private static final int HEIGHT_OFFSET = INT_BYTES;
    private static final int BYTE_MASK = 0xFF;
    private static final int BITS_PER_BYTE = 8;
    private static final long UNSIGNED_INT_MASK = 0xFFFFFFFFL;

    private RunCardPng() {
    }

    /**
     * Returns whether the bytes are a complete PNG of exactly the given size.
     *
     * @param png    the bytes to check; may be null
     * @param width  the width the image must have, in pixels
     * @param height the height the image must have, in pixels
     * @return {@code true} only for a whole, undamaged PNG of that size; {@code false} for null,
     *         truncated, corrupted or differently sized bytes
     */
    static boolean isComplete(byte[] png, int width, int height) {
        if (png == null || !startsWithSignature(png)) {
            return false;
        }
        int position = SIGNATURE.length;
        boolean sawImageData = false;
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
            if (first && !headerMatches(png, dataStart, dataLength, width, height)) {
                return false;
            }
            sawImageData = sawImageData || IMAGE_DATA.equals(type);
            position = dataStart + dataLength + INT_BYTES;
            if (END.equals(type)) {
                return sawImageData && position == png.length;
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

    private static boolean headerMatches(byte[] png, int dataStart, int dataLength, int width,
                                         int height) {
        return dataLength == HEADER_DATA_BYTES
                && readInt(png, dataStart) == width
                && readInt(png, dataStart + HEIGHT_OFFSET) == height;
    }

    private static int readInt(byte[] bytes, int offset) {
        int value = 0;
        for (int i = 0; i < INT_BYTES; i++) {
            value = (value << BITS_PER_BYTE) | (bytes[offset + i] & BYTE_MASK);
        }
        return value;
    }
}
