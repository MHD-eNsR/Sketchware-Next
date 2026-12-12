#!/usr/bin/env python3
"""Reports user-visible strings that have no Arabic translation.

A string counts as user-visible when a layout or Java file references it. Run with --strict to
fail (exit 1) when anything is missing, which is what CI should use once coverage is complete.
"""
import collections
import pathlib
import re
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent

# Strings that stay in English on purpose:
#  - event_*: the event names shown in the Events tab are Java method names (onCreate, onBackPressed)
#    and translating them would mislead anyone reading the generated code.
#  - link_*: URLs.  app_name / title_sketchware: the product name.
#  - appbar_scrolling_view_behavior and strings_xml: framework identifiers, not prose.
#  - block_move_to_bin: empty placeholder.
EXEMPT_PREFIXES = ('event_', 'link_')
EXEMPT_KEYS = {'app_name', 'title_sketchware', 'appbar_scrolling_view_behavior', 'strings_xml', 'block_move_to_bin'}


def exempt(key):
    return key.startswith(EXEMPT_PREFIXES) or key in EXEMPT_KEYS
RES = ROOT / 'app/src/main/res'
EN = RES / 'values/strings.xml'
AR = RES / 'values-ar/strings.xml'


def keys(path):
    if not path.exists():
        return set()
    return set(re.findall(r'<string name="([^"]+)"', path.read_text(encoding='utf-8')))


def referenced():
    used = collections.Counter()
    for path in (RES / 'layout').glob('*.xml'):
        for key in re.findall(r'@string/([A-Za-z0-9_]+)', path.read_text(encoding='utf-8', errors='ignore')):
            used[key] += 1
    for path in (ROOT / 'app/src/main/java').rglob('*.java'):
        for key in re.findall(r'R\.string\.([A-Za-z0-9_]+)', path.read_text(encoding='utf-8', errors='ignore')):
            used[key] += 1
    return used


def main():
    english = keys(EN)
    arabic = keys(AR)
    used = referenced()
    visible = [key for key, _ in used.most_common() if key in english]
    translatable = [key for key in visible if not exempt(key)]
    missing = [key for key in translatable if key not in arabic]
    translated = len(translatable) - len(missing)
    share = 100.0 * translated / len(translatable) if translatable else 100.0
    print('Arabic coverage: %d/%d translatable user-visible strings (%.1f%%)'
          % (translated, len(translatable), share))
    print('Kept in English on purpose: %d (event names, links, product name)' % (len(visible) - len(translatable)))
    if missing:
        print('\nMissing translations (%d):' % len(missing))
        for key in missing:
            print('  ' + key)
        if '--strict' in sys.argv:
            return 1
    return 0


if __name__ == '__main__':
    sys.exit(main())
