# MCP manager tools

The AI Remote Bridge exposes every editor manager of Sketchware Next as an MCP tool. Each tool
calls the same classes and the same save sequence the manager screen calls, so the AI path and
the manual path produce identical project state. Every tool records an action in the MCP action
log and, where the change touches files, stores a snapshot so `undo_action` (and the 1-tap undo
in the MCP Manager screen) restores them.

Every tool takes an optional `sc_id` naming the project the call is for. Without it the call
works on the project the bridge is bound to.

Tools are defined in `McpProjectTools` and its siblings (`McpLibraryTools`, `McpFileTools`,
`McpMediaTools`, `McpMiscTools`, `McpManifestTools`, `McpResourceEditorTools`) and dispatched
from `McpToolExecutor`, beside the original `AssistantToolRegistry` tools.

## Coverage

| Manager screen | MCP tool | Backing code |
| --- | --- | --- |
| Signing key (keystore) | `keystore_manager` | `CertCreator` (the app's own keystore screen), `BuildSettings` custom-signing values read by `ProjectBuilder` |
| Project screen (new project) | `project_manager` | `lC` project metadata, `wq#a` folders, `oB` template copy, the same sequence `MyProjectSettingActivity` runs |
| Library Manager | `library_manager` | `iC` library slots, `LocalLibrariesUtil`, same save sequence as `ManageLibraryActivity#saveLibraryConfiguration` |
| Library Manager - Download a dependency | `library_download` | `DependencyResolver` + `BuiltInLibraries.maybeExtractAndroidJar`, then `LocalLibrariesUtil.rewriteLocalLibFile` |
| Library Manager - Supabase | `supabase_manager` | `library_download` for the `io.github.jan-tennert.supabase` client artifacts |
| View Manager | `view_manager` | `hC` project file manager, `ProjectFileBean`, `j()/l()` save |
| Image Manager | `image_manager` | `kC` resource manager (`b` list), `Op` collection, `FileUtil` copy |
| Image Manager - upload an image | `image_upload` | `kC` (`b` list) + `ProjectResourceBean`, `FileUtil` write, the import screen's name rule |
| App icon | `app_icon` | `lC` project metadata (`custom_icon`, `isIconAdaptive`), `<external>/.sketchware/resources/icons/<sc_id>/icon.png` |
| Sound Manager | `sound_manager` | `kC` (`c` list), `Qp` collection |
| Font Manager | `font_manager` | `kC` (`d` list), `Np` collection |
| Java/Kotlin Manager | `java_manager` | `FilePathUtil#getPathJava`, `FileResConfig#listJavaManifest`, `getManifestJava` |
| Resource Manager | `resource_manager` | `FilePathUtil#getPathResource` + `FileUtil` |
| Resource Editor | `resource_editor` | `StringsEditorManager`, `ColorsEditorManager`, `XmlUtil#saveXml` |
| Asset Manager | `asset_manager` | `FilePathUtil#getPathAssets` + `FileUtil` |
| Permission Manager | `permission_manager` | `FileResConfig#getPermissionList`, `FilePathUtil#getPathPermission` |
| AppCompat Manager | `appcompat_manager` | `injection/appcompat/<layout>` list, `AppCompatInjection#refreshInjections` |
| AndroidManifest Manager | `manifest_injections` | `Injection/androidmanifest/attributes.json` and `activities_components.json` |
| AndroidManifest Manager - manifest editor | `manifest_read`, `manifest_edit` | `SketchwareManifestAiHelper` + `ManifestEdits` (baseline/edit merge) |
| See Custom Blocks | `custom_blocks` | `CustomBlocksManager#getUsedBlocks`, `getCustomBlockCode`, `getCustomBlockSpec2` |
| Code Shrinking (R8/ProGuard) | `code_shrinking` | `ProguardHandler` |
| Security Guard | `security_guard` | `SecurityGuardHandler` |
| Show Source Code | `show_source_code` | `yq#getFileSrc` |
| XML Command Manager | `xml_commands` | `<project data>/command` list, same shape the screen writes |
| Java Command Manager | `java_commands` | same file and shape |
| Logcat Reader | `logcat_reader` | exported logs under `/.sketchware/logcat/<package>` |
| Collection Manager | `collection_manager` | `Op`, `Qp`, `Np` collections |

## Projects

Every other tool works inside a project the app already has. `project_manager` closes that gap:
`create` writes the metadata through `lC.a`, creates the folders with `wq.a`, copies the template
with `oB.b`, switches on the new XML command and view binding, and rewrites `app_name` in the
project's `strings.xml`, which is the same sequence the new-project screen runs. The project opens
in the editor like one made by hand, with its `main` screen, and it can become the project the
bridge works on by default (`activate`, on by default) without restarting the listener.

`update` changes the same fields the project screen changes - workspace name, app name, package
name, version code and name, and the five theme colours - and rewrites `strings.xml` and
`colors.xml` so the launcher label and the theme match the metadata. `list` reports every project
on the device. The launcher activity is not one of these fields: a project's start screen is its
`main` screen, which the template provides.

## More than one project

The bridge is not tied to one project. Every tool takes an optional `sc_id`, so one connection can
create a project, edit another and build a third without being restarted or re-bound.
`project_manager` covers what that needs: `list` reports every project on the device, `current`
reports the project a call without `sc_id` works on, and `switch` moves that default (`create`
does it too, through `activate`, on by default). None of these restarts the listener; the default
is also written to the preference the service reads when it starts again.

Calls run one at a time. The editor managers (`jC`) are one set for the whole app, so a call for
another project loads that project's managers and saves and closes the previous project's ones
first - the same sequence opening another project goes through. One build runs at a time as well:
a call that names a different project while a build is running is refused, with the `sc_id` of
the project being built, instead of pulling that project's managers out from under the build.

A change to a project's identity (`update`, `create`) reaches the open editor, the project list
card and the next build straight away. The editor builds its workspace from the metadata it read
when the project opened, and the Run button used to build with that copy, so a new version number
only took effect after leaving the project and opening it again; the Run button now rebuilds the
workspace from disk first, and `update` pushes the change into the open screen.

## Services

A Service is not one of the editor's components: the component model holds the objects the block
editor can create, and a Service is not one of them, which is why `add_component` answers that the
type does not exist. The build knows about services already - `ProjectBuilder.compileJavaCode`
compiles `files/service` beside `files/java` and `files/broadcast` - so a service is a source file
plus one `<service>` line in the manifest, and `service_manager` writes both:

- `list` and `read` show the service sources in the project's `files/service` folder.
- `create` and `write` put the class there (an empty `content` writes a minimal `Service` skeleton
  in the project's package) and register the `<service android:name=".ClassName">` entry, with
  `android:exported` and `android:foregroundServiceType` when they are asked for.
- `delete` removes the source, `unregister` removes the manifest entry.

The reply always names the class the way the manifest has to spell it, `.ClassName`, because a
manifest that names the file (`android:name="SolveService.java"`) compiles and then fails the DEX
check with a class that can never exist. `manifest_edit` now rewrites that mistake in any
`activity`, `service`, `receiver` or `provider` entry it is given - and a bare `Foo`, which Android
reads as a class in the default package - and reports what it rewrote in `component_names_fixed`.

## Downloading a dependency

`library_download` runs the same `DependencyResolver` the Library Manager's "Download a dependency"
dialog runs, and adds two things the dialog never needed: it finishes in a call the client will wait
for, and it tells a leaf artifact apart from a broken one.

- `action=start` (the default) begins the job and waits up to `timeout_seconds` (25 by default) for
  it, so a small coordinate still answers inline and a big one answers with a job.
- `action=status` reports the phase (`resolving`, `downloading`, `dexing`), the artifact being
  worked on, how many dependencies have been resolved and downloaded, and the dexing counters.
- `action=wait` blocks up to `timeout_seconds` (60 by default) and then reports.
- `action=cancel` stops the job at the next artifact boundary.

A single coordinate is rarely a single artifact: `com.google.android.gms:play-services-auth:21.2.0`
resolves to around ninety, and downloading and dexing them takes minutes. One tool call cannot sit
through that, which is why it is a job.

The resolver reports `onDependenciesNotFound` for every artifact whose own dependency list is empty,
which is what a leaf looks like. That is not a failure. Only the artifact that was asked for has to
resolve cleanly; a transitive artifact that is missing, has an unreadable POM or an unusable
packaging is listed under `warnings` and skipped, and `test`/`provided`/`optional` dependencies are
skipped on purpose. A download that produces no bytes, and any dexing failure, still fails the call,
because a library registered with an empty jar breaks the project's build later.

## Signing keys

`keystore_manager` creates a keystore with the same `CertCreator` call the app's own "new keystore"
screen makes (RSA 2048, SHA1withRSA, validity in years, the dates formatted in a Latin-digit locale
because Spongy Castle fails to read Arabic-Indic digits back), and writes it beside the app's own
keystore in the keystore folder.

A created key can be used straight away: `apply` (and `create` with `use_for_project`) writes the
four build settings `ProjectBuilder` reads when the signing type is `custom` - keystore path, store
password, alias, alias password - so the next build signs the zipaligned APK with it. The password
is never returned in a response. When the caller does not supply one it is generated and saved in
those settings, which is where the app already keeps keystore passwords, so the secret never enters
the conversation; `list` reports the files without touching their passwords.

A keystore is an app's identity. A build signed with a new key cannot update an app installed from
a build signed with the old one, and the keystore plus its password are the only way to update that
app ever again. Both facts are in the tool's description and repeated as warnings in every response.

## Image upload and the app icon

`image_manager` could only list, copy from the collection and delete, so an image the AI already
had could not get into a project, and the launcher icon could not be set remotely. Two tools
close that gap and touch the same files the screens touch:

* **`image_upload`** takes the bytes inline (`data`, plain base64 or a `data:` URI) or reads an
  image file on the device (`path`), checks the magic bytes really are PNG, JPEG, GIF, WebP or
  SVG, writes the file into `<external>/.sketchware/resources/images/<sc_id>/`, then appends a
  `ProjectResourceBean` of type `PROJECT_RES_TYPE_FILE` to the resource manager's `b` list and
  saves it through the same sequence the Image Manager uses. Names follow the Image Manager's own
  validator (`^[a-z][a-z0-9_]*$`, with `app_icon` and `default_image` reserved). The call returns
  the stored name and file, so `image_manager`, the layouts and `app_icon` can all use it.
* **`app_icon`** owns the launcher icon. `set` decodes one of the project's images, writes it as
  PNG to `<external>/.sketchware/resources/icons/<sc_id>/icon.png` (the file the project screen's
  icon picker writes) and turns `custom_icon` on in the project metadata. `ProjectBuildPipeline`
  then copies that file to `res/mipmap-xhdpi/ic_launcher.png` on the next build, which is what
  `android:icon="@mipmap/ic_launcher"` in the generated manifest points at. `get` reports the
  metadata, the icon file, its size and the project's images; `clear` turns `custom_icon` back off.

Both tools snapshot every file they change (the `resource` list, the image file, `icon.png`, the
project metadata), so `undo_action` and the 1-tap undo in the MCP Manager restore them.

Evidence: a 512x512 transparent PNG uploaded with `image_upload`, set with `app_icon`, then built
with aapt2, d8, zipalign and apksigner produced an APK whose `res/mipmap-xhdpi-v4/ic_launcher.png`
is that image pixel for pixel, and `aapt2 dump badging` reports it as the application icon.
Clearing the icon with `app_icon clear` and building again leaves the template's default icon.

## Deliberate gaps

* **Logcat Reader live capture.** The screen is a broadcast receiver plus a list; there is no
  headless entry point, so the tool lists and reads the logs the built app exported and says so
  in its description. It does not pretend to stream live logs.
* **Supabase is not a built-in library.** The app has no Firebase-style Supabase slot in the
  generator, so `supabase_manager` adds the official client artifacts through the real
  dependency downloader and reports them as local libraries. A built-in slot would need
  generator work, not just a tool.
* **Built-in library versions.** `library_manager` turns AppCompat/Firebase/AdMob/Google Maps on
  and off; it does not change their version fields, because the screen's version pickers write
  values the generator resolves itself.
* **Adaptive icons.** `app_icon` can switch to an adaptive icon only when the project already has
  the `mipmaps` folder the icon creator produces; it does not compose background and foreground
  layers itself. Without that folder it sets a single bitmap and says so.

## CI

`.github/workflows/compile-check.yml` runs on every push to `mcp-full-control`:
`compileReleaseJavaWithJavac` then `assembleDebug`, with read-only repository permissions, no
release signing, no GitHub Release and no Telegram post.
