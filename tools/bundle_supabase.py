import os
import sys
import re
import zipfile
import shutil
import subprocess
import tempfile
from pathlib import Path

LIBS_ZIP = Path('app/src/main/assets/libs/libs.zip')
DEXS_ZIP = Path('app/src/main/assets/libs/dexs.zip')

# Everything the app already ships. Never re-add one of these: the other bundled libraries were
# compiled against these exact versions.
SKIP_PREFIXES = (
    'androidx.', 'com.google.android.material', 'com.google.firebase', 'com.google.android.gms',
    'org.jetbrains.kotlin:kotlin-stdlib', 'org.jetbrains.kotlin:kotlin-reflect',
    'org.jetbrains:annotations', 'com.squareup.okio', 'com.squareup.okhttp3',
    'org.jetbrains.kotlinx:kotlinx-coroutines-core', 'org.jetbrains.kotlinx:kotlinx-coroutines-android',
)
SKIP_ARTIFACT_SUFFIX = (
    '-iosarm64', '-iossimulatorarm64', '-iosx64', '-js', '-wasm-js', '-linuxx64', '-macosarm64',
    '-macosx64', '-mingwx64', '-tvosarm64', '-tvossimulatorarm64', '-tvosx64', '-watchosarm64',
    '-watchossimulatorarm64', '-watchosx64', '-android-debug',
)
HASH_SUFFIX = re.compile(r'-([0-9a-f]{40})$')


def run(cmd):
    print('+', ' '.join(str(c) for c in cmd))
    subprocess.run(cmd, check=True)


def normalize(name):
    return HASH_SUFFIX.sub('', name)


def library_name(path):
    """material-1.0.0 style name from a Maven artifact file."""
    stem = path.name
    for ext in ('.aar', '.jar'):
        if stem.endswith(ext):
            stem = stem[: -len(ext)]
    return normalize(f'{stem}-{path.parent.name}')


def unpack_aar(aar, target):
    target.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(aar) as z:
        for member in z.namelist():
            if member.startswith('classes.jar'):
                (target / 'classes.jar').write_bytes(z.read(member))
            elif member.startswith('res/'):
                dest = target / member
                dest.parent.mkdir(parents=True, exist_ok=True)
                dest.write_bytes(z.read(member))
            elif member in ('AndroidManifest.xml', 'R.txt', 'proguard.txt'):
                (target / member).write_bytes(z.read(member))


def unpack_jar(jar, target):
    target.mkdir(parents=True, exist_ok=True)
    shutil.copyfile(jar, target / 'classes.jar')


def dex(classes_jar, out_dex, d8):
    tmp = Path(tempfile.mkdtemp())
    run([d8, '--min-api', '26', '--output', str(tmp), str(classes_jar)])
    produced = tmp / 'classes.dex'
    if not produced.exists():
        raise SystemExit(f'd8 produced no classes.dex for {classes_jar}')
    shutil.copyfile(produced, out_dex)
    shutil.rmtree(tmp)


def main():
    resolved_list = Path(sys.argv[1])
    d8 = sys.argv[2]
    files = [Path(line.strip()) for line in resolved_list.read_text().splitlines() if line.strip()]

    with zipfile.ZipFile(LIBS_ZIP) as z:
        already = {n.split('/', 1)[0] for n in z.namelist()}

    work = Path('build/supabase-bundle')
    if work.exists():
        shutil.rmtree(work)
    (work / 'libs').mkdir(parents=True)
    (work / 'dexs').mkdir(parents=True)

    added, skipped = [], []
    for path in files:
        name = library_name(path)
        group = path.parent.parent.name
        coord = f'{group}:{name}'
        if name in already:
            skipped.append(f'{coord} (already bundled)')
            continue
        if any(coord.startswith(p) for p in SKIP_PREFIXES):
            skipped.append(f'{coord} (provided by the app)')
            continue
        if any(name.endswith(s) for s in SKIP_ARTIFACT_SUFFIX):
            skipped.append(f'{coord} (other platform variant)')
            continue
        target = work / 'libs' / name
        if path.suffix == '.aar':
            unpack_aar(path, target)
        else:
            unpack_jar(path, target)
        classes = target / 'classes.jar'
        if classes.exists():
            dex(classes, work / 'dexs' / f'{name}.dex', d8)
        already.add(name)
        added.append(name)

    print(f'prepared {len(added)} libraries, skipped {len(skipped)}')
    (work / 'added.txt').write_text('\n'.join(sorted(added)))
    (work / 'skipped.txt').write_text('\n'.join(sorted(skipped)))

    for archive, folder in ((LIBS_ZIP, work / 'libs'), (DEXS_ZIP, work / 'dexs')):
        with zipfile.ZipFile(archive, 'a', zipfile.ZIP_DEFLATED) as z:
            existing = set(z.namelist())
            for path in sorted(folder.rglob('*')):
                if path.is_dir():
                    continue
                arc = path.relative_to(folder).as_posix()
                if arc in existing:
                    continue
                z.write(path, arc)
        print('merged into', archive)


if __name__ == '__main__':
    main()
