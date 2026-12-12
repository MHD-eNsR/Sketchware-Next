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
    best = None
    for node in root.iter('node'):
        label = (node.get('content-desc') or '') + ' ' + (node.get('text') or '')
        label = label.lower().strip()
        if not label:
            continue
        for needle in needles:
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
