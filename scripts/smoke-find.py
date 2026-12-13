#!/usr/bin/env python3
"""Finds a tappable node in a uiautomator dump and prints "x y" for its centre."""
import re
import sys
import xml.etree.ElementTree as ET


def main():
    path = sys.argv[1]
    needles = [n.lower() for n in sys.argv[2:]]
    try:
        root = ET.parse(path).getroot()
    except Exception:
        return 1
    nodes = []
    for node in root.iter('node'):
        label = (node.get('content-desc') or '') + ' ' + (node.get('text') or '')
        label = label.lower().strip()
        if label:
            nodes.append((node, label))

    # An exact label wins over a substring: "Create" must not land on "Tap to create new Icon".
    # The order of the labels is the caller's order of preference, so it decides between two exact
    # matches: asking for "Don't show again" before "Skip" must tap the first one, whatever order the
    # dialog happens to lay them out in.
    for needle in needles:
        for node, label in nodes:
            if needle in (label, (node.get('text') or '').lower().strip()):
                bounds = re.match(r'\[(\d+),(\d+)\]\[(\d+),(\d+)\]', node.get('bounds') or '')
                if bounds:
                    x1, y1, x2, y2 = map(int, bounds.groups())
                    print('%d %d' % ((x1 + x2) // 2, (y1 + y2) // 2))
                    return 0

    best = None
    for needle in needles:
        for node, label in nodes:
            if needle in label:
                bounds = re.match(r'\[(\d+),(\d+)\]\[(\d+),(\d+)\]', node.get('bounds') or '')
                if not bounds:
                    continue
                x1, y1, x2, y2 = map(int, bounds.groups())
                best = ((x1 + x2) // 2, (y1 + y2) // 2)
                break
        if best:
            break
    if best:
        print('%d %d' % best)
        return 0
    return 1


if __name__ == '__main__':
    sys.exit(main())
