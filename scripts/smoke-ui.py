#!/usr/bin/env python3
"""Prints tap points for the parts of a screen that have no usable label.

uiautomator does not expose an EditText hint, and the add-event screen builds its rows at
runtime, so those widgets cannot be found by the text a person reads. These helpers pick them
by position or by resource id instead and print "x y" for the centre of the widget.

  smoke-ui.py edittexts <dump.xml>          the empty EditTexts on screen, top to bottom
  smoke-ui.py checkbox <dump.xml>           the checkboxes on screen, top to bottom
  smoke-ui.py byid <dump.xml> <suffix>...   first node whose resource-id ends with a suffix
  smoke-ui.py cardrow <dump.xml>            centre of the first event card in the list
"""
import re
import sys
import xml.etree.ElementTree as ET

BOUNDS = re.compile(r'\[(\d+),(\d+)\]\[(\d+),(\d+)\]')


def centre(node):
    m = BOUNDS.match(node.get('bounds') or '')
    if not m:
        return None
    x1, y1, x2, y2 = map(int, m.groups())
    if x2 <= x1 or y2 <= y1:
        return None
    return (x1 + x2) // 2, (y1 + y2) // 2


def emit(points):
    for x, y in points:
        print('%d %d' % (x, y))
    return 0


def main(argv):
    if len(argv) < 3:
        print(__doc__, file=sys.stderr)
        return 2
    mode, path = argv[1], argv[2]
    try:
        root = ET.parse(path).getroot()
    except Exception as exc:  # a dump that is missing or mid-write is not a match
        print('could not read %s: %s' % (path, exc), file=sys.stderr)
        return 1
    nodes = list(root.iter('node'))

    if mode == 'edittexts':
        points = []
        for node in nodes:
            if (node.get('class') or '') != 'android.widget.EditText':
                continue
            if (node.get('text') or '').strip():
                continue
            if (node.get('enabled') or 'true') == 'false':
                continue
            c = centre(node)
            if c:
                points.append(c)
        return emit(points)

    if mode == 'checkbox':
        points = []
        for node in nodes:
            if (node.get('class') or '') != 'android.widget.CheckBox':
                continue
            c = centre(node)
            if c:
                points.append(c)
        return emit(points)

    if mode == 'cardrow':
        # an event row is a card holding the event icon and its menu; its labels can be blank, so
        # the card itself is what gets tapped, in the middle where no button sits
        for node in nodes:
            if 'CardView' not in (node.get('class') or ''):
                continue
            if not any((d.get('resource-id') or '').endswith('img_icon') for d in node.iter('node')):
                continue
            c = centre(node)
            if c:
                print('%d %d' % c)
                return 0
        return 1

    if mode == 'byid':
        # the id after "package:id/" has to match whole, or "name" would land on "file_name"
        wanted = set(argv[3:])
        for node in nodes:
            rid = node.get('resource-id') or ''
            if rid.rsplit('/', 1)[-1] in wanted:
                c = centre(node)
                if c:
                    print('%d %d' % c)
                    return 0
        return 1

    print('unknown mode: %s' % mode, file=sys.stderr)
    return 2


if __name__ == '__main__':
    sys.exit(main(sys.argv))
