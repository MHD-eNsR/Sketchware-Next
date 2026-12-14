#!/usr/bin/env python3
"""Arabic strings that carry a Latin word have to isolate that word.

Inside a right-to-left string a run of Latin letters keeps its own direction, but only the letters
themselves do: the punctuation and spaces around the run are "neutral", and they take the direction
of whatever strong character is next to them. That is why "android.jar مخصص" reads with the Arabic
word on the wrong side, why "متحطش http-legacy-28.dex" puts the file name first, and why "Logcat
Reader" can break between its two words across a line.

Wrapping the run in Unicode isolates (U+2068 FIRST STRONG ISOLATE ... U+2069 POP DIRECTIONAL
ISOLATE) makes it one piece of text with its own direction, so the Arabic around it stays in order
and the Latin run stays whole. The characters are invisible; they only steer the layout.

Usage:
  check-bidi.py           list every unisolated Latin run and exit 1
  check-bidi.py --fix     wrap them in place and rewrite the files
"""

import glob
import re
import sys
import xml.etree.ElementTree as ET

ARABIC = re.compile(r'[\u0600-\u06FF]')
FSI = '\u2068'
PDI = '\u2069'
# A Latin run: two or more letters, or a token mixing letters with digits and the punctuation that
# belongs to it, such as android.jar, http-legacy-28.dex or https://example.com/v1.
LATIN_RUN = re.compile(r'[A-Za-z][A-Za-z0-9_./:+\-@]*[A-Za-z0-9]|[A-Za-z]{2,}')
# Things that must survive untouched: escapes, XML entities, format specifiers, existing isolates.
PROTECT = re.compile(
    r'\\u[0-9a-fA-F]{4}'      # unicode escape
    r'|\\[nt\'"\\]'           # \n \t \' \" \\
    r'|&[a-zA-Z]+;'           # &amp; &lt; &quot; ...
    r'|%(\d+\$)?[-+ 0#]*\d*(\.\d+)?[sdfxX]'  # %1$s %d %.2f
    r'|' + FSI + r'[^' + PDI + r']*' + PDI    # already isolated
)


def isolate(text):
    """Wrap every Latin run in text with FIRST STRONG ISOLATE / POP DIRECTIONAL ISOLATE."""
    if not ARABIC.search(text) or not LATIN_RUN.search(text):
        return text
    saved = []

    def keep(match):
        saved.append(match.group(0))
        return '\x00%d\x00' % (len(saved) - 1)

    masked = PROTECT.sub(keep, text)
    wrapped = LATIN_RUN.sub(lambda m: FSI + m.group(0) + PDI, masked)
    return re.sub(r'\x00(\d+)\x00', lambda m: saved[int(m.group(1))], wrapped)


STRING_START = re.compile(r'<string\b')


def elements(text):
    """Yield (start, body_start, body_end, end) for every <string> element, however it is laid out.

    The opening tag and the body may both span lines, and a body may contain angle brackets of its
    own, so each element is found from its own <string to the next </string> instead of with one
    regular expression over the whole file.
    """
    position = 0
    while True:
        start = STRING_START.search(text, position)
        if not start:
            return
        body_start = text.find('>', start.end())
        if body_start < 0:
            return
        body_end = text.find('</string>', body_start)
        if body_end < 0:
            return
        end = body_end + len('</string>')
        yield start.start(), body_start + 1, body_end, end
        position = end


def nested(original):
    """Elements that swallow the next one because their own closing tag is missing.

    A missing </string> still parses as XML - the next <string> simply becomes a child element - and
    then aapt drops or rejects the pair without saying which one. Worth catching here.
    """
    broken = []
    for start, body_start, body_end, end in elements(original):
        body = original[body_start:body_end]
        if '<string' in body:
            head = original[start:body_start]
            name = re.search(r'name="([^"]+)"', head)
            broken.append(name.group(1) if name else head.strip()[:40])
    return broken


def main():
    fix = '--fix' in sys.argv[1:]
    problems = 0
    files = 0
    for path in sorted(glob.glob('app/src/main/res/values-ar*/strings.xml')):
        files += 1
        original = open(path, encoding='utf-8').read()
        try:
            ET.parse(path)
        except ET.ParseError as error:
            print('%s: the resource file does not parse: %s' % (path, error))
            problems += 1
        for name in nested(original):
            print('%s: %s swallows the next <string>; its closing tag is missing' % (path, name))
            problems += 1
        out = []
        position = 0
        for start, body_start, body_end, end in elements(original):
            head = original[start:body_start]
            body = original[body_start:body_end]
            fixed = isolate(body)
            if fixed != body:
                problems += 1
                name = re.search(r'name="([^"]+)"', head)
                label = name.group(1) if name else head.strip()[:40]
                if fix:
                    print('isolated %s' % label)
                else:
                    print('%s: %s' % (label, body.strip()[:110]))
            out.append(original[position:body_start])
            out.append(fixed)
            position = body_end
        out.append(original[position:])
        updated = ''.join(out)
        if fix and updated != original:
            open(path, 'w', encoding='utf-8').write(updated)

    if fix:
        print('%d string(s) in %d file(s) now isolate their Latin runs' % (problems, files))
        return 0
    if problems:
        print('\n%d string(s) carry a Latin run without isolation. Run scripts/check-bidi.py --fix.' % problems)
        return 1
    print('every Arabic string isolates its Latin runs')
    return 0


if __name__ == '__main__':
    sys.exit(main())
