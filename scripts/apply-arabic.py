#!/usr/bin/env python3
"""Moves hardcoded English UI text into resources and fills in the Arabic values.

Reads scripts/arabic-map.json. Each entry is either

    "Cancel": "إلغاء"
    "Cancel": {"ar": "إلغاء", "key": "common_word_cancel"}     # reuse an existing string

For every entry it
  * adds <string name="ui_<slug>">English</string> to values/strings.xml (unless it reuses a key),
  * adds the Arabic value to values-ar/strings.xml (unless the key is already translated),
  * rewrites layout/menu XML literals to @string/<key>,
  * rewrites Java literals in UI calls inside activities, fragments and dialogs to the resource id
    (or getString(...) where the call needs a CharSequence).

Run with --dry-run to see what would change without writing.
"""
import json
import pathlib
import re
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
RES = ROOT / 'app/src/main/res'
JAVA = ROOT / 'app/src/main/java'
MAP_FILE = ROOT / 'scripts/arabic-map.json'
EN_FILE = RES / 'values/strings.xml'
AR_FILE = RES / 'values-ar/strings.xml'
TEXT_ATTRS = ['text', 'hint', 'title', 'summary', 'contentDescription', 'tooltipText', 'label',
              'dialogTitle', 'dialogMessage', 'textOn', 'textOff', 'message']

ID_METHODS = ('setText', 'setHint', 'setTitle', 'setSubtitle', 'setMessage', 'setSummary',
              'setPositiveButton', 'setNegativeButton', 'setNeutralButton', 'setContentDescription',
              'setLabel', 'setTooltipText', 'setError', 'setTitleText')
UI_BASES = ('extends AppCompatActivity', 'extends BaseAppCompatActivity', 'extends Activity',
            'extends Fragment', 'extends DialogFragment', 'extends BottomSheetDialogFragment',
            'extends BaseFragment', 'extends AppCompatDialog', 'extends Dialog',
            'extends ComponentActivity', 'extends BaseDialog')


def slug(text):
    return re.sub(r'[^a-z0-9]+', '_', text.lower()).strip('_')[:48] or 'text'


def escape_xml(text):
    text = text.replace('&', '&amp;').replace('<', '&lt;').replace('>', '&gt;')
    text = text.replace('"', '\\"').replace("'", "\\'")
    return text


def existing_keys(path):
    return set(re.findall(r'<string name="([^"]+)"', path.read_text(encoding='utf-8')))


def main():
    dry = '--dry-run' in sys.argv
    raw = json.loads(MAP_FILE.read_text(encoding='utf-8'))

    entries = {}
    for text, value in raw.items():
        if isinstance(value, dict):
            entries[text] = (value['ar'], value.get('key'))
        else:
            entries[text] = (value, None)

    used = set()
    key_for = {}
    for text, (arabic, key) in entries.items():
        if key is None:
            base = 'ui_' + slug(text)
            key = base
            n = 2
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
    for text, (arabic, existing) in entries.items():
        key = key_for[text]
        attrs = ' formatted="false"' if '%' in text else ''
        if existing is None and key not in have_en:
            en_text = en_text.replace('</resources>', '    <string name="%s"%s>%s</string>\n</resources>'
                                      % (key, attrs, escape_xml(text)))
            added_en.append(key)
        if key not in have_ar:
            ar_text = ar_text.replace('</resources>', '    <string name="%s"%s>%s</string>\n</resources>'
                                      % (key, attrs, escape_xml(arabic)))
            added_ar.append(key)

    changed = []

    for folder in ('layout', 'menu'):
        for path in sorted((RES / folder).glob('*.xml')):
            source = path.read_text(encoding='utf-8')
            original = source
            for text, key in key_for.items():
                quoted = re.escape(text)
                for attr in TEXT_ATTRS:
                    for prefix in ('android', 'app'):
                        pattern = re.compile(r'(%s:%s=")(%s)(")' % (prefix, attr, quoted))
                        source = pattern.sub(lambda m: m.group(1) + '@string/' + key + m.group(3), source)
            if source != original:
                changed.append(str(path.relative_to(ROOT)))
                if not dry:
                    path.write_text(source, encoding='utf-8')

    for path in sorted(list(JAVA.rglob('*.java')) + list(JAVA.rglob('*.kt'))):
        source = path.read_text(encoding='utf-8', errors='ignore')
        original = source
        is_ui = any(base in source for base in UI_BASES)
        if not is_ui:
            continue
        for text, key in key_for.items():
            quoted = re.escape(text)
            for method in ID_METHODS:
                # setX("text")            -> setX(R.string.key)
                source = re.sub(r'\b%s\s*\(\s*"%s"\s*\)' % (method, quoted),
                                '%s(R.string.%s)' % (method, key), source)
                # setX("text", ...)       -> setX(getString(R.string.key), ...)
                source = re.sub(r'\b%s\s*\(\s*"%s"\s*,' % (method, quoted),
                                '%s(getString(R.string.%s), ' % (method, key), source)
                # setX("text" + ...)      -> setX(getString(R.string.key) + ...)
                source = re.sub(r'\b%s\s*\(\s*"%s"\s*\+' % (method, quoted),
                                '%s(getString(R.string.%s) +' % (method, key), source)
            # Toast.makeText(context, "text", ...) -> Toast.makeText(context, R.string.key, ...)
            source = re.sub(r'(Toast\.makeText\([^,]+,\s*)"%s"' % quoted,
                            lambda m: m.group(1) + 'R.string.' + key, source)
            # SketchwareUtil.toast("text"...) / toastError("text"...)
            source = re.sub(r'\b(toast|toastError)\(\s*"%s"\s*\)' % quoted,
                            lambda m: m.group(1) + '(getString(R.string.%s))' % key, source)
            source = re.sub(r'\b(toast|toastError)\(\s*"%s"\s*,' % quoted,
                            lambda m: m.group(1) + '(getString(R.string.%s), ' % key, source)
            source = re.sub(r'\b(toast|toastError)\(\s*"%s"\s*\+' % quoted,
                            lambda m: m.group(1) + '(getString(R.string.%s) +' % key, source)
        if source != original:
            changed.append(str(path.relative_to(ROOT)))
            if not dry:
                path.write_text(source, encoding='utf-8')

    if not dry:
        EN_FILE.write_text(en_text, encoding='utf-8')
        AR_FILE.write_text(ar_text, encoding='utf-8')

    print('mapped %d strings | new English keys %d | new Arabic keys %d | files rewritten %d%s'
          % (len(entries), len(added_en), len(added_ar), len(changed), ' (dry run)' if dry else ''))
    for path in changed:
        print('  ', path)
    return 0


if __name__ == '__main__':
    sys.exit(main())
