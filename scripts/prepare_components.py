#!/usr/bin/env python3
"""Split the bundled library archives into a small core and downloadable component packs.

Sketchware Next 2 ships lean: the APK keeps only the libraries a fresh project needs to
build offline, and every other stack (Firebase, Play Services, Supabase, extra Kotlin,
media/UI extras) is published as a component pack that the app downloads on demand.

Inputs, both tracked in git and never rewritten in place by hand:
  app/src/main/assets/libs/libs.zip   one directory per library (classes.jar, res, manifest)
  app/src/main/assets/libs/dexs.zip   one pre-dexed <library>.dex per library

Outputs:
  dist/components/<id>.zip            one pack per optional group, laid out as
                                      libs/<library>/... and dexs/<library>.dex so the
                                      installer can extract both trees from one download
  dist/components.json                the manifest the app reads at runtime: id, version,
                                      size, sha256, the library names it provides, and the
                                      asset file name next to update.json

With --apply the two tracked archives are rewritten to contain the core set only, which is
what makes the release APK smaller. The stripped originals are kept under
dist/original/ so the split can be recomputed without re-cloning.

Usage:
  python3 scripts/prepare_components.py --report          # print the split, write nothing
  python3 scripts/prepare_components.py                   # write dist/ packs and manifest
  python3 scripts/prepare_components.py --apply           # also strip the tracked archives
"""

import argparse
import hashlib
import json
import os
import re
import shutil
import sys
import zipfile
from datetime import datetime, timezone

REPO = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
LIBS_ZIP = os.path.join(REPO, "app", "src", "main", "assets", "libs", "libs.zip")
DEXS_ZIP = os.path.join(REPO, "app", "src", "main", "assets", "libs", "dexs.zip")
DIST = os.path.join(REPO, "dist")
PACKS = os.path.join(DIST, "components")
ORIGINAL = os.path.join(DIST, "original")

SCHEMA = 1
# The manifest version is bumped by hand when a pack's contents change in a way that must
# invalidate what users already installed. Keep it in step with the app's versionName.
MANIFEST_VERSION = 1

# Ordered rules, first match wins. Everything that matches CORE stays inside the APK.
CORE_PREFIXES = (
    "activity-",
    "annotation",
    "annotations-",
    "appcompat",
    "browser-1.4.0",
    "collection-jvm",
    "concurrent-futures",
    "constraintlayout",
    "coordinatorlayout",
    "core-",
    "cursoradapter",
    "customview",
    "datastore",
    "documentfile",
    "drawerlayout",
    "dynamicanimation",
    "emoji2",
    "error_prone_annotations",
    "exifinterface",
    "fragment-",
    "graphics-shapes",
    "interpolator",
    "jspecify",
    "kotlin-stdlib",
    "legacy-support",
    "lifecycle-",
    "loader-",
    "localbroadcastmanager",
    "lottie-",
    "material-",
    "media-1",
    "multidex",
    "recyclerview",
    "savedstate",
    "slidingpanelayout",
    "startup-runtime",
    "swiperefreshlayout",
    "tracing-",
    "transition-",
    "vectordrawable",
    "versionedparcelable",
    "viewpager",
)

GROUPS = (
    (
        "firebase",
        "Firebase",
        ("firebase-",),
    ),
    (
        "playservices",
        "Play Services",
        ("play-services-", "user-messaging-platform"),
    ),
    (
        "supabase",
        "Supabase and Ktor",
        (
            "supabase-",
            "postgrest-",
            "auth-kt",
            "ktor-",
            "kaml-",
            "snakeyaml",
            "cryptography-",
            "multiplatform-settings",
            "kermit-",
            "transport-",
            "config-1",
            "http-legacy-android",
            "urlencoder-lib",
            "slf4j-api",
        ),
    ),
    (
        "kotlin",
        "Kotlin extras",
        ("kotlin-reflect", "kotlinx-"),
    ),
)

# Anything left over lands here rather than being dropped silently.
FALLBACK_GROUP = ("extras", "Media and UI extras")

FIXED_DATE = (2026, 1, 1, 0, 0, 0)


def classify(library):
    for prefix in CORE_PREFIXES:
        if library.startswith(prefix):
            return "core"
    for group_id, _, prefixes in GROUPS:
        for prefix in prefixes:
            if library.startswith(prefix):
                return group_id
    return FALLBACK_GROUP[0]


BUILT_IN_LIBRARIES_JAVA = os.path.join(
    REPO, "app", "src", "main", "java", "mod", "jbk", "build", "BuiltInLibraries.java"
)


def parse_builtin_graph(path):
    """Read the declared built-in libraries and their transitive dependencies from app source.

    The app already knows, per library, exactly which other libraries it pulls in. Using that
    graph instead of guessing keeps the core set closed: a fresh project must be able to build
    with nothing downloaded.
    """
    source = open(path, encoding="utf-8").read()
    constants = dict(re.findall(r'public static String (\w+) = "([^"]+)";', source))
    graph = {}
    for match in re.finditer(r"new BuiltInLibrary\(", source):
        start = match.end() - 1
        depth = 0
        body = None
        for index in range(start, len(source)):
            char = source[index]
            if char == "(":
                depth += 1
            elif char == ")":
                depth -= 1
                if depth == 0:
                    body = source[start + 1:index]
                    break
        if body is None:
            continue
        head = body.split(",")[0].strip()
        name = constants.get(head, head.strip('"'))
        deps = set()
        dep_list = re.search(r"List\.of\(([^)]*)\)", body)
        if dep_list:
            for item in dep_list.group(1).split(","):
                item = item.strip()
                if not item:
                    continue
                deps.add(constants.get(item, item.strip('"')))
        graph.setdefault(name, set()).update(deps)
    return graph


def close_core(assignment, graph):
    """Move any library a core library depends on into core, and report what was pulled in."""
    pulled = []
    changed = True
    while changed:
        changed = False
        for library in list(assignment):
            if assignment[library] != "core":
                continue
            for dep in sorted(graph.get(library, ())):
                if dep in assignment and assignment[dep] != "core":
                    assignment[dep] = "core"
                    pulled.append((dep, library))
                    changed = True
    return pulled


def group_titles():
    titles = {group_id: title for group_id, title, _ in GROUPS}
    titles[FALLBACK_GROUP[0]] = FALLBACK_GROUP[1]
    return titles


def read_archive(path):
    """Return {library: [(entry_name, bytes)]} for an archive laid out one directory per library."""
    libraries = {}
    with zipfile.ZipFile(path) as archive:
        for info in archive.infolist():
            if info.is_dir():
                continue
            library = info.filename.split("/")[0]
            libraries.setdefault(library, []).append((info.filename, archive.read(info)))
    return libraries


def read_dex_archive(path):
    libraries = {}
    with zipfile.ZipFile(path) as archive:
        for info in archive.infolist():
            if info.is_dir() or not info.filename.endswith(".dex"):
                continue
            library = info.filename[: -len(".dex")]
            libraries.setdefault(library, []).append((info.filename, archive.read(info)))
    return libraries


def write_zip(path, entries):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    tmp = path + ".tmp"
    with zipfile.ZipFile(tmp, "w", zipfile.ZIP_DEFLATED, compresslevel=9) as archive:
        for name in sorted(entries):
            info = zipfile.ZipInfo(name, date_time=FIXED_DATE)
            info.compress_type = zipfile.ZIP_DEFLATED
            info.external_attr = 0o644 << 16
            archive.writestr(info, entries[name])
    os.replace(tmp, path)


def sha256_of(path):
    digest = hashlib.sha256()
    with open(path, "rb") as handle:
        for chunk in iter(lambda: handle.read(1 << 20), b""):
            digest.update(chunk)
    return digest.hexdigest()


def human(num_bytes):
    return "%.1f MB" % (num_bytes / 1_000_000.0)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--report", action="store_true", help="print the split and write nothing")
    parser.add_argument("--apply", action="store_true", help="rewrite the tracked archives to core only")
    parser.add_argument("--base-url", default="https://github.com/MHD-eNsR/Sketchware-Next/releases/latest/download/",
                        help="download base the app resolves pack names against")
    args = parser.parse_args()

    for path in (LIBS_ZIP, DEXS_ZIP):
        if not os.path.exists(path):
            sys.exit("missing input: %s" % path)

    libs = read_archive(LIBS_ZIP)
    dexs = read_dex_archive(DEXS_ZIP)

    graph = parse_builtin_graph(BUILT_IN_LIBRARIES_JAVA)
    assignment = {}
    for library in set(libs) | set(dexs):
        assignment[library] = classify(library)
    pulled = close_core(assignment, graph)

    lib_groups = {}
    dex_groups = {}
    for library in libs:
        lib_groups.setdefault(assignment[library], []).append(library)
    for library in dexs:
        dex_groups.setdefault(assignment[library], []).append(library)

    if pulled:
        print("pulled %d libraries into core because a core library depends on them:" % len(pulled))
        for library, needed_by in pulled:
            print("  %-45s needed by %s" % (library, needed_by))

    def payload_size(library, table):
        return sum(len(data) for _, data in table[library])

    core_libs = sorted(lib_groups.get("core", []))
    core_dexs = sorted(dex_groups.get("core", []))
    core_bytes = sum(payload_size(lib, libs) for lib in core_libs)
    core_dex_bytes = sum(payload_size(lib, dexs) for lib in core_dexs)

    print("libraries: %d total, %d core, %d optional" % (len(libs), len(core_libs), len(libs) - len(core_libs)))
    print("core payload: %s of jars, %s of dex" % (human(core_bytes), human(core_dex_bytes)))

    titles = group_titles()
    plan = []
    for group_id in sorted(set(list(lib_groups) + list(dex_groups))):
        if group_id == "core":
            continue
        members = sorted(set(lib_groups.get(group_id, [])) | set(dex_groups.get(group_id, [])))
        payload = sum(payload_size(lib, libs) for lib in lib_groups.get(group_id, []))
        payload += sum(payload_size(lib, dexs) for lib in dex_groups.get(group_id, []))
        plan.append((group_id, titles.get(group_id, group_id), members, payload))

    # Cross-pack dependencies: a pack must declare the other packs it needs, so one tap can
    # install everything a project requires without the user hunting for it.
    group_of = {library: assignment[library] for library in assignment}
    requires = {}
    for library, group in group_of.items():
        if group == "core":
            continue
        for dep in graph.get(library, ()):
            dep_group = group_of.get(dep)
            if dep_group and dep_group not in ("core", group):
                requires.setdefault(group, set()).add(dep_group)

    plan.sort(key=lambda item: -item[3])
    for group_id, title, members, payload in plan:
        print("  %-12s %-22s %3d libs  %8s raw  requires %s"
              % (group_id, title, len(members), human(payload), sorted(requires.get(group_id, ())) or "-"))
    print("coverage: %d libraries, %d in packs, %d core" % (
        len(assignment), len(assignment) - len(core_libs), len(core_libs)))

    if args.report:
        for group_id, title, members, payload in plan:
            print("\n[%s] %s" % (group_id, title))
            for name in members:
                print("   ", name)
        return

    os.makedirs(PACKS, exist_ok=True)
    os.makedirs(ORIGINAL, exist_ok=True)
    for source in (LIBS_ZIP, DEXS_ZIP):
        backup = os.path.join(ORIGINAL, os.path.basename(source))
        if not os.path.exists(backup):
            shutil.copy2(source, backup)

    components = []
    for group_id, title, members, payload in plan:
        entries = {}
        for library in lib_groups.get(group_id, []):
            for name, data in libs[library]:
                entries["libs/" + name] = data
        for library in dex_groups.get(group_id, []):
            for name, data in dexs[library]:
                entries["dexs/" + name] = data
        if not entries:
            continue
        pack_id = "libs-%s" % group_id
        pack_path = os.path.join(PACKS, pack_id + ".zip")
        write_zip(pack_path, entries)
        components.append({
            "id": pack_id,
            "title": title,
            "kind": "libraries",
            "file": pack_id + ".zip",
            "url": args.base_url + pack_id + ".zip",
            "size": os.path.getsize(pack_path),
            "sha256": sha256_of(pack_path),
            "provides": members,
            "requires": sorted("libs-" + dep for dep in requires.get(group_id, ())),
        })
        print("wrote %s (%s, %d libraries)" % (pack_id + ".zip", human(os.path.getsize(pack_path)), len(members)))

    manifest = {
        "schema": SCHEMA,
        "version": MANIFEST_VERSION,
        "generatedAt": datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
        "components": components,
    }
    manifest_path = os.path.join(DIST, "components.json")
    with open(manifest_path, "w", encoding="utf-8") as handle:
        json.dump(manifest, handle, indent=2, sort_keys=True)
        handle.write("\n")
    print("wrote dist/components.json with %d components" % len(components))

    if args.apply:
        core_lib_entries = {}
        for library in core_libs:
            for name, data in libs[library]:
                core_lib_entries[name] = data
        write_zip(LIBS_ZIP, core_lib_entries)
        core_dex_entries = {}
        for library in core_dexs:
            for name, data in dexs[library]:
                core_dex_entries[name] = data
        write_zip(DEXS_ZIP, core_dex_entries)
        print("stripped %s to %s" % (os.path.basename(LIBS_ZIP), human(os.path.getsize(LIBS_ZIP))))
        print("stripped %s to %s" % (os.path.basename(DEXS_ZIP), human(os.path.getsize(DEXS_ZIP))))


if __name__ == "__main__":
    main()
