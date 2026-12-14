#!/usr/bin/env python3
"""Builds the update manifest and the binary patch the app's updater consumes.

The patch is a byte-level delta: the new APK is described as "copy N bytes from the old APK at
offset X" plus a literal stream. Because it reproduces the new APK byte for byte, the result keeps
its APK signature; rebuilding a zip from changed entries would not.

Output, next to the APK in the release:
  update.json            versionCode, sha256 and size of the APK, the patch, and a bilingual changelog
  patch-<from>-<to>.bin  the binary delta

Usage: make_delta.py OLD_APK NEW_APK OUT_DIR FROM_VERSION TO_VERSION VERSION_NAME CHANGELOG_JSON

CHANGELOG_JSON is required and must hold a title and at least one item for every language
("ar" and "en"); the manifest is not written otherwise.
"""

import hashlib
import json
import os
import struct
import sys
import zlib

BLOCK = 512
STRIDE = 64  # overlapping index, so a shift inside the file still resyncs


def sha256(path):
    digest = hashlib.sha256()
    with open(path, "rb") as handle:
        for chunk in iter(lambda: handle.read(1 << 20), b""):
            digest.update(chunk)
    return digest.hexdigest()


LANGUAGES = ("ar", "en")


def validate_changelog(changelog):
    """A manifest with half the text is worse than a failed step, so refuse to write one.

    The app shows the changelog in the reader's language, so every release carries both. An empty
    title or an empty item list for either language means the caller forgot to supply it, and the
    update screen would come up blank in that language.
    """
    problems = []
    if not isinstance(changelog, dict):
        problems.append("the changelog is not a JSON object")
    else:
        for language in LANGUAGES:
            entry = changelog.get(language)
            if not isinstance(entry, dict):
                problems.append("%s: missing" % language)
                continue
            title = entry.get("title")
            if not isinstance(title, str) or not title.strip():
                problems.append("%s: empty title" % language)
            items = entry.get("items")
            if not isinstance(items, list) or not [item for item in items if str(item).strip()]:
                problems.append("%s: empty item list" % language)
    if problems:
        raise SystemExit(
            "Refusing to write update.json: the changelog is incomplete (%s).\n"
            "Every language (%s) needs a title and at least one item."
            % ("; ".join(problems), ", ".join(LANGUAGES)))


def build_patch(old_path, new_path):
    with open(old_path, "rb") as handle:
        old = handle.read()
    with open(new_path, "rb") as handle:
        new = handle.read()

    # Hash every block of the old file once, so matching is a dict lookup per block.
    index = {}
    for offset in range(0, len(old) - BLOCK + 1, STRIDE):
        index.setdefault(hashlib.blake2b(old[offset:offset + BLOCK], digest_size=8).digest(), []).append(offset)

    ops = bytearray()
    literals = bytearray()
    pending_literals = 0
    position = 0
    total = len(new)

    while position < total:
        block = new[position:position + BLOCK]
        if len(block) == BLOCK:
            candidates = index.get(hashlib.blake2b(block, digest_size=8).digest())
        else:
            candidates = None

        matched = None
        if candidates:
            for candidate in candidates:
                if old[candidate:candidate + BLOCK] == block:
                    matched = candidate
                    break

        if matched is None:
            # One literal byte at a time would be slow; collect until the next block that matches.
            literals.append(new[position])
            pending_literals += 1
            position += 1
            continue

        # Extend the match as far as the two files agree, then emit one copy op.
        length = BLOCK
        limit = min(total - position, len(old) - matched)
        while length + BLOCK <= limit and old[matched + length:matched + length + BLOCK] == new[position + length:position + length + BLOCK]:
            length += BLOCK
        while length < limit and old[matched + length] == new[position + length]:
            length += 1

        # Literals gathered since the last copy come first: the op stream is the output order.
        if pending_literals:
            ops.extend(b"\x02" + struct.pack(">i", pending_literals))
            pending_literals = 0

        ops.extend(b"\x01" + struct.pack(">qi", matched, length))
        position += length

    if pending_literals:
        ops.extend(b"\x02" + struct.pack(">i", pending_literals))

    # Literals are referenced in order; the op stream records their lengths only.
    ops_stream = zlib.compress(bytes(ops), 9)
    literal_stream = zlib.compress(bytes(literals), 9)

    header = b"SWND1" + struct.pack(">ii", len(ops), len(literals))
    return header + ops_stream + literal_stream, len(literals), total


def main():
    if len(sys.argv) < 7:
        print(__doc__)
        return 2

    old_apk, new_apk, out_dir = sys.argv[1], sys.argv[2], sys.argv[3]
    from_version, to_version, version_name = int(sys.argv[4]), int(sys.argv[5]), sys.argv[6]
    changelog = {}
    if len(sys.argv) > 7 and os.path.exists(sys.argv[7]):
        with open(sys.argv[7], encoding="utf-8") as handle:
            changelog = json.load(handle)
    # Before any APK work: a half-filled changelog fails here, not in someone's update screen.
    validate_changelog(changelog)

    os.makedirs(out_dir, exist_ok=True)
    new_sha = sha256(new_apk)
    new_size = os.path.getsize(new_apk)

    manifest = {
        "versionCode": to_version,
        "versionName": version_name,
        "sha256": new_sha,
        "size": new_size,
        "changelog": changelog,
    }

    if old_apk and os.path.exists(old_apk):
        patch_name = "patch-%d-%d.bin" % (from_version, to_version)
        patch_path = os.path.join(out_dir, patch_name)
        data, literal_bytes, total = build_patch(old_apk, new_apk)
        with open(patch_path, "wb") as handle:
            handle.write(data)
        manifest["patch"] = {
            "name": patch_name,
            "size": len(data),
            "sha256": sha256(patch_path),
            "fromVersionCode": from_version,
            # the exact build the patch was diffed against: a device holding a different APK with
            # the same versionCode cannot use this patch, and has to be told why
            "baseSha256": sha256(old_apk),
            "literalBytes": literal_bytes,
        }
        print("patch %s: %d bytes for a %d byte APK (%.1f%%)"
              % (patch_name, len(data), new_size, 100.0 * len(data) / max(1, new_size)))
    else:
        print("no previous APK to diff against; publishing the full APK only")

    with open(os.path.join(out_dir, "update.json"), "w", encoding="utf-8") as handle:
        json.dump(manifest, handle, ensure_ascii=False, indent=2)
    print("wrote update.json for versionCode", to_version)
    return 0


if __name__ == "__main__":
    sys.exit(main())
