#!/usr/bin/env python3
"""Builds the per-entry patch and adds it to the manifest the app already has.

Usage: make_delta2.py OLD_APK NEW_APK OUT_DIR FROM_VERSION TO_VERSION

Writes out/patch2-<from>-<to>.bin and merges a "patch2" object into out/update.json, next to the
"patch" the older app versions use. Nothing here replaces the old patch: a phone running a build
without DeltaPatcherV2 only understands "patch", so both have to be published.
"""
import hashlib
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import delta2  # noqa: E402


def sha256(path):
    digest = hashlib.sha256()
    with open(path, "rb") as handle:
        for chunk in iter(lambda: handle.read(1 << 20), b""):
            digest.update(chunk)
    return digest.hexdigest()


def main():
    if len(sys.argv) < 6:
        print(__doc__)
        return 2
    old_apk, new_apk, out_dir = sys.argv[1], sys.argv[2], sys.argv[3]
    from_version, to_version = int(sys.argv[4]), int(sys.argv[5])
    manifest_path = os.path.join(out_dir, "update.json")
    if not os.path.exists(manifest_path):
        print("no update.json in %s: make_delta.py has to run first" % out_dir)
        return 1

    patch_name = "patch2-%d-%d.bin" % (from_version, to_version)
    patch_path = os.path.join(out_dir, patch_name)
    patch = delta2.build(old_apk, new_apk)
    with open(patch_path, "wb") as handle:
        handle.write(patch)

    with open(manifest_path, encoding="utf-8") as handle:
        manifest = json.load(handle)
    manifest["patch2"] = {
        "name": patch_name,
        "size": len(patch),
        "sha256": sha256(patch_path),
        "fromVersionCode": from_version,
        "baseSha256": sha256(old_apk),
    }
    with open(manifest_path, "w", encoding="utf-8") as handle:
        json.dump(manifest, handle, ensure_ascii=False, indent=2)
    old = manifest.get("patch", {}).get("size", 0)
    print("patch2 %s: %d bytes (the whole-file patch is %d bytes)" % (patch_name, len(patch), old))
    return 0


if __name__ == "__main__":
    sys.exit(main())
