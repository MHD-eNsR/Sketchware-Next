# MCP manager tools

The AI Remote Bridge exposes every editor manager of Sketchware Next as an MCP tool. Each tool
calls the same classes and the same save sequence the manager screen calls, so the AI path and
the manual path produce identical project state. Every tool records an action in the MCP action
log and, where the change touches files, stores a snapshot so `undo_action` (and the 1-tap undo
in the MCP Manager screen) restores them.

Tools are defined in `McpProjectTools` and its siblings (`McpLibraryTools`, `McpFileTools`,
`McpMediaTools`, `McpMiscTools`, `McpManifestTools`, `McpResourceEditorTools`) and dispatched
from `McpToolExecutor`, beside the original `AssistantToolRegistry` tools.

## Coverage

| Manager screen | MCP tool | Backing code |
| --- | --- | --- |
| Library Manager | `library_manager` | `iC` library slots, `LocalLibrariesUtil`, same save sequence as `ManageLibraryActivity#saveLibraryConfiguration` |
| Library Manager - Download a dependency | `library_download` | `DependencyResolver` + `BuiltInLibraries.maybeExtractAndroidJar`, then `LocalLibrariesUtil.rewriteLocalLibFile` |
| Library Manager - Supabase | `supabase_manager` | `library_download` for the `io.github.jan-tennert.supabase` client artifacts |
| View Manager | `view_manager` | `hC` project file manager, `ProjectFileBean`, `j()/l()` save |
| Image Manager | `image_manager` | `kC` resource manager (`b` list), `Op` collection, `FileUtil` copy |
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

## CI

`.github/workflows/compile-check.yml` runs on every push to `mcp-full-control`:
`compileReleaseJavaWithJavac` then `assembleDebug`, with read-only repository permissions, no
release signing, no GitHub Release and no Telegram post.
