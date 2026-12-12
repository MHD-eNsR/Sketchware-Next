package sketchware.plus.updater;

import java.io.DataInputStream;
import java.io.EOFException;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.util.zip.InflaterInputStream;

/**
 * Applies the byte-level delta this project's CI produces (see .github/scripts/make_delta.py).
 *
 * The patch describes the new APK as a list of "copy N bytes from the old APK at offset X" and
 * "take N bytes from the literal stream" operations. Because it reproduces the new APK byte for
 * byte, the result keeps its signature: a rebuilt zip would not.
 *
 * File layout: "SWND1" | int32 opsLength | int32 literalsLength | deflated ops | deflated literals.
 * Op stream: 0x01 = copy (int64 offset, int32 length), 0x02 = literal (int32 length).
 */
public final class DeltaPatcher {

    private static final byte[] MAGIC = {'S', 'W', 'N', 'D', '1'};

    public interface Progress {
        void onProgress(long written, long total);
    }

    private DeltaPatcher() {
    }

    /**
     * @return the number of bytes written to {@code output}
     */
    public static long patch(File baseApk, File patchFile, File output, Progress progress) throws IOException {
        try (RandomAccessFile base = new RandomAccessFile(baseApk, "r");
             DataInputStream header = new DataInputStream(new FileInputStream(patchFile))) {

            byte[] magic = new byte[MAGIC.length];
            header.readFully(magic);
            for (int i = 0; i < MAGIC.length; i++) {
                if (magic[i] != MAGIC[i]) throw new IOException("Not a Sketchware-Next update patch");
            }
            int opsLength = header.readInt();
            int literalsLength = header.readInt();

            byte[] ops = readFully(header, opsLength, true);
            byte[] literals = readFully(header, literalsLength, true);

            long total = 0;
            // First pass only to know the total, so progress can be a percentage.
            total = estimateOutputLength(ops);

            try (FileOutputStream out = new FileOutputStream(output)) {
                int opPos = 0;
                int litPos = 0;
                long written = 0;
                byte[] buffer = new byte[64 * 1024];
                while (opPos < ops.length) {
                    int tag = ops[opPos++] & 0xFF;
                    if (tag == 0x01) {
                        long offset = readLong(ops, opPos);
                        opPos += 8;
                        int length = readInt(ops, opPos);
                        opPos += 4;
                        base.seek(offset);
                        int remaining = length;
                        while (remaining > 0) {
                            int chunk = Math.min(remaining, buffer.length);
                            base.readFully(buffer, 0, chunk);
                            out.write(buffer, 0, chunk);
                            remaining -= chunk;
                            written += chunk;
                            if (progress != null) progress.onProgress(written, total);
                        }
                    } else if (tag == 0x02) {
                        int length = readInt(ops, opPos);
                        opPos += 4;
                        if (litPos + length > literals.length) throw new IOException("Patch is truncated");
                        out.write(literals, litPos, length);
                        litPos += length;
                        written += length;
                        if (progress != null) progress.onProgress(written, total);
                    } else {
                        throw new IOException("Unknown patch opcode " + tag);
                    }
                }
                out.flush();
                return written;
            }
        }
    }

    private static long estimateOutputLength(byte[] ops) {
        long total = 0;
        int pos = 0;
        while (pos < ops.length) {
            int tag = ops[pos++] & 0xFF;
            if (tag == 0x01) {
                pos += 8;
                total += readInt(ops, pos);
                pos += 4;
            } else if (tag == 0x02) {
                total += readInt(ops, pos);
                pos += 4;
            } else {
                break;
            }
        }
        return total;
    }

    private static byte[] readFully(DataInputStream in, int length, boolean inflate) throws IOException {
        byte[] data = new byte[length];
        if (!inflate) {
            in.readFully(data);
            return data;
        }
        try (InputStream stream = new InflaterInputStream(in)) {
            int offset = 0;
            while (offset < length) {
                int read = stream.read(data, offset, length - offset);
                if (read < 0) throw new EOFException("Patch section ended early");
                offset += read;
            }
        }
        return data;
    }

    private static int readInt(byte[] data, int offset) {
        return ((data[offset] & 0xFF) << 24) | ((data[offset + 1] & 0xFF) << 16)
                | ((data[offset + 2] & 0xFF) << 8) | (data[offset + 3] & 0xFF);
    }

    private static long readLong(byte[] data, int offset) {
        long value = 0;
        for (int i = 0; i < 8; i++) {
            value = (value << 8) | (data[offset + i] & 0xFF);
        }
        return value;
    }
}
