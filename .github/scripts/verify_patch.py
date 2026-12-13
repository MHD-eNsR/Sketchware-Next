#!/usr/bin/env python3
"""Applies a published patch to the previous APK and proves it reproduces the new one.

The updater trusts patch-<from>-<to>.bin to rebuild the new APK byte for byte. A patch built
against the wrong base, or a manifest pointing at the wrong asset, would either waste a download
or leave a user with a broken install, so this check runs before anything is published.

Usage: verify_patch.py PATCH OLD_APK NEW_APK
Exit code 1 when the result does not match the new APK.
"""
import hashlib
import struct
import sys
import zlib


def apply_patch(patch_path, old_path):
    with open(patch_path, "rb") as handle:
        data = handle.read()
    if data[:5] != b"SWND1":
        raise SystemExit("not a Sketchware patch: %r" % data[:5])
    ops_len, literal_len = struct.unpack(">ii", data[5:13])
    # the two streams are zlib streams back to back; each section is inflated on its own
    ops_raw = zlib.decompressobj()
    ops = ops_raw.decompress(data[13:], ops_len)
    rest = ops_raw.unused_data
    literal_raw = zlib.decompressobj()
    literals = literal_raw.decompress(rest, literal_len)
    if len(ops) != ops_len:
        raise SystemExit("ops stream is %d bytes, header says %d" % (len(ops), ops_len))
    if len(literals) != literal_len:
        raise SystemExit("literal stream is %d bytes, header says %d" % (len(literals), literal_len))

    with open(old_path, "rb") as handle:
        old = handle.read()

    out = bytearray()
    op_at = 0
    lit_at = 0
    while op_at < len(ops):
        kind = ops[op_at]
        op_at += 1
        if kind == 1:
            offset, length = struct.unpack(">qi", ops[op_at:op_at + 12])
            op_at += 12
            out += old[offset:offset + length]
        elif kind == 2:
            (length,) = struct.unpack(">i", ops[op_at:op_at + 4])
            op_at += 4
            out += literals[lit_at:lit_at + length]
            lit_at += length
        else:
            raise SystemExit("unknown op %d at %d" % (kind, op_at - 1))
    return bytes(out)


def sha256(data):
    return hashlib.sha256(data).hexdigest()


def main(argv):
    if len(argv) != 4:
        print(__doc__)
        return 2
    patch_path, old_path, new_path = argv[1], argv[2], argv[3]
    rebuilt = apply_patch(patch_path, old_path)
    with open(new_path, "rb") as handle:
        expected = handle.read()
    if len(rebuilt) != len(expected):
        print("FAIL: the patch produced %d bytes, the APK is %d" % (len(rebuilt), len(expected)))
        return 1
    if sha256(rebuilt) != sha256(expected):
        print("FAIL: the patch produced a different APK (sha256 %s, expected %s)"
              % (sha256(rebuilt), sha256(expected)))
        return 1
    print("the patch reproduces %s exactly (%d bytes)" % (new_path, len(expected)))
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
