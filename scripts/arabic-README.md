# Arabic coverage pipeline

How the Arabic pass over the UI works, so the next person does not have to rediscover it.

## The scripts

- `scripts/arabic-audit.py` walks every surface that renders text and reports, per screen, how much
  of it is Arabic. It reads layouts (text, hint, title, summary, contentDescription, and the rest),
  menus, `values/arrays.xml`, and Java/Kotlin literals inside UI calls. States: `ok`, `missing`
  (a resource key with no Arabic value), `hardcoded` (English written straight into the code), and
  `exempt` (a token that must not be translated).
  - `--json` gives one row per string, `--strict` exits non-zero while anything visible is English.
  - `NON_TEXT_LITERALS` lists identifiers and placeholders that are deliberately not prose.
- `scripts/apply-arabic.py` moves hardcoded English into resources. It reads
  `scripts/arabic-map.json` (`"English": "عربي"`, or `{"ar": ..., "key": "existing_key"}` to reuse a
  key) and then rewrites layout and menu attributes, and Java literals in UI calls, to
  `getString(R.string.x)` inside activities and fragments, or `Helper.getResString(R.string.x)`
  everywhere else (static contexts, adapters, services). It adds the missing `R` and `Helper`
  imports itself. `--dry-run` shows what it would touch.
- `scripts/smoke-test.sh` + `scripts/smoke-find.py` + `scripts/smoke-has-arabic.py` run on the
  emulator job: install, launch, open the drawer, switch to Arabic through the app's own preference,
  screenshot the main screen, App Settings and the update screen, fail on a FATAL EXCEPTION, and
  fail if the "Arabic" screenshot contains no Arabic glyphs.

## Rules learned the hard way

- Only rewrite literals that are passed to something that displays text. A broader pass was tried and
  reverted: it also rewrote constants the code compares or sends (`StoreItem.TYPE_BLOCK`), which is a
  behaviour change, not a translation.
- The literal scanner must not span line breaks, or it swallows whole methods and misses the short
  strings inside them.
- Strings that are compared or sent as data stay in English: report reasons, colour sentinels
  (`NONE`, `TRANSPARENT`), ad-size constants, signing algorithms, gravity names.
- XML attribute values can carry `&amp;`; unescape before looking a string up in the map.
- `values-ar/themes.xml` sets the Arabic typeface only. English keeps the system font.
- Code editors stay monospace on purpose; `Typefaces.regular/bold` handle the rest.

## Where it stands

1,606 of 1,795 pieces are done. What is left is 124 strings inside 37 layouts that nothing inflates,
and 65 tokens that must stay English. See the handover message for the exact list.
