#!/usr/bin/env python3
"""Localizes the text drawn inside blocks: the "spec" string of every palette block.

A block's label is its spec - the words with %m./%s/%d/%b tokens where the dropdowns and the
parameters go. The Java a block generates comes from the separate "code" field, never from the spec,
so translating the words cannot change what gets compiled. The tokens are what the block editor
splits the spec on, so they are checked here and have to match exactly, token for token.

Reads a JSON file of {"English spec": "المواصفة بالعربي"} and rewrites
`hashMap.put("spec", "English spec")` into `hashMap.put("spec", Helper.getResString(R.string.x))`,
adding the English and Arabic values to the two string files.

  python3 scripts/localize-block-specs.py scripts/arabic-keys/specs-1.json
"""
import json
import pathlib
import re
import sys
import xml.etree.ElementTree as ET

ROOT = pathlib.Path(__file__).resolve().parent.parent
RES = ROOT / 'app/src/main/res'
JAVA = ROOT / 'app/src/main/java'
EN_FILE = RES / 'values/strings.xml'
AR_FILE = RES / 'values-ar/strings.xml'
TARGETS = [JAVA / 'mod/hilal/saif/blocks/BlocksHandler.java',
           JAVA / 'sketchware/plus/blocks/ExtraBlocks.java']
SPEC = re.compile(r'("spec2?"\s*,\s*)"((?:[^"\\]|\\.)*)"')
TOKEN = re.compile(r'%[msdb]')


def slug(text):
    return re.sub(r'[^a-z0-9]+', '_', text.lower()).strip('_')[:48] or 'spec'


def escape(text):
    # aapt2 refuses an unescaped apostrophe, and treats it as opening a quoted section
    return (text.replace('&', '&amp;').replace('<', '&lt;').replace('>', '&gt;')
                .replace("'", "\\'"))


def keys(path):
    return set(re.findall(r'<string name="([^"]+)"', path.read_text(encoding='utf-8')))


def main():
    if len(sys.argv) < 2:
        print('usage: localize-block-specs.py FILE.json [...]')
        return 2
    mapping = {}
    for name in sys.argv[1:]:
        mapping.update(json.loads(pathlib.Path(name).read_text(encoding='utf-8')))

    problems = []
    for english, arabic in mapping.items():
        if sorted(TOKEN.findall(english)) != sorted(TOKEN.findall(arabic)):
            problems.append('%r: tokens %s vs %s' % (english[:60], TOKEN.findall(english),
                                                     TOKEN.findall(arabic)))
        if arabic.strip().endswith('.') or ',' in arabic:
            problems.append('%r: house style' % arabic[:60])
    if problems:
        print('nothing written, %d problems:' % len(problems))
        for problem in problems:
            print('  ', problem)
        return 1

    key_for = {}
    used = set()
    for english in mapping:
        base = 'ui_spec_' + slug(english)
        key = base
        n = 2
        while key in used:
            key = '%s_%d' % (base, n)
            n += 1
        used.add(key)
        key_for[english] = key

    en_have, ar_have = keys(EN_FILE), keys(AR_FILE)
    en_new, ar_new = [], []
    for english, arabic in mapping.items():
        key = key_for[english]
        if key not in en_have:
            en_new.append('    <string name="%s" formatted="false">%s</string>' % (key, escape(english)))
        if key not in ar_have:
            ar_new.append('    <string name="%s" formatted="false">%s</string>' % (key, escape(arabic)))

    if en_new:
        text = EN_FILE.read_text(encoding='utf-8')
        EN_FILE.write_text(text.replace('</resources>', '\n'.join(en_new) + '\n</resources>'), encoding='utf-8')
    if ar_new:
        text = AR_FILE.read_text(encoding='utf-8')
        AR_FILE.write_text(text.replace('</resources>', '\n'.join(ar_new) + '\n</resources>'), encoding='utf-8')

    rewritten = 0
    unmapped = set()
    for path in TARGETS:
        source = path.read_text(encoding='utf-8')
        original = source

        def swap(match):
            nonlocal rewritten
            english = match.group(2)
            key = key_for.get(english)
            if not key:
                unmapped.add(english)
                return match.group(0)
            rewritten += 1
            return '%sHelper.getResString(R.string.%s)' % (match.group(1), key)

        source = SPEC.sub(swap, source)
        if source != original and 'import mod.hey.studios.util.Helper;' not in source:
            source = source.replace('import ', 'import mod.hey.studios.util.Helper;\nimport ', 1)
        if source != original and 'import sketchware.next.R;' not in source:
            source = source.replace('import ', 'import sketchware.next.R;\nimport ', 1)
        if source != original:
            path.write_text(source, encoding='utf-8')

    print('specs translated: %d | resources added: %d | still English: %d'
          % (rewritten, len(en_new), len(unmapped)))
    return 0


if __name__ == '__main__':
    sys.exit(main())
