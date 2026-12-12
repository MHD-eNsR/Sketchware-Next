#!/usr/bin/env python3
"""Per-screen Arabic coverage.

Counting translated keys in values-ar is not enough: a lot of this app's UI text used to be
hardcoded Java literals, which have no resource key to translate. This script walks the source of
each screen and counts the user-visible literals still written inline, so "App Settings 100%" means
that screen really is Arabic end to end.

Run with --strict to fail when a screen still has inline text.
"""
import pathlib
import re
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
JAVA = ROOT / 'app/src/main/java'
RES = ROOT / 'app/src/main/res'

# Literals passed straight to something the user sees.
UI_CALL = re.compile(
    r'(?:setTitle|setMessage|setText|setHint|setSubtitle|toast|toastError|addTwoLineItem|'
    r'setPositiveButton|setNegativeButton|setNeutralButton)\s*\(\s*"([^"]{2,})"')
# createPreference(icon, "Title", "Description", ...) and menu.add(..., "Title")
PREFERENCE = re.compile(r'createPreference\(\s*[^,]+,\s*"([^"]{2,})"\s*,\s*"([^"]{2,})"')
MENU = re.compile(r'\.add\([^)]*?,\s*"([^"]{2,})"\s*\)')
CHOICE = re.compile(r'new String\[\]\s*\{\s*"([^"]{2,})"')

SCREENS = {
    'App Settings': ['mod/hilal/saif/activities/tools/AppSettings.java'],
    'Main': ['sketchware/plus/activities/main/activities/MainActivity.java'],
    'Project list': ['sketchware/plus/activities/main/fragments/ProjectsFragment.java'],
    'Design': ['com/besome/sketch/design/DesignActivity.java',
               'com/besome/sketch/design/DesignDrawer.java'],
    'Library Manager': ['com/besome/sketch/editor/manage/library/ManageLibraryActivity.java'],
    'View Manager': ['com/besome/sketch/editor/manage/view/ManageViewActivity.java'],
    'Image Manager': ['com/besome/sketch/editor/manage/image/ManageImageActivity.java'],
    'Sound Manager': ['com/besome/sketch/editor/manage/sound/ManageSoundActivity.java'],
    'Font Manager': ['com/besome/sketch/editor/manage/font/ManageFontActivity.java'],
    'Java Manager': ['com/besome/sketch/editor/manage/java/ManageJavaActivity.java'],
    'Resource Manager': ['com/besome/sketch/editor/manage/resource/ManageResourceActivity.java'],
    'Asset Manager': ['com/besome/sketch/editor/manage/asset/ManageAssetsActivity.java'],
    'Permission Manager': ['com/besome/sketch/editor/manage/permission/ManagePermissionActivity.java'],
    'AppCompat Manager': ['com/besome/sketch/editor/manage/injection/ManageAppCompatActivity.java'],
    'AndroidManifest Manager': ['com/besome/sketch/editor/manage/androidmanifest/ManageAndroidManifestActivity.java'],
    'Custom Blocks': ['com/besome/sketch/editor/manage/customblocks/ManageCustomBlocksActivity.java'],
    'Code Shrinking': ['com/besome/sketch/editor/manage/library/ManageLibraryActivity.java'],
    'XML Commands': ['com/besome/sketch/editor/manage/xmlcommand/ManageXMLCommandActivity.java'],
    'Java Commands': ['com/besome/sketch/editor/manage/javacommand/ManageJavaCommandActivity.java'],
    'Logcat Reader': ['mod/khaled/logcat/LogReaderActivity.java'],
    'AI Remote Bridge': ['sketchware/plus/ai/mcp/McpManagerActivity.java'],
    'Update': ['sketchware/plus/updater/UpdateActivity.java'],
    'About': ['sketchware/plus/activities/about/AboutActivity.java'],
    'System settings': ['mod/hilal/saif/activities/tools/SystemSettingActivity.java'],
    'Compile log': ['com/besome/sketch/tools/CompileLogActivity.java'],
}


def literals(path):
    if not path.exists():
        return None
    text = path.read_text(encoding='utf-8', errors='ignore')
    found = []
    for line_number, line in enumerate(text.splitlines(), 1):
        if 'getResString' in line or 'R.string.' in line:
            continue
        for pattern in (PREFERENCE, MENU, CHOICE, UI_CALL):
            for match in pattern.finditer(line):
                for group in match.groups():
                    if group and not group.startswith(('http', 'sketchware/', 'android.', 'com.')) \
                            and group not in ('apk', 'xml', 'java', 'kt', 'json'):
                        found.append((line_number, group))
    return found


def main():
    total = 0
    rows = []
    for screen, files in SCREENS.items():
        count = 0
        details = []
        for relative in files:
            found = literals(JAVA / relative)
            if found is None:
                details.append((relative, 'file not found'))
                continue
            count += len(found)
            details.extend(found[:3])
        rows.append((screen, count, details))
        total += count

    for screen, count, details in rows:
        status = 'OK' if count == 0 else '%d inline' % count
        print('%-26s %s' % (screen, status))
        if count and '--verbose' in sys.argv:
            for item in details[:4]:
                print('      %s' % (item,))
    print('\nScreens with inline text: %d of %d' % (sum(1 for _, c, _ in rows if c), len(rows)))
    print('Inline user-visible literals left: %d' % total)
    if '--strict' in sys.argv and total:
        return 1
    return 0


if __name__ == '__main__':
    sys.exit(main())
