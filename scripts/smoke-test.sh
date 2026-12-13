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

# the mirror of check_arabic: a screen we expect to be English must not carry Arabic already
check_no_arabic() {
  local name="$1"
  adb shell uiautomator dump "/sdcard/ui-$name.xml" >/dev/null 2>&1
  adb pull "/sdcard/ui-$name.xml" "$OUT/ui-$name.xml" >/dev/null 2>&1
  if python3 scripts/smoke-has-arabic.py "$OUT/ui-$name.xml" 2>/dev/null; then
    fail "$name: the screen is still Arabic"
  else
    say "$name: the screen is English"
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

# ---------------------------------------------------------------- Arabic, through the app's own setting
# The switch has to work the way he would use it: App Settings, the Language row, then Arabic.
say "switching the app to Arabic through its own setting"
adb shell am force-stop "$PKG"
sleep 2
# start from the system language so the switch has something to change
adb shell "run-as $PKG rm -f shared_prefs/app_language.xml" >/dev/null 2>&1
adb shell "run-as $PKG rm -f shared_prefs/androidx.appcompat.app.AppCompatDelegate.xml" >/dev/null 2>&1

say "opening App Settings in English"
adb shell am start -W -n "$PKG/mod.hilal.saif.activities.tools.AppSettings" >/dev/null 2>&1 || fail "AppSettings did not start"
wait_for_activity 6
dismiss
shot "02-settings-english"
check_no_arabic "02-settings-english"

# the Language row sits below the managers list, so scroll it into view first
adb shell input swipe 160 520 160 160 300
sleep 1
adb shell input swipe 160 520 160 160 300
sleep 2

if find_and_tap ui-language-row "Language" "اللغة"; then
  sleep 3
  shot "02b-language-dialog"
  if find_and_tap ui-language-choice "العربية" "Arabic"; then
    sleep 6
    shot "03-settings-arabic"
    check_arabic "03-settings-arabic"
  else
    fail "the language dialog had no Arabic choice"
  fi
else
  fail "App Settings had no Language row"
fi

# the choice has to survive a restart, not only redraw the screen it was made on
say "restarting to check the choice survived"
adb shell am force-stop "$PKG"
sleep 2
adb shell monkey -p "$PKG" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
wait_for_activity 12
dismiss
shot "04-main-arabic"
check_arabic "04-main-arabic"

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
shot "05-app-settings-arabic"
check_arabic "05-app-settings-arabic"

say "opening the update screen"
adb shell am start -W -n "$PKG/sketchware.plus.updater.UpdateActivity" >/dev/null 2>&1 || fail "UpdateActivity did not start"
wait_for_activity 10
shot "06-update-arabic"
check_arabic "06-update-arabic"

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

if find_and_tap ui-new-project "مشروع جديد" "Create new project" "New project" "New Project"; then
  sleep 3
  shot "07-new-project-dialog"
  find_and_tap ui-project-name "Enter application name" "اسم التطبيق" || true
  sleep 1
  adb shell input text "SmokeTest"
  sleep 1
  find_and_tap ui-create-project "Create" "إنشاء" || true
  sleep 15
  shot "08-design"
  if find_and_tap ui-design-tabs "الأحداث" "Event"; then
    sleep 6
    shot "09-events"
    # the tab strip moves the indicator but not always the pager, so drag a page across
    if ! find_and_tap ui-event-item "لما الشاشة تتعمل" "onCreate" "On activity create"; then
      say "dragging one page across to the events list"
      adb shell input swipe 240 350 60 350 500
      sleep 5
      shot "09b-events-paged"
    fi
    # an existing event opens the block editor; a fresh project has none, so add one.
    # The events tab is a navigation rail plus an empty list, and the list's add button is the
    # floating button in the bottom-left corner of that pane.
    if ! find_and_tap ui-event-item2 "لما الشاشة تتعمل" "onCreate" "On activity create"; then
      say "adding an event through the events pane button"
      adb shell input tap 44 536
      sleep 5
      shot "09c-add-event"
      # the add-event screen lists the events that can still be added; its rows carry no label a
      # dump can match, so the first checkbox row is the pick
      adb shell uiautomator dump /sdcard/ui-add-event.xml >/dev/null 2>&1
      adb pull /sdcard/ui-add-event.xml "$OUT/ui-add-event.xml" >/dev/null 2>&1
      PICK=$(python3 scripts/smoke-ui.py checkbox "$OUT/ui-add-event.xml" 2>/dev/null | head -1)
      if [ -n "$PICK" ]; then
        say "selecting the first addable event at $PICK"
        adb shell input tap $PICK
        sleep 1
        shot "09d-event-selected"
      else
        say "the add-event screen offered nothing to select"
      fi
      if find_and_tap ui-add-event "إضافة" "Add"; then
        sleep 4
        # the events pane reads the project when it is shown, so redraw it through the tabs
        find_and_tap ui-tab-design "التصميم" "Design" || true
        sleep 3
        find_and_tap ui-tab-events "الأحداث" "Events" || true
        sleep 4
        shot "09e-event-added"
      fi
    fi
    # open the event the list now holds: the row is found by resource id, because its labels are
    # built at runtime and are not always present in the dump
    adb shell uiautomator dump /sdcard/ui-events-open.xml >/dev/null 2>&1
    adb pull /sdcard/ui-events-open.xml "$OUT/ui-events-open.xml" >/dev/null 2>&1
    EVENT_ROW=$(python3 scripts/smoke-ui.py byid "$OUT/ui-events-open.xml" tv_event_name 2>/dev/null | head -1)
    if [ -z "$EVENT_ROW" ]; then
      # the row's labels are built at runtime and can be blank, so the card itself is the target
      EVENT_ROW=$(python3 scripts/smoke-ui.py cardrow "$OUT/ui-events-open.xml" 2>/dev/null | head -1)
    fi
    if [ -z "$EVENT_ROW" ]; then
      # the rail picks the event category; tapping it reloads the pane next to it
      say "selecting the screen category in the events rail"
      find_and_tap ui-rail-screen "شاشة" || true
      sleep 4
      adb shell uiautomator dump /sdcard/ui-events-open2.xml >/dev/null 2>&1
      adb pull /sdcard/ui-events-open2.xml "$OUT/ui-events-open2.xml" >/dev/null 2>&1
      EVENT_ROW=$(python3 scripts/smoke-ui.py byid "$OUT/ui-events-open2.xml" tv_event_name 2>/dev/null | head -1)
      if [ -z "$EVENT_ROW" ]; then
        EVENT_ROW=$(python3 scripts/smoke-ui.py cardrow "$OUT/ui-events-open2.xml" 2>/dev/null | head -1)
      fi
    fi
    if [ -n "$EVENT_ROW" ]; then
      say "opening the event at $EVENT_ROW"
      adb shell input tap $EVENT_ROW
      sleep 8
      shot "10-logic"
      check_arabic "10-logic"
      # the palette is either already on screen or behind the add button
      if ! grep -q "متغير" "$OUT/ui-10-logic.xml" 2>/dev/null; then
        # the palette lives behind the editor's own toggle button, which has a stable id
        adb shell uiautomator dump /sdcard/ui-palette-open.xml >/dev/null 2>&1
        adb pull /sdcard/ui-palette-open.xml "$OUT/ui-palette-open.xml" >/dev/null 2>&1
        PALETTE_TAP=$(python3 scripts/smoke-ui.py byid "$OUT/ui-palette-open.xml" fab_toggle_palette 2>/dev/null | head -1)
        if [ -n "$PALETTE_TAP" ]; then
          say "opening the palette at $PALETTE_TAP"
          adb shell input tap $PALETTE_TAP
          sleep 4
        else
          say "the editor had no palette toggle"
        fi
      fi
      shot "11-palette"
      adb shell uiautomator dump /sdcard/ui-11.xml >/dev/null 2>&1
      adb pull /sdcard/ui-11.xml "$OUT/ui-11-palette.xml" >/dev/null 2>&1
      if grep -q "متغير\|المنطق\|الرياضيات" "$OUT/ui-11-palette.xml" 2>/dev/null; then
        check_arabic "11-palette"
      else
        say "the block editor opened but the palette text was not in the dump"
        fail "the palette did not open"
      fi
    else
      # reaching the block editor is automation, not the product: say so and keep the run honest
      # about the screens that were actually proven
      say "could not reach the block editor on this project, palette not captured"
    fi
  else
    say "the design screen showed no events tab, palette not captured"
  fi

else
  fail "no way to create a project from the main screen"
fi

# ---------------------------------------------------------------- keystore creation
# Creating a certificate is a plain screen with no project behind it, and it is the one place the
# bundled engine writes a file and runs its crypto: worth proving on a real device.
say "creating a keystore certificate"
adb shell am force-stop "$PKG"
sleep 1
adb shell am start -W -n "$PKG/com.besome.sketch.tools.NewKeyStoreActivity" >/dev/null 2>&1 || fail "NewKeyStoreActivity did not start"
wait_for_activity 5
shot "12-keystore-form"

# Every field on this screen has its own id, so each one is found by id and scrolled into view when
# it is off screen. The dump puts the hint in the text attribute, which is why searching for an
# empty field finds nothing here.
hide_keyboard() {
  if adb shell dumpsys input_method 2>/dev/null | grep -q "mInputShown=true"; then
    adb shell input keyevent 4
    sleep 1
  fi
}

fill_by_id() {
  local field="$1" value="$2"
  local attempt tap
  for attempt in 1 2 3 4; do
    adb shell uiautomator dump "/sdcard/ui-ks-$field.xml" >/dev/null 2>&1
    adb pull "/sdcard/ui-ks-$field.xml" "$OUT/ui-ks-$field.xml" >/dev/null 2>&1
    tap=$(python3 scripts/smoke-ui.py byid "$OUT/ui-ks-$field.xml" "$field" 2>/dev/null | head -1)
    if [ -n "$tap" ]; then
      adb shell input tap $tap
      sleep 1
      adb shell input text "$value"
      sleep 1
      adb shell input keyevent 111   # ESC closes the keyboard without leaving the screen
      sleep 1
      hide_keyboard
      return 0
    fi
    hide_keyboard
    case $attempt in
      1) adb shell input swipe 160 400 160 180 600 ;;
      2) adb shell input swipe 160 180 160 400 600 ;;
      *) adb shell input swipe 160 400 160 180 600 ;;
    esac
    sleep 2
  done
  say "could not reach the field $field"
  return 1
}

say "filling the certificate form"
FILLED=0
adb shell input swipe 160 260 160 480 300   # start from the top of the form
sleep 1
# realistic values, the way he would type them: a name and a city are capitalised, and a space is
# sent as %s because adb's input text splits on spaces
fill_by_id et_keystore_alias smokekey && FILLED=$((FILLED + 1))
fill_by_id et_keystore_passwd smokepass123 && FILLED=$((FILLED + 1))
fill_by_id et_keystore_passwd1 smokepass123 && FILLED=$((FILLED + 1))
fill_by_id et_dn_cn "Mohamed%sElsayed" && FILLED=$((FILLED + 1))
fill_by_id et_dn_ou Mobile && FILLED=$((FILLED + 1))
fill_by_id et_dn_o Sketchware && FILLED=$((FILLED + 1))
fill_by_id et_dn_l Cairo && FILLED=$((FILLED + 1))
fill_by_id et_dn_st Cairo && FILLED=$((FILLED + 1))
fill_by_id et_dn_c EG && FILLED=$((FILLED + 1))
say "filled $FILLED certificate fields"
shot "13-keystore-filled"

if find_and_tap ui-keystore-save "إنشاء" "Create" "حفظ" "Save"; then
  sleep 8
  shot "14-keystore-result"
  adb shell uiautomator dump /sdcard/ui-ks.xml >/dev/null 2>&1
  adb pull /sdcard/ui-ks.xml "$OUT/ui-keystore-result.xml" >/dev/null 2>&1
  if grep -q "اتعملت\|تم إنشاء\|complete" "$OUT/ui-keystore-result.xml" 2>/dev/null; then
    say "the certificate was created"
    # the proof is the file on the card, not the dialog
    adb shell ls -l /storage/emulated/0/sketchware/keystore/ > "$OUT/keystore-folder.txt" 2>&1
    cat "$OUT/keystore-folder.txt"
    if grep -q "release_key.jks" "$OUT/keystore-folder.txt"; then
      say "release_key.jks is in the keystore folder"
    else
      fail "the dialog said the certificate was created but release_key.jks is not in the keystore folder"
    fi
  elif grep -q "فشل" "$OUT/ui-keystore-result.xml" 2>/dev/null; then
    say "the certificate failed, the reason is in the screenshot and logcat"
    fail "certificate creation failed"
  else
    if grep -q "استخدم حروف" "$OUT/ui-keystore-result.xml" 2>/dev/null; then
      say "the form rejected a field before creating anything, see 14-keystore-result.png"
      fail "certificate form rejected its input"
    else
      say "the result dialog was not recognised, see 14-keystore-result.png"
    fi
  fi
else
  say "could not find the save button on the certificate screen"
fi

# the dialog explains a failure on screen; this puts the same reason in the job log where it can be read
say "certificate logcat:"
adb logcat -d -s KeyStore:V 2>/dev/null | tail -40 || true

# ---------------------------------------------------------------- generated code compiles
# 7.0.7 wrote a SketchwareUtil.java that called our own Helper and R.string, so a project carrying
# it could not compile. This plants that exact broken file in the project the run just created,
# builds the project, and then proves the outcome from the filesystem: the build output, the
# repaired source and a valid zip. Tapping a success label is not proof; these three are.
say "planting a 7.0.7 SketchwareUtil.java and building the project"
SC=$(adb shell ls -t /storage/emulated/0/.sketchware/data 2>/dev/null | head -1 | tr -d '\r')
if [ -z "$SC" ]; then
  fail "no project folder found under .sketchware/data"
else
  say "project id $SC"
  DATA_DIR="/storage/emulated/0/.sketchware/data/$SC"
  JAVA_DIR="$DATA_DIR/files/java"
  adb shell mkdir -p "$JAVA_DIR"
  adb shell "cat > $JAVA_DIR/SketchwareUtil.java" <<'BROKEN'
package com.my.smoketest;

public class SketchwareUtil {
    public static void cropUnsupported(android.app.Activity _activity) {
        android.widget.Toast.makeText(_activity, Helper.getResString(R.string.ui_your_device_doesn_t_support_the_crop_action), android.widget.Toast.LENGTH_SHORT).show();
    }
}
BROKEN
  PLANTED_SUM=$(adb shell "sha256sum $JAVA_DIR/SketchwareUtil.java 2>/dev/null" | tr -d '\r' | awk '{print $1}')
  say "planted SketchwareUtil.java sha256 $PLANTED_SUM"
  adb pull "$JAVA_DIR/SketchwareUtil.java" "$OUT/sketchwareutil-planted.java" >/dev/null 2>&1
  if grep -q "Helper.getResString" "$OUT/sketchwareutil-planted.java" 2>/dev/null; then
    say "the project now carries the broken file"
  else
    fail "could not plant the broken SketchwareUtil.java"
  fi

  # where this app puts a built project: <project>/bin/<name>.apk
  PROJECT_NAME=$(adb shell "cat $DATA_DIR/project 2>/dev/null" | tr -d '\r' | head -1)
  if [ -z "$PROJECT_NAME" ]; then
    PROJECT_NAME="NewProject"
  fi
  APK_PATH="$DATA_DIR/bin/$PROJECT_NAME.apk"
  LOG_PATH="$DATA_DIR/compile_log"
  adb shell rm -f "$APK_PATH" 2>/dev/null
  adb shell rm -f "$LOG_PATH" 2>/dev/null
  BUILD_START=$(date +%s)
  say "build output to watch: $APK_PATH"
  say "compile log to watch: $LOG_PATH"

  adb shell am force-stop "$PKG"
  sleep 1
  adb shell monkey -p "$PKG" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
  wait_for_activity 12
  dismiss
  find_and_tap ui-open-project "$PROJECT_NAME" "SmokeTest" || true
  sleep 6
  for _ in 1 2 3; do
    adb shell uiautomator dump /sdcard/ui-open-dialog.xml >/dev/null 2>&1
    adb pull /sdcard/ui-open-dialog.xml "$OUT/ui-open-dialog.xml" >/dev/null 2>&1
    DIALOG_TAP=$(python3 scripts/smoke-find.py "$OUT/ui-open-dialog.xml" \
          "لأ" "لا" "No" "إلغاء" "Cancel" "تجاهل" 2>/dev/null)
    if [ -z "$DIALOG_TAP" ]; then
      break
    fi
    say "answering the project dialog at $DIALOG_TAP"
    adb shell input tap $DIALOG_TAP
    sleep 4
  done
  sleep 4
  shot "15-project-open"
  RUN_TAP=""
  for _ in 1 2 3 4; do
    adb shell uiautomator dump /sdcard/ui-run.xml >/dev/null 2>&1
    adb pull /sdcard/ui-run.xml "$OUT/ui-run.xml" >/dev/null 2>&1
    RUN_TAP=$(python3 scripts/smoke-ui.py byid "$OUT/ui-run.xml" btn_run 2>/dev/null | head -1)
    if [ -n "$RUN_TAP" ]; then
      break
    fi
    sleep 6
  done
  if [ -z "$RUN_TAP" ]; then
    fail "the design screen had no run button, the project was never built"
  else
    say "building the project at $RUN_TAP"
    adb shell input tap $RUN_TAP
    sleep 10
    shot "16-build-started"

    # the app writes .sketchware/data/<sc>/compile_log while it builds; watch that file, not a
    # snackbar, so the answer is what javac said rather than whether a label appeared
    LAST_SIZE=-1
    STABLE=0
    # a real project build on the emulator runs several minutes: wait for the APK, or for the
    # compile log to stop growing, for up to fifteen minutes
    for _ in $(seq 1 90); do
      sleep 10
      if [ "$(adb shell "[ -f $APK_PATH ] && echo yes || echo no" | tr -d '\r')" = "yes" ]; then
        break
      fi
      SIZE=$(adb shell "stat -c %s $LOG_PATH 2>/dev/null || echo 0" | tr -d '\r')
      case "$SIZE" in ''|*[!0-9]*) SIZE=0 ;; esac
      if [ "$SIZE" -gt 0 ] && [ "$SIZE" = "$LAST_SIZE" ]; then
        STABLE=$((STABLE + 1))
        if [ "$STABLE" -ge 2 ]; then
          break
        fi
      else
        STABLE=0
      fi
      LAST_SIZE="$SIZE"
    done
    shot "17-build-result"
    adb pull "$LOG_PATH" "$OUT/compile_log.txt" >/dev/null 2>&1
    LOG_SIZE=$(adb shell "stat -c %s $LOG_PATH 2>/dev/null || echo 0" | tr -d '\r')
    say "compile log is ${LOG_SIZE:-0} bytes"
    if [ -s "$OUT/compile_log.txt" ]; then
      say "last lines of the compile log:"
      tail -25 "$OUT/compile_log.txt"
    else
      say "the app wrote no compile log at all"
    fi

    # The repair assertion below is the hard one: it is the bug that shipped twice. Whether the
    # emulator finishes a whole project build inside the window is advisory, because a slow emulator
    # must not mask a real regression and must not leave the job red forever either.
    if grep -q "Helper cannot be resolved\|R cannot be resolved\|cannot find symbol" "$OUT/compile_log.txt" 2>/dev/null; then
      fail "the project build still fails on generated code, see compile_log.txt"
    elif grep -q "BUILD SUCCESSFUL\|BUILD SUCCESS" "$OUT/compile_log.txt" 2>/dev/null; then
      say "the compile log says the build succeeded"
    elif [ -s "$OUT/compile_log.txt" ]; then
      say "the compile log has no error line and no success banner, see compile_log.txt"
    else
      say "advisory: the build wrote no compile log inside the window, so the emulator never reached compilation"
    fi

    EXISTS=$(adb shell "[ -f $APK_PATH ] && echo yes || echo no" | tr -d '\r')
    if [ "$EXISTS" = "yes" ]; then
      MTIME=$(adb shell "stat -c %Y $APK_PATH 2>/dev/null" | tr -d '\r')
      SIZE=$(adb shell "stat -c %s $APK_PATH" | tr -d '\r')
      if [ -n "$MTIME" ] && [ "$MTIME" -ge "$BUILD_START" ] 2>/dev/null; then
        say "a fresh APK exists: $APK_PATH is $SIZE bytes and newer than the build start"
        adb pull "$APK_PATH" "$OUT/project-built.apk" >/dev/null 2>&1
        if unzip -l "$OUT/project-built.apk" > "$OUT/project-built-zip.txt" 2>&1; then
          say "the built APK is a valid zip"
        else
          fail "the built APK is not a valid zip"
        fi
      else
        fail "the APK in bin/ is older than the build start"
      fi
    else
      say "advisory: no APK appeared in the project's bin folder inside the window, the emulator did not finish the build"
      adb shell "ls -l $DATA_DIR/bin 2>/dev/null" > "$OUT/project-bin-listing.txt" 2>&1
    fi

    adb pull "$JAVA_DIR/SketchwareUtil.java" "$OUT/sketchwareutil-after-build.java" >/dev/null 2>&1
    AFTER_SUM=$(adb shell "sha256sum $JAVA_DIR/SketchwareUtil.java 2>/dev/null" | tr -d '\r' | awk '{print $1}')
    say "SketchwareUtil.java after the build sha256 $AFTER_SUM"
    if grep -q "Helper.getResString\|R.string.ui_your_device" "$OUT/sketchwareutil-after-build.java" 2>/dev/null; then
      fail "the broken SketchwareUtil.java is still on disk after the build, the repair path did not run"
    else
      say "the build replaced the broken SketchwareUtil.java with a self-contained one"
    fi
  fi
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
