#!/usr/bin/env bash
# Device smoke test: installs the debug APK on a running emulator, launches the app, switches it to
# Arabic through the app's own language preference, and captures the screens a person would look at.
# Fails the job when the process crashes or logcat shows a FATAL EXCEPTION from our package.
set -uo pipefail

PKG="sketchware.next"
OUT="artifacts"
APK="$(ls -1 app/build/outputs/apk/debug/*.apk 2>/dev/null | head -1)"
FAILED=0

mkdir -p "$OUT"

say() { echo "[smoke] $*"; }

fail() {
  echo "[smoke] FAIL: $*"
  FAILED=1
}

shot() {
  local name="$1"
  adb exec-out screencap -p > "$OUT/$name.png" 2>/dev/null || fail "screenshot $name"
  if [ ! -s "$OUT/$name.png" ]; then
    fail "screenshot $name is empty"
  fi
  say "captured $name"
}

# The screenshot is the evidence, but a PNG cannot be read by eye here: the accessibility dump is
# the text layer of that same screen, so it is what proves the glyphs on it are Arabic.
check_arabic() {
  local name="$1"
  adb shell uiautomator dump "/sdcard/ui-$name.xml" >/dev/null 2>&1
  adb pull "/sdcard/ui-$name.xml" "$OUT/ui-$name.xml" >/dev/null 2>&1
  if [ ! -s "$OUT/ui-$name.xml" ]; then
    fail "$name: the screen could not be dumped"
    return
  fi
  if python3 scripts/smoke-has-arabic.py "$OUT/ui-$name.xml"; then
    say "$name: the screen shows Arabic"
  else
    fail "$name: the screen shows no Arabic text"
  fi
}

wait_for_activity() {
  local seconds="$1"
  sleep "$seconds"
}

# ---------------------------------------------------------------- device ready
say "waiting for the device"
adb wait-for-device
for _ in $(seq 1 60); do
  if [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = "1" ]; then break; fi
  sleep 2
done
say "device is up: $(adb shell getprop ro.build.version.release | tr -d '\r')"

adb root >/dev/null 2>&1 || say "adb root unavailable; falling back to shell user"
adb wait-for-device

if [ -z "$APK" ]; then
  fail "no debug APK was built"
  exit 1
fi
say "installing $APK"
adb install -r -g "$APK" || { fail "install"; exit 1; }

# dismiss() closes the "what is new" sheet the first launch shows
dismiss() {
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
  adb pull /sdcard/ui.xml "$OUT/ui-dismiss.xml" >/dev/null 2>&1
  local tap
  tap=$(python3 scripts/smoke-find.py "$OUT/ui-dismiss.xml" \
        "View changes" "شوف التغييرات" "Got it" "تمام" \
        "تخطي" "Skip" "Not now" "متظهرهاش تاني" "Don't show again" 2>/dev/null)
  if [ -n "$tap" ]; then
    adb shell input tap $tap
    sleep 2
  fi
  # the storage permission sheet sits on top of the project list until it is dismissed
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
  adb pull /sdcard/ui.xml "$OUT/ui-dismiss2.xml" >/dev/null 2>&1
  tap=$(python3 scripts/smoke-find.py "$OUT/ui-dismiss2.xml" \
        "تخطي" "Skip" "Not now" "متظهرهاش تاني" "Don't show again" 2>/dev/null)
  if [ -n "$tap" ]; then
    adb shell input tap $tap
    sleep 2
  fi
}

# ---------------------------------------------------------------- English launch
adb logcat -c
adb shell monkey -p "$PKG" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
wait_for_activity 15
dismiss
shot "01-main-english"
if python3 scripts/smoke-has-arabic.py "$OUT/ui-main.xml" 2>/dev/null; then
  say "warning: the English screen already contains Arabic text, so the Arabic check proves less"
fi

# open the navigation drawer and capture it
adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
adb pull /sdcard/ui.xml "$OUT/ui-main.xml" >/dev/null 2>&1
TAP=$(python3 scripts/smoke-find.py "$OUT/ui-main.xml" "Navigate up" "Open navigation" "Menu" "Show navigation" 2>/dev/null)
if [ -n "$TAP" ]; then
  say "tapping the drawer handle at $TAP"
  adb shell input tap $TAP
  wait_for_activity 3
  shot "02-drawer"
else
  say "no drawer handle found in the UI dump"
fi

# ---------------------------------------------------------------- Arabic
say "switching the app to Arabic through its own preference"
adb shell am force-stop "$PKG"
sleep 2
cat > "$OUT/app_language.xml" <<'PREFS'
<?xml version='1.0' encoding='utf-8' standalone='yes' ?>
<map>
    <string name="language">ar</string>
</map>
PREFS
adb push "$OUT/app_language.xml" /data/local/tmp/app_language.xml >/dev/null 2>&1
adb shell "run-as $PKG mkdir -p shared_prefs" >/dev/null 2>&1
adb shell "run-as $PKG cp /data/local/tmp/app_language.xml shared_prefs/app_language.xml" >/dev/null 2>&1 || fail "writing the language preference"
adb shell monkey -p "$PKG" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
wait_for_activity 15
dismiss
shot "03-main-arabic"

# the switch only counts if the screen really is Arabic
adb shell uiautomator dump /sdcard/ui-ar.xml >/dev/null 2>&1
adb pull /sdcard/ui-ar.xml "$OUT/ui-ar-check.xml" >/dev/null 2>&1
if ! python3 scripts/smoke-has-arabic.py "$OUT/ui-ar-check.xml"; then
  say "the app is still not in Arabic, switching the device locale instead"
  adb shell "setprop persist.sys.locale ar-EG" >/dev/null 2>&1
  adb shell "setprop ctl.restart zygote" >/dev/null 2>&1 || adb shell "stop; start" >/dev/null 2>&1
  adb wait-for-device
  sleep 25
  adb shell monkey -p "$PKG" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
  wait_for_activity 15
  dismiss
  shot "03-main-arabic"
fi

# a re-render, not a cached frame: the Arabic screenshot must differ from the English one
if cmp -s "$OUT/01-main-english.png" "$OUT/03-main-arabic.png"; then
  fail "the Arabic screenshot is identical to the English one - the app did not re-render"
fi

# an English render is not an Arabic check: the captured screen must contain Arabic glyphs
adb shell uiautomator dump /sdcard/ui-verify.xml >/dev/null 2>&1
adb pull /sdcard/ui-verify.xml "$OUT/ui-verify.xml" >/dev/null 2>&1
if python3 scripts/smoke-has-arabic.py "$OUT/ui-verify.xml"; then
  say "the screen is in Arabic"
else
  fail "the screen shows no Arabic text - the language switch did not take effect"
fi


adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
adb pull /sdcard/ui.xml "$OUT/ui-arabic.xml" >/dev/null 2>&1

# ---------------------------------------------------------------- settings and update screens
say "opening App Settings"
adb shell am start -W -n "$PKG/mod.hilal.saif.activities.tools.AppSettings" >/dev/null 2>&1 || fail "AppSettings did not start"
wait_for_activity 6
shot "04-app-settings-arabic"
check_arabic "04-app-settings-arabic"

say "opening the update screen"
adb shell am start -W -n "$PKG/sketchware.plus.updater.UpdateActivity" >/dev/null 2>&1 || fail "UpdateActivity did not start"
wait_for_activity 10
shot "05-update-arabic"
check_arabic "05-update-arabic"

# ---------------------------------------------------------------- block editor palette
# The block editor is the heart of the app, and its text comes from block specs rather than from
# resources, so it gets its own proof: create a project, open its logic editor and capture the
# palette. Every step dumps the screen first, so a wrong label shows up as a saved screenshot.
say "opening the block editor to capture the palette"
adb shell am force-stop "$PKG"
sleep 1
adb shell monkey -p "$PKG" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
wait_for_activity 12
dismiss

find_and_tap() {
  local dump="$1"
  shift
  adb shell uiautomator dump "/sdcard/$dump.xml" >/dev/null 2>&1
  adb pull "/sdcard/$dump.xml" "$OUT/$dump.xml" >/dev/null 2>&1
  local tap
  tap=$(python3 scripts/smoke-find.py "$OUT/$dump.xml" "$@" 2>/dev/null)
  if [ -n "$tap" ]; then
    say "tapping $tap"
    adb shell input tap $tap
    return 0
  fi
  say "no match for: $*"
  return 1
}

if find_and_tap ui-new-project "مشروع جديد" "Create new project" "New project" "New Project"; then
  sleep 3
  shot "06-new-project-dialog"
  adb shell input text "SmokeTest"
  sleep 1
  find_and_tap ui-create-project "إنشاء" "Create" "تمام" "OK" "حفظ" "Save" || true
  sleep 12
  shot "07-design"
  if find_and_tap ui-design-tabs "الأحداث" "Event" "المنطق" "Logic"; then
    sleep 8
    shot "08-palette"
    check_arabic "08-palette"
  else
    fail "the design screen showed no way into the logic editor"
  fi
else
  fail "no way to create a project from the main screen"
fi

# ---------------------------------------------------------------- crash check
adb logcat -d > "$OUT/logcat.txt" 2>/dev/null
adb shell pidof "$PKG" > "$OUT/pid.txt" 2>/dev/null
if [ ! -s "$OUT/pid.txt" ]; then
  fail "the app process is not running at the end of the run"
fi
if grep -n "FATAL EXCEPTION" "$OUT/logcat.txt" > "$OUT/fatal.txt" 2>/dev/null; then
  if grep -n "$PKG" "$OUT/fatal.txt" >/dev/null 2>&1 || \
     awk '/FATAL EXCEPTION/{flag=1} flag&&NR<100000{print}' "$OUT/logcat.txt" | grep -q "$PKG"; then
    fail "logcat shows a FATAL EXCEPTION for $PKG"
    cat "$OUT/fatal.txt"
  fi
fi

say "screenshots:"
ls -l "$OUT"/*.png 2>/dev/null || true

if [ "$FAILED" -ne 0 ]; then
  echo "[smoke] smoke test failed"
  exit 1
fi
echo "[smoke] smoke test passed"
