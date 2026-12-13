#!/usr/bin/env python3
"""Finds app resources referenced from inside generated code.

Sketchware writes Java, XML and JSON into the user's own project. Text that ends up there has to
compile inside that project, so it may only use what a project has: it cannot call our Helper or
reach our R.string keys. A toast in the generated SketchwareUtil shipped broken once because a
literal inside the template became Helper.getResString(R.string...).

Usage: check-generated-strings.py [paths...]
Exit code 1 when a template references an app resource.
"""
import os
import re
import sys

# Our own resource prefixes. A template may reference the user's own keys (R.string.app_name,
# a key they made in their project) but never ours, and never our Helper class.
OUR_PREFIXES = ('ui_', 'code_', 'common_', 'main_', 'git_', 'mcp_', 'var_', 'event_', 'store_',
                'screen_', 'block_', 'drawer_')
HELPER = ('Helper.getResString', 'Helper.getText', 'sketchware.next.R')

TEXT_BLOCK = re.compile(r'"""(.*?)"""', re.S)
RES_KEY = re.compile(r'R\.string\.([A-Za-z0-9_]+)')
STRING = re.compile(r'"((?:[^"\\\n]|\\.)*)"')


def bad_markers(body):
    """Markers in a generated-code body that would not compile in the user's project."""
    out = []
    for marker in HELPER:
        if marker in body:
            out.append(marker)
    for key in RES_KEY.findall(body):
        if key.startswith(OUR_PREFIXES):
            out.append('R.string.' + key)
    return out


def hits_in(path):
    source = open(path, encoding='utf-8').read()
    found = []
    for kind, pattern in (('text block', TEXT_BLOCK), ('string literal', STRING)):
        for match in pattern.finditer(source):
            body = match.group(1)
            for marker in bad_markers(body):
                offset = body.find(marker.split('.')[-1]) if marker.startswith('R.string.') else body.find(marker)
                line = source[:match.start(1) + max(offset, 0)].count('\n') + 1
                found.append((line, marker, kind))
    return found


def main(argv):
    roots = [a for a in argv[1:] if not a.startswith('--')] or ['app/src/main/java']
    total = 0
    for root in roots:
        paths = [root] if os.path.isfile(root) else [
            os.path.join(d, f) for d, _, fs in os.walk(root) for f in fs if f.endswith('.java')]
        for path in paths:
            for line, marker, kind in hits_in(path):
                print('%s:%d: %s inside a %s' % (path, line, marker, kind))
                total += 1
    print('\ngenerated code referencing app resources: %d' % total)
    return 1 if total else 0


if __name__ == '__main__':
    sys.exit(main(sys.argv))
