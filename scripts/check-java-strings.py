#!/usr/bin/env python3
"""Finds user-visible text written straight into Java instead of into strings.xml.

The Arabic audit reads strings.xml, so a sentence built in code is invisible to it: the restore
backup dialog shipped in English for exactly that reason. This walks the Java sources for the
calls that put text on screen, reads the whole argument list of each one, and reports the string
literals inside it, including the pieces of a concatenation.

A literal counts as user visible when it looks like words rather than a key, a path, a format
specifier, a log tag or an identifier.

Usage: check-java-strings.py [--json] [paths...]
Exit code 1 when anything is found.
"""
import json
import os
import re
import sys

# calls that put text in front of a person
CALLS = [
    '.setMessage(', '.setTitle(', '.setText(', '.setHint(', '.setError(',
    '.setPositiveButton(', '.setNegativeButton(', '.setNeutralButton(',
    'Toast.makeText(', 'SketchwareUtil.showMessage(', 'bB.a(', 'bB.b(',
]

SKIP_PATTERNS = [
    r'^[\w./:-]*/[\w./-]*$',        # paths
    r'^https?://',
    r'^[a-z_]+$',                    # identifiers, keys, tags
    r'^[A-Z_]+$',                    # constants
    r'^[\d.%sdfn]+$',                # format specifiers only
    r'^android\.',
    r'^[\w.]+\.(java|xml|json|zip|apk|jks|txt|png|aab)$',
    r'^\s*$',
]


# Text that is on purpose not a resource: log tags, labels on the clipboard, templates that get
# generated into the user's own project, and internal tokens that are never shown as they are.
ALLOWED = [
    r'^\[',                                   # logcat tags such as [CodeSpecialist.process]
    r'^Error Message$',                        # clipboard label
    r'^Bridge Endpoint URL$',                  # clipboard label
    r'^MCP JSON Config$',                      # clipboard label
    r'^Update project$',                       # default git commit message
    "^^Name can't be empty$",                  # compared against, never shown
    r'^renamed & installed$',                  # internal status token, shown via code_store_*
    r'^import %s\.import$',                    # generated Java
    r'^= new ArrayList<>\(\)$',                # generated Java
    r'^<LinearLayout',                         # generated XML
    r'^\{',                                    # generated json template
    r'^\\\\\"',                                   # generated json template fragment
    r'^\)\\\\nProposed Blocks:$',
    r'^\\\\n--- ',                              # prompt scaffolding
    r'^--- ',
    r'^\(Empty logic\)$',
    r'^\)\. Aborting logic sequence\.$',
    r'^Failed to create file$',                 # log line
    r'^Error while trying to create$',          # log line
    r'^\\\\\"Don.t show Android 11 hint\\\\\" dialog file:$',
    r'^Error: InterstitialAd$',                 # log line
    r'^Clicked!',                               # generated Java
    r'^original blocks\.$',
    r'^Logic modification rejected by user\.$',
    r'^Upload failed: ',                        # generated Java
]


# fragments of generated json and of the prompts we send to the model, never shown to a person
ALLOWED_SUBSTRINGS = [
    'Proposed Blocks:', 'CURRENT LOGIC', 'PROPOSED NEW LOGIC', 'mcpServers', 'X-API-Key',
    '"url":', '"headers":', 'sketchware-plus": {',
    'Android 11 hint', '      }',
    # compiler, dex and protocol internals: diagnostics and wire text, not app copy
    'Compiler output', 'global errors count', 'Duplicate files from two libraries', 'Archive path',
    'Missing file', 'Unexpected magic', '0x%02x', 'ERROR in %s.%s', 'Empty JSON-RPC body', 'Parse error.',
]


def looks_visible(text):
    """Prose for a person: at least two words, letters, and not a path, key or format."""
    stripped = text.strip()
    if len(stripped) < 4 or ' ' not in stripped:
        return False
    for pattern in SKIP_PATTERNS:
        if re.match(pattern, stripped):
            return False
    if stripped.startswith(('#', '@id/', '.', '%', '/', 'http')):
        return False
    if not re.search(r'[A-Za-z\u0600-\u06FF]', stripped):
        return False
    for pattern in ALLOWED:
        if re.search(pattern, stripped):
            return False
    for piece in ALLOWED_SUBSTRINGS:
        if piece in stripped:
            return False
    return True


def argument_list(source, start):
    """Returns the text between the parenthesis at start and its matching close."""
    depth = 0
    i = start
    in_string = False
    escaped = False
    while i < len(source):
        ch = source[i]
        if in_string:
            if escaped:
                escaped = False
            elif ch == '\\':
                escaped = True
            elif ch == '"':
                in_string = False
        else:
            if ch == '"':
                in_string = True
            elif ch == '(':
                depth += 1
            elif ch == ')':
                depth -= 1
                if depth == 0:
                    return source[start + 1:i]
        i += 1
    return ''


def literals_in(text):
    out = []
    for match in re.finditer(r'"((?:[^"\\]|\\.)*)"', text):
        value = match.group(1)
        if looks_visible(value):
            out.append(value)
    return out



# Text that is built in a variable and handed to a dialog later, the way the library manager's
# issue body was: no setMessage call nearby, so the scan above never sees it.
VARIABLES = ('desc', 'description', 'message', 'msg', 'body', 'summary', 'hint', 'subtitle')


# MCP tool results are protocol text for the AI client: tool names, JSON keys and result
# summaries are English there by design, and the MCP manager screen lists them beside those English
# tool names. The variable heuristic therefore does not apply to that package; the setMessage and
# Toast scan above still does, because that text is a real dialog.
MCP_PACKAGE = 'sketchware/plus/ai/mcp/'


def scan_built_text(path, source):
    if MCP_PACKAGE in path.replace('\\', '/'):
        return []
    hits = []
    pattern = re.compile(
        r'\b(?:String\s+)?(%s)\s*(?:\+)?=\s*([^;]*);' % '|'.join(VARIABLES))
    for match in pattern.finditer(source):
        for text in literals_in(match.group(2)):
            line = source[:match.start()].count('\n') + 1
            hits.append({'file': path, 'line': line, 'text': text})
    return hits


TEXT_BLOCK = re.compile(r'"""(.*?)"""', re.S)


def generated_ranges(source):
    """Character ranges of Java text blocks: generated code that cannot use our resources."""
    return [(m.start(), m.end()) for m in TEXT_BLOCK.finditer(source)]


def scan(path):
    try:
        source = open(path, encoding='utf-8').read()
    except Exception:
        return []
    hits = []
    seen = set()
    generated = generated_ranges(source)
    for call in CALLS:
        for match in re.finditer(re.escape(call), source):
            args = argument_list(source, match.end() - 1)
            if any(a <= match.start() <= b for a, b in generated):
                continue
            for text in literals_in(args):
                line = source[:match.start()].count('\n') + 1
                key = (line, text)
                if key in seen:
                    continue
                seen.add(key)
                hits.append({'file': path, 'line': line, 'text': text})
    hits.extend(scan_built_text(path, source))
    return hits


def main(argv):
    as_json = '--json' in argv
    roots = [a for a in argv[1:] if not a.startswith('--')] or ['app/src/main/java']
    hits = []
    for root in roots:
        if os.path.isfile(root):
            hits.extend(scan(root))
            continue
        for dirpath, _, files in os.walk(root):
            for name in files:
                if name.endswith('.java'):
                    hits.extend(scan(os.path.join(dirpath, name)))
    hits.sort(key=lambda h: (h['file'], h['line']))
    if as_json:
        print(json.dumps(hits, ensure_ascii=False, indent=2))
    else:
        for hit in hits:
            print('%s:%d: %s' % (hit['file'], hit['line'], hit['text'][:140]))
        print('\ninline user-visible literals in code: %d' % len(hits))
    return 1 if hits else 0


if __name__ == '__main__':
    sys.exit(main(sys.argv))
