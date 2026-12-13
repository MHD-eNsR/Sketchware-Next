#!/usr/bin/env python3
"""SWND2: a per-entry, decompressed delta for the updater.

Why the old format was 21 MB: a dex that changes by a few bytes re-deflates into a completely
different stream, so a byte delta over the finished APK has to ship that whole entry again. Here the
comparison happens on the *uncompressed* entry, where the change is usually tiny, and the changed
entries are recompressed on the device with the same deflate the build used (level 6, raw), which
reproduces the published bytes exactly. Everything the applier writes is therefore the same byte for
byte, so the APK keeps its signature.

Layout:
  "SWND2"
  u32 entry_count, u32 op_count, u32 literal_count, u32 delta_count
  per entry: u16 name_len, name, u32 new_size, u32 new_crc, u32 delta_len
  u32 ops_len, u32 literal_len, u32 entry_len
  ops (zlib), literals (zlib), entry deltas (zlib)

Ops over the output file:
  0x01 copy       i64 offset in the old file, i32 length
  0x02 literal    i32 length
  0x03 recompress u16 entry index
Entry deltas use the same 0x01/0x02 ops, but over the old entry's uncompressed bytes.
"""
import hashlib
import struct
import sys
import zipfile
import zlib

BLOCK = 512
STRIDE = 64


def block_hash(data, off):
    return hashlib.blake2b(data[off:off + BLOCK], digest_size=8).digest()


def make_index(data):
    index = {}
    for off in range(0, len(data) - BLOCK + 1, STRIDE):
        index.setdefault(block_hash(data, off), []).append(off)
    return index


def delta_ops(old, new, index):
    """Ops that rebuild `new` from `old`, given an index of `old`."""
    ops = []
    pending = bytearray()
    pos = 0
    total = len(new)
    while pos < total:
        hit = None
        if pos + BLOCK <= total:
            for cand in index.get(block_hash(new, pos), ()):
                if old[cand:cand + BLOCK] == new[pos:pos + BLOCK]:
                    hit = cand
                    break
        if hit is None:
            pending.append(new[pos])
            pos += 1
            continue
        length = BLOCK
        limit = min(total - pos, len(old) - hit)
        while length < limit and old[hit + length] == new[pos + length]:
            length += 1
        if pending:
            ops.append((2, bytes(pending)))
            pending.clear()
        ops.append((1, hit, length))
        pos += length
    if pending:
        ops.append((2, bytes(pending)))
    return ops


def encode_ops(ops):
    out = bytearray()
    for op in ops:
        if op[0] == 1:
            out.extend(b"\x01" + struct.pack(">qi", op[1], op[2]))
        elif op[0] == 2:
            out.extend(b"\x02" + struct.pack(">i", len(op[1])))
        else:
            out.extend(b"\x03" + struct.pack(">H", op[1]))
    return bytes(out)


def encode_ops_inline(ops):
    """Entry deltas carry their literals inline, so they need no separate stream."""
    out = bytearray()
    for op in ops:
        if op[0] == 1:
            out.extend(b"\x01" + struct.pack(">qi", op[1], op[2]))
        else:
            out.extend(b"\x02" + struct.pack(">i", len(op[1])) + op[1])
    return bytes(out)


def data_ranges(path):
    """name -> (data_offset, data_length) as stored in the file."""
    out = {}
    with zipfile.ZipFile(path) as zf:
        for info in zf.infolist():
            with open(path, "rb") as handle:
                handle.seek(info.header_offset)
                header = handle.read(30)
                name_len, extra_len = struct.unpack("<HH", header[26:30])
                out[info.filename] = (info.header_offset + 30 + name_len + extra_len, info.compress_size)
    return out


def build(old_path, new_path, verbose=True):
    with open(old_path, "rb") as handle:
        old = handle.read()
    with open(new_path, "rb") as handle:
        new = handle.read()
    old_ranges = data_ranges(old_path)
    new_ranges = data_ranges(new_path)
    file_index = make_index(old)

    ops = []
    literals = bytearray()
    entries = []

    def emit(region_start, region_end):
        if region_end <= region_start:
            return
        for op in delta_ops(old, new[region_start:region_end], file_index):
            if op[0] == 1:
                ops.append((1, op[1], op[2]))
            else:
                literals.extend(op[1])
                ops.append((2, op[1]))

    with zipfile.ZipFile(old_path) as zo, zipfile.ZipFile(new_path) as zn:
        old_meta = {i.filename: (i.CRC, i.file_size, i.compress_type) for i in zo.infolist()}
        cursor = 0
        for info in zn.infolist():
            start, length = new_ranges[info.filename]
            emit(cursor, start)                      # local headers, gaps, everything between entries
            meta = old_meta.get(info.filename)
            unchanged = meta is not None and meta[0] == info.CRC and meta[1] == info.file_size
            if unchanged:
                ops.append((1, old_ranges[info.filename][0], length))
            elif info.compress_type == zipfile.ZIP_DEFLATED:
                old_raw = zo.read(info.filename) if info.filename in old_meta else b""
                new_raw = zn.read(info.filename)
                compressor = zlib.compressobj(6, zlib.DEFLATED, -15)
                trial = compressor.compress(new_raw) + compressor.flush()
                if trial != new[start:start + length]:
                    # this entry was not deflated the way the applier would, so ship its bytes instead
                    # of guessing: correctness first, and the matcher still finds copies inside it
                    emit(start, start + length)
                else:
                    entry_ops = delta_ops(old_raw, new_raw, make_index(old_raw))
                    entries.append((info.filename, info.file_size, info.CRC, encode_ops_inline(entry_ops)))
                    ops.append((3, len(entries) - 1))
            else:
                emit(start, start + length)          # stored: the file matcher handles the bytes
            cursor = start + length
        emit(cursor, len(new))                       # central directory, signing block, EOCD

    literal_bytes = bytes(literals)
    deltas = b"".join(e[3] for e in entries)
    header = bytearray(b"SWND2")
    header.extend(struct.pack(">IIII", len(entries), len(ops), len(literal_bytes), len(deltas)))
    for name, size, crc, delta in entries:
        encoded = name.encode()
        header.extend(struct.pack(">H", len(encoded)) + encoded)
        header.extend(struct.pack(">III", size, crc, len(delta)))
    ops_stream = zlib.compress(encode_ops(ops), 9)
    literal_stream = zlib.compress(literal_bytes, 9)
    entry_stream = zlib.compress(deltas, 9)
    patch = bytes(header) + struct.pack(">III", len(ops_stream), len(literal_stream), len(entry_stream)) \
        + ops_stream + literal_stream + entry_stream
    if verbose:
        print("SWND2 patch %d bytes: %d recompressed entries, ops %d, literals %d (%d packed), deltas %d (%d packed)"
              % (len(patch), len(entries), len(ops_stream), len(literal_bytes), len(literal_stream),
                 len(deltas), len(entry_stream)))
    return patch


def reconstruct(old_path, patch):
    assert patch[:5] == b"SWND2", "not a SWND2 patch"
    pos = 5
    entry_count, _, _, _ = struct.unpack(">IIII", patch[pos:pos + 16])
    pos += 16
    entries = []
    for _ in range(entry_count):
        name_len = struct.unpack(">H", patch[pos:pos + 2])[0]
        pos += 2
        name = patch[pos:pos + name_len].decode()
        pos += name_len
        size, crc, delta_len = struct.unpack(">III", patch[pos:pos + 12])
        pos += 12
        entries.append({"name": name, "size": size, "crc": crc, "delta_len": delta_len})
    ops_len, lit_len, ent_len = struct.unpack(">III", patch[pos:pos + 12])
    pos += 12
    ops_raw = zlib.decompress(patch[pos:pos + ops_len])
    literals = zlib.decompress(patch[pos + ops_len:pos + ops_len + lit_len])
    deltas = zlib.decompress(patch[pos + ops_len + lit_len:pos + ops_len + lit_len + ent_len])

    offset = 0
    for entry in entries:
        entry["delta"] = deltas[offset:offset + entry["delta_len"]]
        offset += entry["delta_len"]

    with open(old_path, "rb") as handle:
        old = handle.read()
    with zipfile.ZipFile(old_path) as zo:
        old_raw = {i.filename: zo.read(i.filename)
                   for i in zo.infolist() if i.compress_type == zipfile.ZIP_DEFLATED}

    def apply_entry(entry):
        base = old_raw.get(entry["name"], b"")
        out = bytearray()
        ops = entry["delta"]
        i = 0
        while i < len(ops):
            code = ops[i]
            i += 1
            if code == 1:
                off, length = struct.unpack(">qi", ops[i:i + 12])
                i += 12
                out.extend(base[off:off + length])
            else:
                length = struct.unpack(">i", ops[i:i + 4])[0]
                i += 4
                out.extend(ops[i:i + length])
                i += length
        return bytes(out)

    out = bytearray()
    i = 0
    lit_pos = 0
    while i < len(ops_raw):
        code = ops_raw[i]
        i += 1
        if code == 1:
            off, length = struct.unpack(">qi", ops_raw[i:i + 12])
            i += 12
            out.extend(old[off:off + length])
        elif code == 2:
            length = struct.unpack(">i", ops_raw[i:i + 4])[0]
            i += 4
            out.extend(literals[lit_pos:lit_pos + length])
            lit_pos += length
        else:
            idx = struct.unpack(">H", ops_raw[i:i + 2])[0]
            i += 2
            raw = apply_entry(entries[idx])
            compressor = zlib.compressobj(6, zlib.DEFLATED, -15)
            out.extend(compressor.compress(raw) + compressor.flush())
    return bytes(out)


if __name__ == "__main__":
    old_apk, new_apk = sys.argv[1], sys.argv[2]
    patch = build(old_apk, new_apk)
    with open("/tmp/swnd2.bin", "wb") as handle:
        handle.write(patch)
    rebuilt = reconstruct(old_apk, patch)
    want = open(new_apk, "rb").read()
    same = hashlib.sha256(rebuilt).hexdigest() == hashlib.sha256(want).hexdigest()
    print("rebuilt %d bytes, expected %d, identical: %s" % (len(rebuilt), len(want), same))
    if not same:
        for i in range(min(len(rebuilt), len(want))):
            if rebuilt[i] != want[i]:
                print("first difference at byte %d" % i)
                break
