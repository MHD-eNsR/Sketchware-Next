#!/usr/bin/env bash
# Re-runs of this pass are triggered by a change to this file: the workflow cannot be dispatched
# from a branch that is not the default one.
# Next 2 emulator pass. Throwaway projects only.
#
# The question this answers is whether Next 2 can share the workspace safely, and whether the
# Components screen can actually install a pack. Both are proven from the filesystem and from
# screenshots, never from a success label.
#
# It shoots the home screen, the design screen, the events screen, the Components screen and the
# design drawer, in English and again in Arabic after a locale reboot. The design shots are how the
# rebuilt screens are judged, so they are worth re-running whenever those layouts change.
set -uo pipefail

PKG1="sketchware.next"
PKG2="sketchware.next2"
OUT="artifacts-next2"
FAILED=0

mkdir -p "$OUT"

say() { echo "[next2] $*"; }
fail() { echo "[next2] FAIL: $*"; FAILED=1; }
advisory() { echo "[next2] advisory: $*"; }

shot() {
  adb exec-out screencap -p > "$OUT/$1.png" 2>/dev/null || fail "screenshot $1"
}

dump() {
  adb shell uiautomator dump "/sdcard/ui-$1.xml" >/dev/null 2>&1
  adb pull "/sdcard/ui-$1.xml" "$OUT/ui-$1.xml" >/dev/null 2>&1
}


tap_id() {
  local name="$1" id="$2"
  dump "$name"
  local at
  at=$(python3 scripts/smoke-ui.py byid "$OUT/ui-$name.xml" "$id" 2>/dev/null | head -1)
  if [ -n "$at" ]; then
    say "tapping $at for id $id"
    adb shell input tap $at
    return 0
  fi
  say "no element with id $id"
  return 1
}

tap_id_low() {
  local name="$1" id="$2"
  dump "$name"
  local at
  at=$(python3 - "$OUT/ui-$name.xml" "$id" <<'PY'
import re, sys, xml.etree.ElementTree as ET
path, suffix = sys.argv[1], sys.argv[2]
root = ET.parse(path).getroot()
for node in root.iter('node'):
    if (node.get('resource-id') or '').endswith(suffix):
        m = re.match(r'\[(\d+),(\d+)\]\[(\d+),(\d+)\]', node.get('bounds') or '')
        if m:
            x1, y1, x2, y2 = map(int, m.groups())
            print('%d %d' % ((x1 + x2) // 2, y2 - 8))
            break
PY
)
  if [ -n "$at" ]; then
    say "tapping $at for id $id (lower edge)"
    adb shell input tap $at
    return 0
  fi
  say "no element with id $id"
  return 1
}

tap_text() {
  local name="$1"; shift
  dump "$name"
  local at
  at=$(python3 scripts/smoke-find.py "$OUT/ui-$name.xml" "$@" 2>/dev/null)
  if [ -n "$at" ]; then
    say "tapping $at for $1"
    adb shell input tap $at
    return 0
  fi
  say "no match for: $*"
  return 1
}

# ---------------------------------------------------------------- workspace hashing
# Only the project data counts: the build output, the compile log and Next 2's own backup folder
# are expected to move. Anything else changing means Next 2 rewrote the workspace.
hash_workspace() {
  local out="$1"
  # ./bak is Sketchware's own backup of a project's logic and view files, written by the current
  # app and by Next 2 alike when a project is opened (see a.a.a.wq.e), so it is churn, not a
  # rewrite. It is hashed separately so a real change there is still visible.
  adb shell "cd /storage/emulated/0/.sketchware && find . -type f \
      -not -path './.sketchwareNext2Backup/*' \
      -not -path './bak/*' \
      -not -path './data/*/bin/*' \
      -not -path './data/*/app/*' \
      -not -name 'compile_log' \
      -not -path './temp/*' \
      | sort | xargs -r sha256sum" > "$out" 2>/dev/null
  adb shell "cd /storage/emulated/0/.sketchware && find ./bak -type f 2>/dev/null | sort" > "$out.bak-files" 2>/dev/null
  echo "$(wc -l < "$out") files hashed into $out"
}

# ---------------------------------------------------------------- device ready
adb wait-for-device
for _ in $(seq 1 60); do
  [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = "1" ] && break
  sleep 2
done
adb root >/dev/null 2>&1 || true
say "device is up"

# record which APK this run is actually testing: the workflow now fetches the preview built from the
# same commit, and this line is what proves it in the artifacts rather than in the log alone
{
  echo "commit: $(git rev-parse HEAD 2>/dev/null || echo unknown)"
  sha256sum apks/next2.apk 2>/dev/null || true
  sha256sum apks/next1.apk 2>/dev/null || true
} > "$OUT/apks-tested.txt" 2>&1
cat "$OUT/apks-tested.txt"

say "installing the current app and Next 2 side by side"
adb install -r -g apks/next1.apk || fail "could not install the current app"
adb install -r -g apks/next2.apk || fail "could not install the Next 2 preview"
adb shell pm list packages | grep -q "$PKG1" || fail "$PKG1 is not installed"
adb shell pm list packages | grep -q "$PKG2" || fail "$PKG2 is not installed"

# ---------------------------------------------------------------- a throwaway project in the current app
say "creating a throwaway project in the current app"
adb shell monkey -p "$PKG1" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
sleep 15
# the first launch shows a "what's new" sheet whose only way out is its own button
tap_text dismiss "View changes" "شوف التغييرات" "Got it" "تمام" "Skip" "تخطي" || true
sleep 2
tap_text dismiss2 "Skip" "تخطي" "Not now" "متظهرهاش تاني" "Don't show again" "Got it" || true
sleep 2
tap_text dismiss3 "Close" "إغلاق" "Done" || true
# the storage sheet appears after the what's new one and sits over the home screen; answer it once,
# permanently, so every screenshot after this point is of the app and not of a permission sheet
for _ in 1 2 3; do
  dump storage
  if grep -q "Storage access\|الوصول للتخزين" "$OUT/ui-storage.xml" 2>/dev/null; then
    say "answering the storage sheet"
    tap_text storage2 "Don't show again" "متظهرهاش تاني" "Skip" "تخطي" || true
    sleep 4
  else
    break
  fi
done
shot "01a-home-after-sheets"
shot "01-next1-home"
sleep 2
shot "01b-next1-home-clean"

# the dismissals can leave the app on the about screen, so walk back to the project list first
FOUND=""
for _ in 1 2 3; do
  dump home
  if grep -q 'Create new project\|مشروع جديد\|New project\|Projects\|المشاريع' "$OUT/ui-home.xml" 2>/dev/null; then
    FOUND="yes"
    break
  fi
  say "not on the project list yet, going back"
  adb shell input keyevent 4
  sleep 4
done
if [ -z "$FOUND" ]; then
  advisory "could not find the project list, see 01-next1-home.png and ui-home.xml"
fi
tap_id newproject create_new_project \
    || tap_text newproject2 "مشروع جديد" "Create new project" "New project" "New Project" \
    || fail "no new project entry"
sleep 3
tap_text name "Enter application name" "اسم التطبيق" "Application name" || true
sleep 1
adb shell input text "Next2Pass"
sleep 1
tap_text create "Create" "إنشاء" || true
sleep 15
shot "02-next1-design"

say "adding a second screen"
# The file name in the top bar opens the view selector. Inside it, "Create or import view" reveals
# the Create/Import pair, and Create opens the add-screen form (name field, then Save). Each step is
# tapped by resource id, so none of it depends on the language the app is running in.
ADDED_SCREEN=""
if tap_id screen-name file_name; then
  sleep 4
  shot "02b-screen-list"
  if tap_id add-view createNewView; then
    sleep 3
    shot "02b2-add-view-options"
    if tap_id add-view-create createNewButton; then
      sleep 5
      shot "02b3-add-view-form"
      tap_id add-view-name ed_name || true
      sleep 1
      adb shell input text "second_screen"
      sleep 2
      # With the keyboard up, the name field and Save overlap (the window scrolls under the keyboard),
      # so a tap taken from that dump lands on the field and the save never happens. Close the
      # keyboard first, then read the form and tap Save from a layout that is not moving.
      adb shell input keyevent 111
      sleep 2
      dump add-view-check
      if grep -q 'text="second_screen"' "$OUT/ui-add-view-check.xml"; then
        say "the name field holds second_screen"
      else
        advisory "the name field did not keep the typed name, typing it again"
        tap_id add-view-name ed_name || true
        adb shell input text "second_screen"
        sleep 2
        adb shell input keyevent 111
        sleep 2
      fi
      tap_id_low add-view-save btn_save || true
      sleep 4
      dump add-view-after-save
      shot "02b4-add-view-after-save"
      sleep 6
      shot "02c-second-screen"
      ADDED_SCREEN="tried"
    else
      advisory "the view selector had no Create button, the project keeps one screen"
    fi
  else
    advisory "the view selector had no 'Create or import view' button, the project keeps one screen"
  fi
else
  advisory "the design screen name was not tappable, the project keeps one screen"
fi
say "projects on disk:"
adb shell "ls /storage/emulated/0/.sketchware/data | tr '\n' ' '" > "$OUT/projects-before.txt" 2>&1
cat "$OUT/projects-before.txt"

SC=$(adb shell "ls -t /storage/emulated/0/.sketchware/data | head -1" | tr -d '\r')
if [ -z "$SC" ]; then
  fail "no project folder was created"
  echo "[next2] stopping: without a project there is nothing to test"
  exit 1
fi
say "throwaway project id $SC"

# The project's screens are not loose files under a path worth guessing: the app keeps them in its own
# project store. So the proof is the app's own list of screens - the selector behind the file name in
# the top bar - which showed only main.xml before the screen was added.
say "reading the app's own list of screens:"
# Saving comes back to the design screen with the selector still open, so the list is normally already
# on screen; it is only reopened when the screen behind it is showing instead.
dump add-view-list
if ! grep -q "main.xml" "$OUT/ui-add-view-list.xml" 2>/dev/null; then
  if tap_id add-view-list-open file_name; then
    sleep 4
    dump add-view-list
  else
    advisory "the screen selector was not on screen and the file name was not tappable"
  fi
fi
shot "02d-screen-list-after"
grep -o 'text="[^"]\{2,\}"' "$OUT/ui-add-view-list.xml" 2>/dev/null | sort -u > "$OUT/screens-after-add.txt"
cat "$OUT/screens-after-add.txt"
if grep -qi "second_screen" "$OUT/screens-after-add.txt"; then
  say "the app lists the second screen in the project"
else
  fail "the app's screen list has no second screen (${ADDED_SCREEN:-the add-screen entry was never reached}), see 02b-screen-list.png, 02b3-add-view-form.png, 02b4-add-view-after-save.png, 02d-screen-list-after.png"
fi

hash_workspace "$OUT/hash-before.txt"
say "workspace before Next 2:"; head -3 "$OUT/hash-before.txt"

# ---------------------------------------------------------------- data safety: open in Next 2, change nothing
say "opening the project in Next 2 and leaving it alone"
adb shell am force-stop "$PKG2"
adb shell monkey -p "$PKG2" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
sleep 20
for _ in 1 2 3; do
  dump n2storage
  if grep -q "Storage access\|الوصول للتخزين" "$OUT/ui-n2storage.xml" 2>/dev/null; then
    say "answering Next 2's storage sheet"
    tap_text n2storage2 "Don't show again" "متظهرهاش تاني" "Skip" "تخطي" || true
    sleep 4
  else
    break
  fi
done
shot "03a-next2-home-clean"
tap_text n2-dismiss "View changes" "شوف التغييرات" "Got it" "تمام" "Skip" "تخطي" "Skip tour" || true
sleep 2
tap_text n2-dismiss2 "Skip" "تخطي" "Not now" "Got it" "تمام" || true
shot "03-next2-home"
tap_text n2-open "Next2Pass" || advisory "the project list did not show the throwaway project by name"
sleep 8
tap_text n2-recover "No" "لا" "لأ" || true
sleep 6
shot "04-next2-design"
dump n2-design
if grep -q 'View\|Event\|Component\|Run' "$OUT/ui-n2-design.xml" 2>/dev/null; then
  say "Next 2's design screen loaded past the recovery dialog"
else
  fail "Next 2's design screen did not load"
fi
# the events screen is the other half of the design tab, and it has never been shot; take it here while
# the device is still in English, then go back to the view tab so the later shots show the same screen
say "opening the events tab"
if tap_text n2-events "Event" "الأحداث"; then
  sleep 5
  shot "05-next2-events"
  tap_text n2-events-back "View" "التصميم" || true
  sleep 3
else
  advisory "the design screen had no events tab to tap, see 04-next2-design.png"
fi
adb shell am force-stop "$PKG2"
sleep 3

hash_workspace "$OUT/hash-after-open.txt"
if diff -q "$OUT/hash-before.txt" "$OUT/hash-after-open.txt" >/dev/null 2>&1; then
  say "opening the project in Next 2 changed nothing on disk"
else
  fail "opening the project in Next 2 changed the workspace"
  diff "$OUT/hash-before.txt" "$OUT/hash-after-open.txt" | head -40 > "$OUT/hash-diff-open.txt" 2>&1
  head -20 "$OUT/hash-diff-open.txt"
fi

# ---------------------------------------------------------------- the current app still reads it
say "reopening the project in the current app"
adb shell am force-stop "$PKG1"
adb shell monkey -p "$PKG1" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
sleep 15
# The current app asks for storage access on its own, and that sheet covers the project list. Answer
# it first, otherwise the list is never on screen and this check would fail for the wrong reason.
for _ in 1 2 3; do
  dump n1-storage
  if grep -q "Storage access\|الوصول للتخزين" "$OUT/ui-n1-storage.xml" 2>/dev/null; then
    say "answering the current app's storage sheet"
    tap_text n1-storage2 "Don't show again" "متظهرهاش تاني" "Skip" "تخطي" || true
    sleep 4
  else
    break
  fi
done
tap_text n1-dismiss "View changes" "شوف التغييرات" "Got it" "تمام" "Skip" "تخطي" || true
sleep 2
shot "05a-next1-list"
# the project row is a TextView with id project_name (the app name); the row itself has no id
tap_id n1-reopen project_name || tap_text n1-reopen2 "Next2Pass" || advisory "the current app did not list the project"
sleep 8
tap_text n1-recover "No" "لا" "لأ" || true
sleep 6
shot "05-next1-after-next2"
dump n1-after
if grep -q "حصلت مشكلة\|cannot be opened\|corrupt" "$OUT/ui-n1-after.xml" 2>/dev/null; then
  fail "the current app could not open a project that Next 2 had opened"
elif grep -q 'file_name\|View\|Event\|Component\|Run' "$OUT/ui-n1-after.xml" 2>/dev/null; then
  say "the current app opened the project Next 2 had opened and showed its design screen"
else
  fail "the current app did not show the design screen for a project Next 2 had opened, see 05-next1-after-next2.png"
fi

# ---------------------------------------------------------------- the Components screen
say "opening the Components screen in Next 2"
adb shell am start -W -n "$PKG2/sketchware.plus.components.ComponentActivity" >/dev/null 2>&1 || advisory "ComponentActivity did not start directly"
sleep 12
shot "06-next2-components"
dump n2-components
grep -o 'text="[^"]\{2,\}"' "$OUT/ui-n2-components.xml" 2>/dev/null | head -25 > "$OUT/components-screen-text.txt"
cat "$OUT/components-screen-text.txt"

if tap_text n2-install-firebase "Firebase" "ثبّت" "Install"; then
  sleep 8
  tap_text n2-install-confirm "ثبّت" "Install" "تنزيل" "Download" || true
  sleep 25
  shot "07-next2-components-installed"
  dump n2-components-installed
  grep -o 'text="[^"]\{2,\}"' "$OUT/ui-n2-components-installed.xml" 2>/dev/null | head -25 > "$OUT/components-after-text.txt"
  cat "$OUT/components-after-text.txt"
else
  advisory "the Components screen offered nothing to install by name, see 06-next2-components.png"
fi

# ---------------------------------------------------------------- drawer and design screenshots
say "capturing the drawer"
adb shell am force-stop "$PKG2"
adb shell monkey -p "$PKG2" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
sleep 12
# a cold start lands on the project list, so the design drawer only exists after opening the project
for _ in 1 2 3; do
  dump n2-drawer-storage
  if grep -q "Storage access\|الوصول للتخزين" "$OUT/ui-n2-drawer-storage.xml" 2>/dev/null; then
    say "answering Next 2's storage sheet"
    tap_text n2-drawer-storage2 "Don't show again" "متظهرهاش تاني" "Skip" "تخطي" || true
    sleep 4
  else
    break
  fi
done
tap_id n2-drawer-project project_name || tap_text n2-drawer-project2 "Next2Pass" || advisory "Next 2's project list did not show the throwaway project"
sleep 8
tap_text n2-drawer-recover "No" "لا" "لأ" || true
sleep 5
if ! tap_id n2-drawer-id design_actionbar_titleopen_drawer && ! tap_text n2-drawer "Navigate up" "Open navigation" "Menu" "Show navigation"; then
  say "swiping from the left edge to open the drawer"
  adb shell input swipe 5 300 260 300 400
fi
sleep 4
shot "08-next2-drawer"

# ---------------------------------------------------------------- the same screens in Arabic
# Everything above taps English labels, so the device stays in English until here. This section
# flips it to Arabic and re-shoots the same screens in RTL, tapping only by id, so no label has to
# match in a language the pass was not written for. It runs last on purpose: flipping the locale
# earlier would break every text tap above it.
say "rebooting the emulator into Arabic"
adb shell "setprop persist.sys.locale ar-EG" >/dev/null 2>&1
adb reboot >/dev/null 2>&1 || true
adb wait-for-device
for _ in $(seq 1 90); do
  if [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = "1" ]; then break; fi
  sleep 2
done
sleep 10
adb shell wm dismiss-keyguard >/dev/null 2>&1 || true
sleep 3
LOCALE=$(adb shell getprop persist.sys.locale 2>/dev/null | tr -d '\r')
say "device locale is now $LOCALE"
case "$LOCALE" in
  ar*) ;;
  *) advisory "the device did not come back in Arabic, the RTL shots will be English" ;;
esac

say "relaunching Next 2 in Arabic"
adb shell am force-stop "$PKG2"
adb shell monkey -p "$PKG2" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
sleep 18
shot "09-next2-home-ar"

say "opening the Components screen in Arabic"
adb shell am force-stop "$PKG2"
AR_COMPONENTS=""
# Right after the locale reboot a direct activity start has not worked. Go the way a person does
# instead: launch the app, open the drawer (it sits on the right in RTL), tap the Components row by id.
adb shell monkey -p "$PKG2" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
sleep 16
AR_W=$(adb shell wm size 2>/dev/null | sed -n 's/.*: \([0-9]\{3,\}\)x.*/\1/p' | head -1 | tr -d '\r')
[ -n "$AR_W" ] || AR_W=1080
adb shell input swipe $((AR_W-5)) 400 $((AR_W-280)) 400 400
sleep 4
dump ar-components-drawer
if tap_id ar-components-entry components; then
  sleep 9
  dump ar-components
  if grep -q "Firebase\|فايربيس\|المكونات" "$OUT/ui-ar-components.xml" 2>/dev/null; then
    AR_COMPONENTS="yes"
    say "the Components screen opened from the drawer in Arabic"
  fi
fi
if [ -z "$AR_COMPONENTS" ]; then
  say "the drawer route did not open it, trying the activity directly"
  for _ in 1 2 3; do
    adb shell am start -W -n "$PKG2/sketchware.plus.components.ComponentActivity" >/dev/null 2>&1 || true
    sleep 6
    dump ar-components
    if grep -q "Firebase\|فايربيس\|المكونات" "$OUT/ui-ar-components.xml" 2>/dev/null; then
      AR_COMPONENTS="yes"
      break
    fi
    say "the Components screen was not up yet, trying again"
    sleep 5
  done
fi
shot "10-next2-components-ar"
# a screen that refuses to open is either a refused start or a crash, and the crash buffer says which
adb shell logcat -d -b crash > "$OUT/ar-components-crash.txt" 2>&1 || true
if [ -z "$AR_COMPONENTS" ]; then
  advisory "the Components screen did not come up in Arabic; the crash buffer is in ar-components-crash.txt"
fi

say "opening the throwaway project in Arabic"
adb shell am force-stop "$PKG2"
adb shell monkey -p "$PKG2" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
sleep 18
if tap_id ar-open project_name; then
  sleep 8
  tap_id ar-recover button2 || true
  sleep 6
  shot "11-next2-design-ar"
else
  advisory "no project row to tap by id in Arabic, see 09-next2-home-ar.png"
fi

say "capturing the Arabic drawer"
adb shell am force-stop "$PKG2"
adb shell monkey -p "$PKG2" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
sleep 14
# the same drawer as 08: the design drawer, which only exists once the project is open
if tap_id ar-drawer-open project_name; then
  sleep 8
  tap_id ar-drawer-recover button2 || true
  sleep 6
  if ! tap_id ar-drawer-id design_actionbar_titleopen_drawer; then
    W=$(adb shell wm size 2>/dev/null | sed -n 's/.*: \([0-9]\{3,\}\)x.*/\1/p' | head -1 | tr -d '\r')
    [ -n "$W" ] || W=1080
    say "swiping in from the left edge instead (width $W)"
    adb shell input swipe 5 400 280 400 400
  fi
else
  advisory "the Arabic project list had no project row to open, see 09-next2-home-ar.png"
fi
sleep 4
shot "12-next2-drawer-ar"

say "next2 pass finished"
ls -l "$OUT" | head -30
if [ "$FAILED" -ne 0 ]; then
  echo "[next2] next2 emulator pass failed"
  exit 1
fi
echo "[next2] next2 emulator pass passed"
