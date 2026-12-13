#!/usr/bin/env python3
"""Moves user-visible literals out of Java and into strings.xml, in both languages.

Takes a JSON map of {english literal as written in the Java source: egyptian arabic} and, for each
entry, adds a <string> to values/strings.xml and values-ar/strings.xml and replaces the literal
with Helper.getResString(R.string.<name>) in the files given.

Usage: localize-java-strings.py map.json file.java [file.java ...]
"""
import json
import re
import sys

EN = 'app/src/main/res/values/strings.xml'
AR = 'app/src/main/res/values-ar/strings.xml'


def slug(text):
    words = re.findall(r'[A-Za-z0-9]+', text)[:5]
    name = 'code_' + '_'.join(w.lower() for w in words)
    return name[:60].rstrip('_')


def escape_xml(text):
    return (text.replace('&', '&amp;').replace('<', '&lt;').replace('>', '&gt;')
                .replace("'", "\\'").replace('"', '\\"'))


def add_string(path, name, value):
    lines = open(path, encoding='utf-8').read().split('\n')
    if any(('name="%s"' % name) in line for line in lines):
        return False
    line = '    <string name="%s">%s</string>' % (name, escape_xml(value))
    index = None
    for i, current in enumerate(lines):
        found = re.search(r'name="(code_[^"]*)"', current)
        if found and found.group(1) > name:
            index = i
            break
    if index is None:
        for i in range(len(lines) - 1, -1, -1):
            if re.search(r'name="code_[^"]*"', lines[i]):
                index = i + 1
                break
    if index is None:
        index = lines.index('</resources>')
    lines.insert(index, line)
    open(path, 'w', encoding='utf-8').write('\n'.join(lines))
    return True


def ensure_imports(path):
    source = open(path, encoding='utf-8').read()
    changed = False
    if 'import mod.hey.studios.util.Helper;' not in source:
        source = source.replace('\nimport ', '\nimport mod.hey.studios.util.Helper;\nimport ', 1)
        changed = True
    if 'import sketchware.next.R;' not in source:
        source = source.replace('\nimport ', '\nimport sketchware.next.R;\nimport ', 1)
        changed = True
    if changed:
        open(path, 'w', encoding='utf-8').write(source)


def main(argv):
    mapping = json.load(open(argv[1], encoding='utf-8'))
    files = argv[2:]
    names = {}
    for english, arabic in mapping.items():
        name = slug(english)
        while name in names.values():
            name += '_2'
        names[english] = name
        add_string(EN, name, english)
        add_string(AR, name, arabic)
    replaced = 0
    for path in files:
        source = open(path, encoding='utf-8').read()
        for english, name in names.items():
            literal = '"%s"' % english
            if literal in source:
                count = source.count(literal)
                source = source.replace(literal, 'Helper.getResString(R.string.%s)' % name)
                replaced += count
                print('%s: %d x %s' % (path.split('/')[-1], count, english[:50]))
        open(path, 'w', encoding='utf-8').write(source)
        ensure_imports(path)
    print('\nstrings added: %d, literals replaced: %d' % (len(names), replaced))


if __name__ == '__main__':
    main(sys.argv)
