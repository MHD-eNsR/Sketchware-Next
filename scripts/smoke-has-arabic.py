#!/usr/bin/env python3
"""True when a uiautomator dump contains Arabic text."""
import re
import sys

ARABIC = re.compile('[\u0600-\u06FF]')

try:
    text = open(sys.argv[1], encoding='utf-8', errors='ignore').read()
except Exception:
    sys.exit(1)

sys.exit(0 if ARABIC.search(text) else 1)
