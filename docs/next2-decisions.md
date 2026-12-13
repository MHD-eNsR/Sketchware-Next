# Sketchware Next 2: the decisions this version is built on

This is the second app built from this repository, worked on beside the current one. The current
app, its release line and its branches are untouched: this version lives on its own branch, gets
its own application id, and reads its own workspace.

## Identity, so both versions can be installed at once

| | Current app | This version |
| --- | --- | --- |
| applicationId | `sketchware.next` | `sketchware.next2` |
| Label | Sketchware Next | Sketchware Next 2 |
| Workspace root | `.sketchware` | `.sketchware`, shared |

Two APKs with the same application id cannot be installed together, so the second version needs
its own id. Everything else stays shared on purpose: both versions read and write the same
`.sketchware` folder, so every project already on the phone is there on first launch, with nothing
to import and nothing to lose.

That is safe because both apps are built from this same code base and write the same project
format; a project edited in one is simply visible in the other. Per-app state stays per-app:
settings and installed component packs belong to each app. Editing one project in both apps at the
same time is the thing to avoid, the same way two editors on one file would clash.

The alternative, a separate root plus a copy-on-first-launch import, was dropped: workspace paths
are built in about thirty files, and a half-moved workspace is worse than a shared one.

## What ships inside, what is downloaded

The rule for this version: the APK carries only what it needs to open and build a plain project
with no network, and everything else is a component the user installs when they need it.

Inside the APK:

* the compile engine (javac, ECJ, D8/R8, the signer, and AAPT2 for all four architectures the
  project ships it for: arm64-v8a, armeabi-v7a, x86 and x86_64),
* one Android platform, `android.jar` API 34, so the first build works offline. 34 is not an
  accident: it is the target a new project gets (`VAR_DEFAULT_TARGET_SDK_VERSION`), so the platform
  inside the APK is the one the default project actually compiles against. A project that needs a
  newer platform downloads it from the Components screen,
* the core AndroidX set: the libraries a fresh project links against, closed over the dependency
  graph the app already declares in `BuiltInLibraries.KNOWN_BUILT_IN_LIBRARIES`,
* icons, animations, and the API completion database.

Downloaded on demand, as component packs:

| pack | contents | size |
| --- | --- | --- |
| `libs-firebase` | 38 Firebase libraries | 14.0 MB |
| `libs-supabase` | 43 Supabase and Ktor libraries | 10.8 MB |
| `libs-playservices` | 22 Play Services libraries | 9.8 MB |
| `libs-kotlin` | 10 Kotlin extras (reflect, serialization, datetime) | 8.7 MB |
| `libs-extras` | 17 media and UI extras (Glide, Room, WorkManager, code view) | 4.7 MB |

48.1 MB of packs, none of it in the APK. The packs are produced from the archives already tracked
in the repository by `scripts/prepare_components.py`, so there is one source of truth for the
library set and nothing binary is added to git.

The core set is not a hand-written list. The script reads the declared dependency graph and closes
the core over it, so a library a core library depends on cannot end up in a pack by accident. It
currently pulls five libraries into core for exactly that reason (okio through Lottie, coroutines
through activity and lifecycle, cardview through material, asynclayoutinflater through legacy
support). Packs also declare which other packs they need, so installing Firebase also offers Play
Services, Supabase and the extras it links against.

## How a pack is found, downloaded and trusted

* `components.json` is published next to `update.json` on the release. It lists each pack's id,
  title, file name, byte size, SHA-256, the library names it provides, and the packs it requires.
  The same manifest pattern the updater already uses, so there is one download story in the app.
* Downloads go to the app's own storage, resumable, with the SHA-256 checked before anything is
  extracted. Extraction goes to a temp directory, validates entries against path traversal, then
  moves into place. A pack that fails verification is deleted, never installed.
* Extracted libraries land in the same folders the bundled archives use, so the build pipeline
  needs no knowledge of packs. The archive extraction deletes those folders when the app is
  updated, so installed packs are re-applied from their cached pack file at that point.
* Nothing phones home after install. Everything installed keeps working offline.

## What a missing component looks like

A project that uses Firebase on a phone where the Firebase pack is not installed must not fail with
a compiler error about missing packages. Before a build starts, the app works out the libraries the
project needs, closes over their dependencies, and compares that against what is on disk. If
anything is missing, the build stops with a card naming the packs and their sizes and a single
button that installs everything required. The same card is reachable from the Library Manager.

## Size budget

The only number here that was measured is the last row. The current app's 7.0.9 APK is
185,161,519 bytes, 185.16 MB.

| step | APK |
| --- | --- |
| today, the current app's 7.0.9 APK | 185.16 MB (185,161,519 bytes) |
| strip the 130 optional libraries and their dex copies from the shipped archives | 133.9 MB, planned |
| new screens and features for this version | 136 to 142 MB, planned |
| measured on the build at ec1a547 | 136,686,087 bytes (130.4 MiB), built |

The release build fails if the APK lands outside 130 to 150 MB, so the band cannot drift silently.
The rows above marked planned are the arithmetic that was done before the build; only the last row
is a measurement. One planned step was not taken: the x86 AAPT2 build is still shipped. It costs a
few megabytes, the build is inside the band without dropping it, and removing it stays available as
a lever if a future change pushes the APK over 150 MB.
A fully lean build, with no libraries and no platform inside, was estimated at about 85 to 95 MB,
below the floor, so the floor and "ship lean" pull in opposite directions. Lean-ness applies to everything
above the bootstrap minimum above.

## Deliberately not in this version

* Running real Gradle on the device. It needs a JDK, a daemon and a large download. The Gradle
  files are real and editable and the app can download Gradle distributions for export, but the
  build itself stays the javac/D8/AAPT2 pipeline.
* R8 shrinking of the app's own code. `minifyEnabled` is false and the app's dex is mostly
  compiler code reached by reflection, so this is a separate project with its own test plan.

## What this version has, and what it does not

Downloaded on demand, from the app itself:

* Library packs: Firebase, Play Services, Supabase and Ktor, Kotlin extras, media and UI extras,
  each with its size, SHA-256 and the packs it needs.
* SDK platforms from Google's own repository, any API level from 30 up, keeping only android.jar.
* Gradle distributions from Gradle's own service, pinnable per project.

Inside the APK, always available offline: the compile engine, one SDK platform, the core AndroidX
set, icons, animations and the API completion database.

Screens and behaviour:

* Components screen: what exists, what is installed, download and remove with progress, plus SDK
  platforms and Gradle versions.
* A build that needs a pack stops before the compiler runs, names the packs and their sizes, and
  opens the Components screen with them preselected, so the fix is one tap.
* Project files: the generated project as a tree, any file opening in the app's own editor.
* Installed packs are put back automatically after an app update rebuilds the library directories.

Not in this version, and not to be described as if it were:

* Running real Gradle on the phone. The app compiles with its own javac/D8/AAPT2 pipeline; Gradle
  files are real, editable and exported with a pinned version, but Gradle does not execute here.
* A blocks-to-code or code-to-blocks converter. Code is edited as files; conversion does not exist.

## What the new look covers

The colour identity is applied across the whole app, and three screens are rebuilt on top of it
rather than recoloured:

* Home. A tinted header carries the project count and the New project action, the search field is a
  filled pill, the Restore Projects card is a secondary surface below the header. The floating
  button no longer sits on this screen; it belongs to Explore, which uses it to upload a pack.
* The widget palette in the design screen: chips with a hairline, primary-tinted icons, and the
  add-widget card as the one tinted block.
* The design screen's frame: one surface behind the app bar and the tab row, the selected tab in the
  primary colour with its indicator under the label, and a run bar on the same surface with the
  file pill styled like the palette chips.

The project id that Sketchware shows on the design screen stays, as a quiet label rather than a
bare number. The app bar carries no title: it already holds five icons, and a title on a narrow
screen would only truncate.

## How any of this is proven

`scripts/next2-emulator.sh` answers two questions on an API 33 image with both apps installed side
by side, throwaway projects only. Data safety: it creates a project in the current app, hashes the
workspace, opens that project in this version and changes nothing, hashes again, then reopens the
project in the current app to prove the round trip. Components: it installs a pack from the
Components screen and proves the install from the filesystem rather than from a label. It
screenshots the home screen, the design screen, the Components screen and the drawer as it goes.

The pass does not run on every push. It runs when `scripts/next2-emulator.sh` or its workflow
changes, or when someone dispatches it by hand. A build that only moves layouts can therefore ship
without a pass until one is asked for, so a pass is evidence about the commit it ran on, not about
the tip of the branch.

The pass finishes by switching the device to Arabic and re-shooting the same screens, tapping only
by resource id, so the right-to-left layout is proven rather than assumed. Two things need retries
there: the Components screen often is not up on the first start after the locale reboot and is
retried up to three times, and the Arabic drawer shot is the design screen's drawer, which only
exists once a project is open, not the home screen's. The locale switch is advisory: if it does not
take, the run says so and the Arabic shots are wrong rather than missing.

None of it is proven from a success label. Installs are proven from the filesystem, and the screens
from the screenshots in the run's artifacts.
