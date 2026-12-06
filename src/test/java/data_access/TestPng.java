package data_access;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.zip.CRC32;

/** Builds small but structurally valid PNG files for tests, with correct chunk checksums. */
final class TestPng {
    /** The width of a run card, in pixels. */
    static final int CARD_WIDTH = 1200;
    /** The height of a run card, in pixels. */
    static final int CARD_HEIGHT = 630;

    private static final byte[] SIGNATURE = {
        (byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n',
    };
    private static final int HEADER_BYTES = 13;
    private static final byte BIT_DEPTH = 8;
    private static final byte TRUE_COLOUR = 2;

    private TestPng() {
    }

    /**
     * Returns a PNG with a header, one image data chunk and an end chunk.
     *
     * @param width  the width written in the header
     * @param height the height written in the header
     * @return the PNG bytes
     */
    static byte[] png(int width, int height) {
        ByteBuffer header = ByteBuffer.allocate(HEADER_BYTES);
        header.putInt(width).putInt(height).put(BIT_DEPTH).put(TRUE_COLOUR);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.writeBytes(SIGNATURE);
        out.writeBytes(chunk("IHDR", header.array()));
        out.writeBytes(chunk("IDAT", new byte[] {1, 2, 3, 4}));
        out.writeBytes(chunk("IEND", new byte[0]));
        return out.toByteArray();
    }

    /**
     * Returns a run-card-sized PNG.
     *
     * @return a valid 1200 x 630 PNG
     */
    static byte[] card() {
        return png(CARD_WIDTH, CARD_HEIGHT);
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
}
