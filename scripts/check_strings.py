#!/usr/bin/env python3
"""Catch the string-resource mistakes aapt2 rejects, before a build does.

The app's own strings show the two accepted ways to write an apostrophe: escape it, or wrap the
whole value in double quotes. aapt2 reads a bare apostrophe as the start of a quoted section and
fails resource compilation, which stops the entire build for one word.

This checks every string resource for the traps that are unambiguous:

  * a bare apostrophe in a value that is neither escaped nor wrapped in double quotes,
  * a value starting with @ or ?, which aapt reads as a resource reference.

Percent signs, quotes and angle brackets are left alone on purpose: the existing strings use them
in ways aapt2 accepts, and a checker that cries wolf on the current codebase is worse than none.

Usage: python3 scripts/check_strings.py [--quiet]
Exit code 1 when something needs fixing, with file, line and name for each.
"""

import argparse
import glob
import os
import re
import sys

REPO = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
VALUES_GLOB = os.path.join(REPO, "app", "src", "main", "res", "values*", "*.xml")
STRING_RE = re.compile(r'<string\b([^>]*)>(.*?)</string>', re.S)
NAME_RE = re.compile(r'name="([^"]+)"')


def problems_for(value):
    problems = []
    wrapped = len(value) >= 2 and value.startswith('"') and value.endswith('"')
    if "'" in value and not wrapped and "\\'" not in value:
        problems.append("bare apostrophe: escape it or wrap the whole value in double quotes")
    if value[:1] in ("@", "?"):
        problems.append("value starts with @ or ?, which aapt reads as a resource reference")
    return problems


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--quiet", action="store_true", help="only print problems")
    args = parser.parse_args()

    failures = []
    checked = 0
    files = sorted(glob.glob(VALUES_GLOB))
    for path in files:
        with open(path, encoding="utf-8") as handle:
            source = handle.read()
        for match in STRING_RE.finditer(source):
            attributes, value = match.group(1), match.group(2)
            name = NAME_RE.search(attributes)
            checked += 1
            problems = problems_for(value)
            if problems:
                line = source[: match.start()].count("\n") + 1
                failures.append((os.path.relpath(path, REPO), line,
                                 name.group(1) if name else "?", problems))

    for path, line, name, problems in failures:
        print("%s:%d: %s: %s" % (path, line, name, "; ".join(problems)))
    if not args.quiet:
        print("checked %d strings in %d files, %d need fixing" % (checked, len(files), len(failures)))
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())
