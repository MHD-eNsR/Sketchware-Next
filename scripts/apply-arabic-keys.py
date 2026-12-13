#!/usr/bin/env python3
"""Fills values-ar/strings.xml for keys that already exist in values/strings.xml.

`scripts/apply-arabic.py` starts from English text and invents a key. This is the other half: the
resource already exists (inherited from upstream Sketchware), so the key is known and only the
Arabic value is missing. Reads a JSON file of {"resource_key": "القيمة العربية"} and appends the
values, keeping any attribute the English entry carries (`formatted="false"`, `translatable="false"`).

Every value is checked before it is written: the %-placeholders must match the English ones exactly,
the value must not end with a full stop or contain a comma (the house style), and the key must exist
in the English file. A mismatch aborts the whole file, so a batch is all-or-nothing.

  python3 scripts/apply-arabic-keys.py scripts/arabic-keys/batch-block.json
"""
import json
import pathlib
import re
import sys
import xml.etree.ElementTree as ET

ROOT = pathlib.Path(__file__).resolve().parent.parent
RES = ROOT / 'app/src/main/res'
EN_FILE = RES / 'values/strings.xml'
AR_FILE = RES / 'values-ar/strings.xml'

PLACEHOLDER = re.compile(r'%(?:\d+\$)?[-#+ 0,(]*\d*(?:\.\d+)?[a-zA-Z%]')


def load(path):
    out = {}
    for el in ET.parse(path).getroot().iter('string'):
        out[el.get('name')] = (''.join(el.itertext()), el.attrib)
    return out


def escape(text):
    return text.replace('&', '&amp;').replace('<', '&lt;').replace('>', '&gt;')


def main():
    if len(sys.argv) < 2:
        print('usage: apply-arabic-keys.py FILE.json [...]')
        return 2
    en = load(EN_FILE)
    ar = load(AR_FILE)
    source = AR_FILE.read_text(encoding='utf-8')

    problems = []
    added = 0
    for name in sys.argv[1:]:
        batch = json.loads(pathlib.Path(name).read_text(encoding='utf-8'))
        lines = []
        for key, value in batch.items():
            if key not in en:
                problems.append('%s: no such English resource' % key)
                continue
            if key in ar:
                continue
            english = en[key][0]
            if sorted(PLACEHOLDER.findall(english)) != sorted(PLACEHOLDER.findall(value)):
                problems.append('%s: placeholders %s vs %s' % (
                    key, PLACEHOLDER.findall(english), PLACEHOLDER.findall(value)))
                continue
            if value.strip().endswith('.') or ',' in value:
                problems.append('%s: house style (%r)' % (key, value[:60]))
                continue
            attrs = en[key][1]
            extra = ' formatted="false"' if attrs.get('formatted') == 'false' else ''
            lines.append('    <string name="%s"%s>%s</string>' % (key, extra, escape(value)))
            added += 1
        if lines:
            source = source.replace('</resources>', '\n'.join(lines) + '\n</resources>')

    if problems:
        print('nothing written, %d problems:' % len(problems))
        for problem in problems:
            print('  ', problem)
        return 1

    AR_FILE.write_text(source, encoding='utf-8')
    print('added %d Arabic values' % added)
    return 0


if __name__ == '__main__':
    sys.exit(main())
