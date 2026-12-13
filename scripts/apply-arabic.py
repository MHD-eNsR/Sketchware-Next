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

    # a literal concatenated with something else usually carries a trailing space ("Package: " + name)
    for text, key in list(key_for.items()):
        if not text.endswith(' '):
            key_for[text + ' '] = key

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

    attr_re = re.compile(r'((?:android|app):(?:%s)=")([^"@?][^"]*)(")' % '|'.join(TEXT_ATTRS))
    for folder in ('layout', 'menu'):
        for path in sorted((RES / folder).glob('*.xml')):
            source = path.read_text(encoding='utf-8')
            original = source

            def swap(match):
                value = match.group(2)
                plain = (value.replace('&amp;', '&').replace('&lt;', '<').replace('&gt;', '>')
                              .replace('&quot;', '"').replace('\\u0027', "'"))
                key = key_for.get(value) or key_for.get(plain)
                return match.group(1) + ('@string/' + key if key else value) + match.group(3)

            source = attr_re.sub(swap, source)
            if source != original:
                changed.append(str(path.relative_to(ROOT)))
                if not dry:
                    path.write_text(source, encoding='utf-8')

    java_patterns = []
    helper_patterns = []
    # a literal concatenated with something else usually carries a trailing space ("Package: " + name)
    variants = []
    for text, key in key_for.items():
        variants.append((text, key))
        if not text.endswith(' '):
            variants.append((text + ' ', key))
    for text, key in variants:
        quoted = re.escape(text)
        patterns = []
        for method in ID_METHODS:
            patterns.append((re.compile(r'\b%s\s*\(\s*"%s"\s*\)' % (method, quoted)),
                             '%s(getString(R.string.%s))' % (method, key)))
            patterns.append((re.compile(r'\b%s\s*\(\s*"%s"\s*,' % (method, quoted)),
                             '%s(getString(R.string.%s), ' % (method, key)))
            patterns.append((re.compile(r'\b%s\s*\(\s*"%s"\s*\+' % (method, quoted)),
                             '%s(getString(R.string.%s) +' % (method, key)))
        patterns.append((re.compile(r'(Toast\.makeText\([^,]+,\s*)"%s"' % quoted),
                         lambda m, k=key: m.group(1) + 'getString(R.string.' + k + ')'))
        patterns.append((re.compile(r'(Snackbar\.make\([^,]+,\s*)"%s"' % quoted),
                         lambda m, k=key: m.group(1) + 'getString(R.string.' + k + ')'))
        patterns.append((re.compile(r'(\.add\(\s*Menu\.NONE\s*,\s*[^,]+,\s*Menu\.NONE\s*,\s*)"%s"(\s*\))' % quoted),
                         lambda m, k=key: m.group(1) + 'getString(R.string.' + k + ')' + m.group(2)))
        for helper in ('toast', 'toastError'):
            patterns.append((re.compile(r'\b%s\(\s*"%s"\s*\)' % (helper, quoted)),
                             '%s(getString(R.string.%s))' % (helper, key)))
            patterns.append((re.compile(r'\b%s\(\s*"%s"\s*,' % (helper, quoted)),
                             '%s(getString(R.string.%s), ' % (helper, key)))
            patterns.append((re.compile(r'\b%s\(\s*"%s"\s*\+' % (helper, quoted)),
                             '%s(getString(R.string.%s) +' % (helper, key)))
        patterns.append((re.compile(r'(\.add\(\s*Menu\.NONE\s*,\s*[^,]+,\s*Menu\.NONE\s*,\s*)"%s"(\s*\))' % quoted),
                         lambda m, k=key: m.group(1) + 'getString(R.string.' + k + ')' + m.group(2)))
        java_patterns.append((text, patterns))

        hp = []
        for method in ID_METHODS:
            hp.append((re.compile(r'\b%s\s*\(\s*"%s"\s*\)' % (method, quoted)),
                       '%s(Helper.getResString(R.string.%s))' % (method, key)))
            hp.append((re.compile(r'\b%s\s*\(\s*"%s"\s*,' % (method, quoted)),
                       '%s(Helper.getResString(R.string.%s), ' % (method, key)))
            hp.append((re.compile(r'\b%s\s*\(\s*"%s"\s*\+' % (method, quoted)),
                       '%s(Helper.getResString(R.string.%s) +' % (method, key)))
        hp.append((re.compile(r'(Toast\.makeText\([^,]+,\s*)"%s"' % quoted),
                   lambda m, k=key: m.group(1) + 'Helper.getResString(R.string.' + k + ')'))
        hp.append((re.compile(r'(Snackbar\.make\([^,]+,\s*)"%s"' % quoted),
                   lambda m, k=key: m.group(1) + 'Helper.getResString(R.string.' + k + ')'))
        for helper in ('toast', 'toastError'):
            hp.append((re.compile(r'\b%s\(\s*"%s"\s*\)' % (helper, quoted)),
                       '%s(Helper.getResString(R.string.%s))' % (helper, key)))
            hp.append((re.compile(r'\b%s\(\s*"%s"\s*,' % (helper, quoted)),
                       '%s(Helper.getResString(R.string.%s), ' % (helper, key)))
            hp.append((re.compile(r'\b%s\(\s*"%s"\s*\+' % (helper, quoted)),
                       '%s(Helper.getResString(R.string.%s) +' % (helper, key)))
        hp.append((re.compile(r'(\.add\(\s*Menu\.NONE\s*,\s*[^,]+,\s*Menu\.NONE\s*,\s*)"%s"(\s*\))' % quoted),
                   lambda m, k=key: m.group(1) + 'Helper.getResString(R.string.' + k + ')' + m.group(2)))
        helper_patterns.append((text, hp))

    literal_re = re.compile(r'"([^"\\\n]{2,})"')
    for path in sorted(list(JAVA.rglob('*.java')) + list(JAVA.rglob('*.kt'))):
        source = path.read_text(encoding='utf-8', errors='ignore')
        original = source
        present = {lit for lit in literal_re.findall(source) if lit in key_for}
        if not present:
            continue
        is_ui = any(base in source for base in UI_BASES)
        active = java_patterns if is_ui else helper_patterns
        for text, patterns in active:
            if text not in present:
                continue
            for pattern, replacement in patterns:
                source = pattern.sub(replacement, source)
        # new String[]{"A", "B"} argument lists (dialog setItems, adapters): every element that is
        # a mapped literal becomes a resource lookup, the rest are left alone.
        def swap_array(match):
            def one(item):
                key = key_for.get(item.group(1))
                if not key:
                    return item.group(0)
                fmt = 'getString(R.string.%s)' if is_ui else 'Helper.getResString(R.string.%s)'
                return fmt % key
            return 'new String[]{' + re.sub(r'"([^"\\\n]{2,})"', one, match.group(1)) + '}'
        source = re.sub(r'new\s+String\[\]\s*\{([^}]*)\}', swap_array, source)
        if source != original and 'R.string.' in source and 'import sketchware.next.R;' not in source:
            lines = source.split('\n')
            for i, line in enumerate(lines):
                if line.startswith('import '):
                    lines.insert(i, 'import sketchware.next.R;')
                    break
            source = '\n'.join(lines)
        if not is_ui and source != original and 'Helper.getResString' in source \
                and 'import mod.hey.studios.util.Helper;' not in source:
            lines = source.split('\n')
            for i, line in enumerate(lines):
                if line.startswith('import '):
                    lines.insert(i, 'import mod.hey.studios.util.Helper;')
                    break
            source = '\n'.join(lines)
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
