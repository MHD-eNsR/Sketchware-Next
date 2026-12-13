#!/usr/bin/env python3
"""Per-screen audit of every user-visible string and whether it renders in Arabic.

Earlier checkers only looked at @string references from layouts and a fixed list of Java calls, so
they missed hardcoded android:text, menu titles, arrays, and Java literals. This walks every surface
that renders text and groups the result by the screen (activity/fragment) that shows it.

  python3 scripts/arabic-audit.py            # table per screen + lists
  python3 scripts/arabic-audit.py --json     # machine readable
  python3 scripts/arabic-audit.py --strict   # exit 1 when anything visible is still English
"""
import collections
import json
import pathlib
import re
import sys
import xml.etree.ElementTree as ET

ROOT = pathlib.Path(__file__).resolve().parent.parent
JAVA = ROOT / 'app/src/main/java'
RES = ROOT / 'app/src/main/res'
ANDROID = '{http://schemas.android.com/apk/res/android}'
APP = '{http://schemas.android.com/apk/res-auto}'

TEXT_ATTRS = ['text', 'hint', 'title', 'summary', 'contentDescription', 'tooltipText', 'label',
              'dialogTitle', 'dialogMessage', 'textOn', 'textOff', 'message']

EXEMPT_PREFIXES = ('event_', 'link_')
# Literals that are identifiers or placeholders rather than prose: signing algorithm names,
# numeric placeholders and layout tokens. Translating them would change behaviour or read wrong.
NON_TEXT_LITERALS = {
    'SHA256withRSA', 'SHA1withRSA', 'SHA256withECDSA', 'SHA512withRSA', 'MD5withRSA',
    '0', '0%', '0:00', '0 / 0', '0 / 0 (0%)', '0% Used', '0 / 32,768 tokens used',
    '********', 'dp', ':', '.', ' / ', 'fab', 'main', 'Your', 'TextView', 'android', 'name',
    'res', 'attr', 'value', '#FFFFFF', '\\#', '%m.view change background colour %m.color',
    # Numbers, glyphs and separators that are laid out, not read as words.
    '1', '1.2K', '100%', '00 : 00', '2131165298', '\U0001F4A1', '•  ', '   ', '+ ', ': ', '@id/', '.xml',
    # Android type names and layout values: a developer reads these as code, and the More Block
    # type list writes the same token into the block. Translating them would be wrong.
    'Void', 'String', 'Number', 'Boolean', 'Map', 'List String', 'List Map', 'View',
    'Fragment', 'DialogFragment', 'BottomSheetDialogFragment', 'DayNight', 'match_parent',
    'wrap_content', 'Dexer', 'WebView', 'ViewPager', 'Spinner', 'MapView',
    # Component and product names.
    'GitHub',
    # Colour sentinels the picker compares against, and the attribute key prefix.
    'NONE', 'TRANSPARENT', 'item',
    # Ad-size constants and crypto algorithm names handed to the SDK.
    'BANNER', 'MEDIUM_RECTANGLE', 'LARGE_BANNER', 'SMART_BANNER',
    'Blowfish', 'Blowfish/CBC/PKCS5Padding',
    # The AI tool schema is sent to the model, never drawn.
    'list string', 'list map',
    # Report reasons travel to the server as these exact words; the list the user reads comes
    # from the ui_malicious/ui_spam/... resources instead (see ReportDialog).
    'Malicious', 'Spam', 'Broken', 'Stolen', 'Other',
}

EXEMPT_KEYS = {'app_name', 'title_sketchware', 'appbar_scrolling_view_behavior', 'strings_xml',
               'block_move_to_bin', 'update_language_toggle'}


def load_strings(path):
    out = {}
    if not path.exists():
        return out
    for el in ET.parse(path).getroot().iter('string'):
        name = el.get('name')
        if name:
            out[name] = (''.join(el.itertext()), el.get('translatable') != 'false')
    return out


def load_arrays(path):
    out = {}
    if not path.exists():
        return out
    for el in ET.parse(path).getroot().iter('string-array'):
        out[el.get('name')] = [''.join(i.itertext()) for i in el.findall('item')]
    return out


# Keys whose English value is not prose and must stay English, with the reason. Anything else that
# has no Arabic value is a gap: the two string files are compared key by key, not only through the
# strings some screen happens to reference today.
TRANSLATION_EXEMPT_KEYS = {
    'app_name': 'product name',
    'title_sketchware': 'product name',
    'appbar_scrolling_view_behavior': 'framework identifier',
    'strings_xml': 'framework identifier',
    'bottom_sheet_behavior': 'framework identifier',
    'ga_trackingId': 'analytics tracking id',
}
# A value that is a Java identifier (onAdClosed, moreBlockName) or a bare URL is code, not copy.
IDENTIFIER = re.compile(r'^[a-z]+[A-Z]\w*$|^[A-Z][a-z0-9]+[A-Z]\w*$')


def translation_exempt(key, value):
    if key in TRANSLATION_EXEMPT_KEYS:
        return TRANSLATION_EXEMPT_KEYS[key]
    if key.startswith('link_'):
        return 'URL'
    text = value.strip()
    if not text:
        return 'empty value'
    if text.startswith(('http://', 'https://')):
        return 'URL'
    if IDENTIFIER.match(text):
        return 'code identifier'
    if not re.search(r'[A-Za-z\u0600-\u06FF]', text):
        return 'operator or number'
    return None


# The house style for Arabic copy: no commas and no full stops, parts go on their own line.
STYLE_ALLOW = {'ui_default_is_projectname_v_versionname_pkgname_ver'}


def style_violations():
    out = []
    for key, (value, _) in AR.items():
        if key in STYLE_ALLOW:
            continue
        text = value.strip()
        if text.endswith('.') or ',' in value:
            out.append((key, value))
    return out


EN = load_strings(RES / 'values/strings.xml')
AR = load_strings(RES / 'values-ar/strings.xml')
EN_ARRAYS = load_arrays(RES / 'values/arrays.xml')
AR_ARRAYS = load_arrays(RES / 'values-ar/arrays.xml') if (RES / 'values-ar/arrays.xml').exists() else {}

SOURCES = [p for p in JAVA.rglob('*') if p.suffix in ('.java', '.kt')]
SOURCE_TEXT = {p: p.read_text(encoding='utf-8', errors='ignore') for p in SOURCES}

TEXT_BLOCK = re.compile(r'"""(.*?)"""', re.S)


def generated_lines(text):
    """Line numbers that sit inside a Java text block, i.e. code written into a user's project.

    Generated code has to compile in that project, so it cannot call our resources; its literals
    are not untranslated app text and must not be reported as hardcoded.
    """
    lines = set()
    for match in TEXT_BLOCK.finditer(text):
        first = text[:match.start()].count('\n') + 1
        last = text[:match.end()].count('\n') + 1
        lines.update(range(first, last + 1))
    return lines


GENERATED = {p: generated_lines(t) for p, t in SOURCE_TEXT.items()}



def referrers(kind, name):
    needle = 'R.%s.%s' % (kind, name)
    return [p for p, t in SOURCE_TEXT.items() if needle in t]


def screen_of(path):
    rel = str(path)
    m = re.search(r'/java/(.+)$', rel)
    return m.group(1).rsplit('.', 1)[0] if m else path.name


def status_of(key):
    if key in EXEMPT_KEYS or key.startswith(EXEMPT_PREFIXES):
        return 'exempt'
    if key in AR:
        return 'ok'
    value, translatable = EN.get(key, (None, True))
    if not translatable:
        return 'exempt'
    return 'missing'


def scan_layout(path):
    rows = []
    for el in ET.parse(path).getroot().iter():
        for attr in TEXT_ATTRS:
            value = el.get(ANDROID + attr) or el.get(APP + attr)
            if not value:
                continue
            where = '%s android:%s' % (path.name, attr)
            if value.startswith('@string/'):
                key = value.split('/', 1)[1]
                rows.append({'where': where, 'key': key, 'text': EN.get(key, ('', True))[0],
                             'state': status_of(key)})
            elif value.startswith('@array/'):
                name = value.split('/', 1)[1]
                for item in EN_ARRAYS.get(name, []):
                    rows.append({'where': where, 'key': name, 'text': item,
                                 'state': 'ok' if AR_ARRAYS.get(name) else 'missing'})
            elif not value.startswith(('@', '?')):
                state = 'exempt' if value in NON_TEXT_LITERALS else 'hardcoded'
                rows.append({'where': where, 'key': '', 'text': value, 'state': state})
    return rows


def scan_menu(path):
    rows = []
    for el in ET.parse(path).getroot().iter():
        value = el.get(ANDROID + 'title') or el.get(APP + 'title')
        if not value:
            continue
        if value.startswith('@string/'):
            key = value.split('/', 1)[1]
            rows.append({'where': '%s title' % path.name, 'key': key,
                         'text': EN.get(key, ('', True))[0], 'state': status_of(key)})
        elif not value.startswith('@'):
            state = 'exempt' if value in NON_TEXT_LITERALS else 'hardcoded'
            rows.append({'where': '%s title' % path.name, 'key': '', 'text': value,
                         'state': state})
    return rows


UI_CALL = re.compile(
    r'(?:setTitle|setMessage|setText|setHint|setSubtitle|setSummary|toast|toastError|'
    r'setPositiveButton|setNegativeButton|setNeutralButton|addTwoLineItem|setContentDescription|'
    r'setLabel|setTooltipText|setError|setTitleText|setBody)\s*\(\s*(?:R\.string\.)?'
    r'"([^"\\]{2,})"')
PREF_CALL = re.compile(r'createPreference\(\s*[^,]+,\s*"([^"\\]{2,})"\s*,\s*"([^"\\]{2,})"')
MENU_ADD = re.compile(r'menu\w*\.add\([^)]*?,\s*"([^"\\]{2,})"\s*\)', re.I)
# Toasts and snackbars are user-visible too, and they are the surface the older checkers missed
# entirely: Toast.makeText(context, "text", ...) never matched a UI_CALL method name.
TOAST_CALL = re.compile(r'Toast\.makeText\([^;]*?,\s*"([^"\\]{2,})')
SNACKBAR_CALL = re.compile(r'Snackbar\.make\([^,]+,\s*"([^"\\]{2,})')
CHOICE = re.compile(r'new\s+String\[\]\s*\{([^}]*)\}')
CHOICE_ITEM = re.compile(r'"([^"\\]{2,})"')


def scan_source(path):
    rows = []
    generated = GENERATED.get(path, set())
    for number, line in enumerate(SOURCE_TEXT[path].splitlines(), 1):
        if number in generated:
            continue
        stripped = line.strip()
        if stripped.startswith(('//', '*')):
            continue
        where = '%s:%d' % (path.name, number)
        if 'R.string.' in line:
            for key in re.findall(r'R\.string\.(\w+)', line):
                rows.append({'where': where, 'key': key, 'text': EN.get(key, ('', True))[0],
                             'state': status_of(key)})
            continue
        for pattern in (UI_CALL, PREF_CALL, MENU_ADD, TOAST_CALL, SNACKBAR_CALL):
            for match in pattern.finditer(line):
                for group in match.groups():
                    if not group or group.startswith(('http', 'sketchware/', 'android.', 'com.', 'mod.')):
                        continue
                    if group in ('apk', 'xml', 'java', 'kt', 'json', 'so', 'zip'):
                        continue
                    if group in NON_TEXT_LITERALS:
                        continue
                    rows.append({'where': where, 'key': '', 'text': group, 'state': 'hardcoded'})
        for match in CHOICE.finditer(line):
            for group in CHOICE_ITEM.findall(match.group(1)):
                if group.strip() in NON_TEXT_LITERALS or group in NON_TEXT_LITERALS:
                    continue
                if len(group.strip()) > 2 and (group[0].isupper() or ' ' in group):
                    rows.append({'where': where, 'key': '', 'text': group, 'state': 'hardcoded'})
    return rows


def build():
    screens = collections.defaultdict(list)
    for path in sorted((RES / 'layout').glob('*.xml')):
        owners = referrers('layout', path.stem)
        screen = screen_of(owners[0]) if owners else 'unused layout: ' + path.stem
        for row in scan_layout(path):
            row['screen'] = screen
            row['surface'] = 'layout'
            screens[screen].append(row)
    for path in sorted((RES / 'menu').glob('*.xml')):
        owners = referrers('menu', path.stem)
        screen = screen_of(owners[0]) if owners else 'unused menu: ' + path.stem
        for row in scan_menu(path):
            row['screen'] = screen
            row['surface'] = 'menu'
            screens[screen].append(row)
    for path in SOURCES:
        rows = scan_source(path)
        if not rows:
            continue
        screen = screen_of(path)
        for row in rows:
            row['screen'] = screen
            row['surface'] = 'java'
        screens[screen].extend(rows)
    return screens


def main():
    as_json = '--json' in sys.argv
    strict = '--strict' in sys.argv
    screens = build()

    if as_json:
        flat = [row for rows in screens.values() for row in rows]
        print(json.dumps(flat, ensure_ascii=False, indent=1))
        return 1 if strict and any(r['state'] in ('missing', 'hardcoded') for r in flat) else 0

    print('%-56s %6s %6s %6s %6s' % ('screen', 'total', 'ok', 'miss', 'hard'))
    print('-' * 86)
    totals = collections.Counter()
    order = sorted(screens, key=lambda s: -sum(1 for r in screens[s] if r['state'] in ('missing', 'hardcoded')))
    for screen in order:
        rows = screens[screen]
        counts = collections.Counter(r['state'] for r in rows)
        totals.update(counts)
        print('%-56s %6d %6d %6d %6d' % (screen[:56], len(rows), counts['ok'], counts['missing'],
                                         counts['hardcoded']))
    print('-' * 86)
    print('%-56s %6d %6d %6d %6d' % ('TOTAL', sum(totals.values()), totals['ok'], totals['missing'],
                                     totals['hardcoded']))

    untranslated = {key: value for key, (value, _) in EN.items()
                    if key not in AR and not translation_exempt(key, value)}
    print('\nuntranslated string resources: %d' % len(untranslated))
    if untranslated:
        by_prefix = collections.Counter(key.split('_')[0] for key in untranslated)
        print('  by prefix: ' + ', '.join('%s %d' % (k, v) for k, v in by_prefix.most_common()))
    exempt = {key: translation_exempt(key, value) for key, (value, _) in EN.items()
              if key not in AR and translation_exempt(key, value)}
    print('kept in English on purpose: %d (%s)' % (len(exempt), ', '.join(
        '%s %d' % (reason, sum(1 for r in exempt.values() if r == reason))
        for reason in sorted(set(exempt.values())))))
    style = style_violations()
    print('Arabic values that break the house style: %d' % len(style))
    for key, value in style[:20]:
        print('  ', key, '|', value[:80])

    missing_keys = sorted({r['key'] for rows in screens.values() for r in rows if r['state'] == 'missing'})
    hard = [r for rows in screens.values() for r in rows if r['state'] == 'hardcoded']
    print('\nmissing translation keys: %d' % len(missing_keys))
    print('hardcoded literals: %d' % len(hard))
    if strict and (missing_keys or hard or untranslated or style):
        return 1
    return 0


if __name__ == '__main__':
    sys.exit(main())
