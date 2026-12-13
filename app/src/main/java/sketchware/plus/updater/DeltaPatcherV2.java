package sketchware.plus.updater;

import java.io.EOFException;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

/**
 * Applies the per-entry delta this project's CI produces (see .github/scripts/delta2.py).
 *
 * The older {@link DeltaPatcher} compares the finished APKs byte for byte, so a dex that changes by
 * a few bytes costs megabytes: its deflate stream diverges from the first change onward. This format
 * compares entries uncompressed, where the change is usually tiny, and recompresses the changed
 * entries with the same deflate the build used (level 6, raw). The result is the published APK byte
 * for byte, which is what keeps its signature valid.
 *
 * File layout:
 * "SWND2" | int32 entryCount, int32 opCount, int32 literalCount, int32 deltaCount
 * per entry: uint16 nameLen, name, int32 size, int32 crc, int32 deltaLen, int64 oldOffset,
 *            int32 oldCompressedLen, uint8 oldMethod
 * int32 opsLen, int32 literalLen, int32 entryLen | deflated ops | deflated literals | deflated deltas
 *
 * Op stream: 0x01 copy (int64 offset, int32 length), 0x02 literal (int32 length),
 *            0x03 recompress (uint16 entry index).
 * Entry deltas use 0x01 copy from the old entry's uncompressed bytes and 0x02 literal (inline).
 */
public final class DeltaPatcherV2 {

    private static final byte[] MAGIC = {'S', 'W', 'N', 'D', '2'};

    public interface Progress {
        void onProgress(long written, long total);
    }

    private DeltaPatcherV2() {
    }

    public static long patch(File baseApk, File patchFile, File output, Progress progress) throws IOException {
        byte[] patch = java.nio.file.Files.readAllBytes(patchFile.toPath());
        if (patch.length < 21) throw new IOException("Not a Sketchware-Next update patch");
        for (int i = 0; i < MAGIC.length; i++) {
            if (patch[i] != MAGIC[i]) throw new IOException("Not a Sketchware-Next update patch");
        }
        int entryCount = readInt(patch, 5);
        int pos = 21;

        String[] names = new String[entryCount];
        long[] oldOffsets = new long[entryCount];
        int[] oldLengths = new int[entryCount];
        int[] oldMethods = new int[entryCount];
        int[] deltaOffsets = new int[entryCount];
        int[] deltaLengths = new int[entryCount];

        int deltaCursor = 0;
        for (int i = 0; i < entryCount; i++) {
            int nameLength = readShort(patch, pos);
            pos += 2;
            names[i] = new String(patch, pos, nameLength, java.nio.charset.StandardCharsets.UTF_8);
            pos += nameLength;
            pos += 8;                                   // size and crc: not needed to rebuild
            deltaLengths[i] = readInt(patch, pos);
            pos += 4;
            oldOffsets[i] = readLong(patch, pos);
            pos += 8;
            oldLengths[i] = readInt(patch, pos);
            pos += 4;
            oldMethods[i] = patch[pos] & 0xFF;
            pos += 1;
            deltaOffsets[i] = deltaCursor;
            deltaCursor += deltaLengths[i];
        }

        int opsLength = readInt(patch, pos);
        int literalLength = readInt(patch, pos + 4);
        int entryLength = readInt(patch, pos + 8);
        pos += 12;
        int[] consumed = new int[1];
        byte[] ops = inflateSection(patch, pos, opsLength, consumed);
        pos += consumed[0];
        byte[] literals = inflateSection(patch, pos, literalLength, consumed);
        pos += consumed[0];
        byte[] deltas = inflateSection(patch, pos, entryLength, new int[1]);

        long total = estimateOutputLength(ops);
        try (RandomAccessFile base = new RandomAccessFile(baseApk, "r");
             FileOutputStream out = new FileOutputStream(output)) {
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
                } else if (tag == 0x03) {
                    int index = readShort(ops, opPos);
                    opPos += 2;
                    if (index >= entryCount) throw new IOException("Patch names an entry it does not carry");
                    byte[] entry = rebuildEntry(base, names[index], oldOffsets[index], oldLengths[index],
                            oldMethods[index], deltas, deltaOffsets[index], deltaLengths[index]);
                    byte[] deflated = deflate(entry);
                    out.write(deflated);
                    written += deflated.length;
                    if (progress != null) progress.onProgress(written, total);
                } else {
                    throw new IOException("Unknown patch opcode " + tag);
                }
            }
            out.flush();
            return written;
        }
    }

    /** The entry's uncompressed bytes, from the old APK's stored bytes plus the entry delta. */
    private static byte[] rebuildEntry(RandomAccessFile base, String name, long offset, int storedLength,
                                       int method, byte[] deltas, int deltaOffset, int deltaLength)
            throws IOException {
        byte[] stored = new byte[storedLength];
        base.seek(offset);
        base.readFully(stored);
        byte[] previous;
        if (method == 0) {
            previous = stored;
        } else {
            previous = inflateRaw(stored);
        }

        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream(previous.length + 1024);
        int pos = deltaOffset;
        int end = deltaOffset + deltaLength;
        while (pos < end) {
            int tag = deltas[pos++] & 0xFF;
            if (tag == 0x01) {
                long sourceOffset = readLong(deltas, pos);
                pos += 8;
                int length = readInt(deltas, pos);
                pos += 4;
                if (sourceOffset < 0 || sourceOffset + length > previous.length) {
                    throw new IOException("Entry delta for " + name + " points outside the old entry");
                }
                out.write(previous, (int) sourceOffset, length);
            } else if (tag == 0x02) {
                int length = readInt(deltas, pos);
                pos += 4;
                if (pos + length > end) throw new IOException("Entry delta for " + name + " is truncated");
                out.write(deltas, pos, length);
                pos += length;
            } else {
                throw new IOException("Unknown entry delta opcode " + tag);
            }
        }
        return out.toByteArray();
    }

    private static byte[] inflateRaw(byte[] source) throws IOException {
        Inflater inflater = new Inflater(true);
        try {
            inflater.setInput(source);
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream(source.length * 3);
            byte[] buffer = new byte[64 * 1024];
            while (!inflater.finished()) {
                int produced = inflater.inflate(buffer);
                if (produced == 0) {
                    if (inflater.needsInput() || inflater.needsDictionary()) {
                        throw new EOFException("Old APK entry ended early");
                    }
                }
                out.write(buffer, 0, produced);
            }
            return out.toByteArray();
        } catch (DataFormatException e) {
            throw new IOException("Old APK entry is not readable", e);
        } finally {
            inflater.end();
        }
    }

    /** Level 6, raw deflate: the same settings the build uses, so the bytes come out identical. */
    private static byte[] deflate(byte[] data) {
        Deflater deflater = new Deflater(6, true);
        try {
            deflater.setInput(data);
            deflater.finish();
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream(data.length / 2 + 64);
            byte[] buffer = new byte[64 * 1024];
            while (!deflater.finished()) {
                int produced = deflater.deflate(buffer);
                out.write(buffer, 0, produced);
            }
            return out.toByteArray();
        } finally {
            deflater.end();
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
            } else if (tag == 0x03) {
                pos += 2;                     // the size is unknown until the entry is rebuilt
            } else {
                break;
            }
        }
        return total;
    }

    private static byte[] inflateSection(byte[] source, int offset, int length, int[] consumed)
            throws IOException {
        byte[] data = new byte[length];
        Inflater inflater = new Inflater();
        try {
            inflater.setInput(source, offset, source.length - offset);
            int written = 0;
            while (written < length) {
                int produced = inflater.inflate(data, written, length - written);
                if (produced == 0) {
                    if (inflater.finished() || inflater.needsDictionary() || inflater.needsInput()) {
                        throw new EOFException("Patch section ended early");
                    }
                }
                written += produced;
            }
            consumed[0] = (source.length - offset) - inflater.getRemaining();
            return data;
        } catch (DataFormatException e) {
            throw new IOException("Patch section is not readable", e);
        } finally {
            inflater.end();
        }
    }

    private static int readInt(byte[] data, int offset) {
        return ((data[offset] & 0xFF) << 24) | ((data[offset + 1] & 0xFF) << 16)
                | ((data[offset + 2] & 0xFF) << 8) | (data[offset + 3] & 0xFF);
    }

    private static int readShort(byte[] data, int offset) {
        return ((data[offset] & 0xFF) << 8) | (data[offset + 1] & 0xFF);
    }

    private static long readLong(byte[] data, int offset) {
        long value = 0;
        for (int i = 0; i < 8; i++) {
            value = (value << 8) | (data[offset + i] & 0xFF);
        }
        return value;
    }
}
