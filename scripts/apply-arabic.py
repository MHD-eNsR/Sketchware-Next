#!/usr/bin/env python3
"""Moves hardcoded English UI text into resources and fills in the Arabic values.

Reads scripts/arabic-map.json:  { "English text": "النص العربي", ... }

For every mapping it
  * adds <string name="ui_<slug>">English</string> to values/strings.xml (once),
  * adds the Arabic value to values-ar/strings.xml,
  * rewrites layout/menu XML literals to @string/ui_<slug>,
  * rewrites Java/Kotlin literals in UI calls to the resource id (or getString/Helper where the
    call needs a CharSequence).

Run with --dry-run to see what would change.
"""
import json
import pathlib
import re
import sys
import xml.etree.ElementTree as ET

ROOT = pathlib.Path(__file__).resolve().parent.parent
RES = ROOT / 'app/src/main/res'
JAVA = ROOT / 'app/src/main/java'
MAP_FILE = ROOT / 'scripts/arabic-map.json'
EN_FILE = RES / 'values/strings.xml'
AR_FILE = RES / 'values-ar/strings.xml'
ANDROID = '{http://schemas.android.com/apk/res/android}'
APP = '{http://schemas.android.com/apk/res-auto}'
TEXT_ATTRS = ['text', 'hint', 'title', 'summary', 'contentDescription', 'tooltipText', 'label',
              'dialogTitle', 'dialogMessage', 'textOn', 'textOff', 'message']

# Java calls that accept a string resource id directly.
ID_METHODS = ('setText', 'setHint', 'setTitle', 'setSubtitle', 'setMessage', 'setSummary',
              'setPositiveButton', 'setNegativeButton', 'setNeutralButton', 'setContentDescription',
              'setLabel', 'setTooltipText', 'setError', 'setTitleText')
ACTIVITY_HINTS = ('extends AppCompatActivity', 'extends BaseAppCompatActivity', 'extends Activity',
                  'extends Fragment', 'extends DialogFragment', 'extends BottomSheetDialogFragment',
                  'extends BaseFragment')


def slug(text):
    out = re.sub(r'[^a-z0-9]+', '_', text.lower()).strip('_')
    return out[:48] or 'text'


def escape_xml(text):
    text = text.replace('&', '&amp;').replace('<', '&lt;').replace('>', '&gt;')
    text = text.replace('"', '\\"')
    text = text.replace("'", "\\'")
    return text


def existing_keys(path):
    return set(re.findall(r'<string name="([^"]+)"', path.read_text(encoding='utf-8')))


def main():
    dry = '--dry-run' in sys.argv
    mapping = json.loads(MAP_FILE.read_text(encoding='utf-8'))
    if not mapping:
        print('map is empty')
        return 0

    key_for = {}
    used = set()
    for text in mapping:
        base = 'ui_' + slug(text)
        key, n = base, 2
        while key in used:
            key = '%s_%d' % (base, n)
            n += 1
        used.add(key)
        key_for[text] = key

    en_text = EN_FILE.read_text(encoding='utf-8')
    ar_text = AR_FILE.read_text(encoding='utf-8')
    have_en = existing_keys(EN_FILE)
    have_ar = existing_keys(AR_FILE)

    added_en, added_ar = [], []
    for text, arabic in mapping.items():
        key = key_for[text]
        attrs = ' formatted="false"' if '%' in text else ''
        if key not in have_en:
            en_text = en_text.replace('</resources>',
                                      '    <string name="%s"%s>%s</string>\n</resources>'
                                      % (key, attrs, escape_xml(text)))
            added_en.append(key)
        if key not in have_ar:
            ar_text = ar_text.replace('</resources>',
                                      '    <string name="%s"%s>%s</string>\n</resources>'
                                      % (key, attrs, escape_xml(arabic)))
            added_ar.append(key)

    changed_files = []

    # ---- layouts and menus: literal attribute values -> @string
    for folder in ('layout', 'menu'):
        for path in sorted((RES / folder).glob('*.xml')):
            source = path.read_text(encoding='utf-8')
            original = source
            for text, key in key_for.items():
                quoted = re.escape(text.replace('"', '&quot;'))
                for attr in TEXT_ATTRS:
                    pattern = re.compile(r'(android:%s=")(%s)(")' % (attr, quoted))
                    source = pattern.sub(lambda m: m.group(1) + '@string/' + key + m.group(3), source)
                    pattern = re.compile(r'(app:%s=")(%s)(")' % (attr, quoted))
                    source = pattern.sub(lambda m: m.group(1) + '@string/' + key + m.group(3), source)
            if source != original:
                changed_files.append(str(path.relative_to(ROOT)))
                if not dry:
                    path.write_text(source, encoding='utf-8')

    # ---- java / kotlin: literals inside UI calls
    for path in sorted(list(JAVA.rglob('*.java')) + list(JAVA.rglob('*.kt'))):
        source = path.read_text(encoding='utf-8', errors='ignore')
        original = source
        is_ui = any(h in source for h in ACTIVITY_HINTS)
        for text, key in key_for.items():
            quoted = re.escape(text)
            for method in ID_METHODS:
                # setX("text") -> setX(R.string.key)
                source = re.sub(r'\b%s\s*\(\s*"%s"\s*\)' % (method, quoted),
                                '%s(R.string.%s)' % (method, key), source)
                # setX("text", ...) -> setX(getString(R.string.key), ...)
                source = re.sub(r'\b%s\s*\(\s*"%s"\s*,' % (method, quoted),
                                '%s(%s, ' % (method, 'getString(R.string.%s)' % key if is_ui
                                             else 'Helper.getResString(R.string.%s)' % key), source)
        # Toast.makeText(ctx, "text", ...) -> Toast.makeText(ctx, R.string.key, ...)
        for text, key in key_for.items():
            quoted = re.escape(text)
            source = re.sub(r'(Toast\.makeText\([^,]+,\s*)"%s"' % quoted,
                            lambda m: m.group(1) + 'R.string.' + key, source)
        if source != original:
            changed_files.append(str(path.relative_to(ROOT)))
            if not dry:
                path.write_text(source, encoding='utf-8')

    if not dry:
        EN_FILE.write_text(en_text, encoding='utf-8')
        AR_FILE.write_text(ar_text, encoding='utf-8')

    print('mapped %d strings, %d new English keys, %d new Arabic keys, %d files rewritten%s'
          % (len(mapping), len(added_en), len(added_ar), len(changed_files),
             ' (dry run)' if dry else ''))
    for path in changed_files:
        print('  ', path)
    return 0


if __name__ == '__main__':
    sys.exit(main())
