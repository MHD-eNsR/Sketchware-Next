package sketchware.plus.ai.mcp;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import a.a.a.iC;
import a.a.a.jC;
import dev.aldi.sayuti.editor.manage.LocalLibrariesUtil;
import mod.hey.studios.util.Helper;
import sketchware.plus.utility.FileUtil;
import sketchware.plus.utility.GsonUtils;

/**
 * Library Manager side of the MCP tool surface: built-in library state, local libraries and
 * dependency downloads. Everything here goes through the same classes the Library Manager
 * screen uses (ProjectLibraryBean slots on the project library manager, LocalLibrariesUtil and
 * the DependencyResolver behind the "Download a dependency" dialog).
 */
final class McpLibraryTools {

    private static final Gson GSON = GsonUtils.getGson();

    private McpLibraryTools() {
    }

    static List<JsonObject> definitions() {
        List<JsonObject> out = new ArrayList<>();

        JsonObject lib = McpProjectTools.def("library_manager",
                "Library Manager: read the project's built-in library state (AppCompat, Firebase, AdMob, Google Maps, "
                        + "Supabase), turn one on or off, and list, enable or disable local libraries. "
                        + "Uses the same save path as the Library Manager screen.");
        McpProjectTools.prop(lib, "action", "string", "get | list_local | set_local | set_builtin");
        McpProjectTools.prop(lib, "library", "string", "built-in library: appcompat | firebase | admob | googlemap | supabase");
        McpProjectTools.prop(lib, "enabled", "boolean", "true to enable, false to disable");
        McpProjectTools.prop(lib, "name", "string", "local library folder name, for set_local");
        McpProjectTools.require(lib, "action");
        out.add(lib);

        JsonObject dl = McpProjectTools.def("library_download",
                "Download a Gradle dependency into the project, exactly like the Library Manager's "
                        + "'Download a dependency' dialog: resolves the coordinate and its transitive dependencies, "
                        + "downloads them, dexes them and enables the resulting local libraries. "
                        + "A coordinate with a large dependency tree (play-services-auth) takes minutes, so the call "
                        + "starts a job and returns: poll it with action=status or block with action=wait. "
                        + "Artifacts that simply have no dependencies of their own are not errors; anything skipped "
                        + "is listed under warnings.");
        McpProjectTools.prop(dl, "dependency", "string", "Maven coordinate, group:artifact:version, e.g. com.squareup.okhttp3:okhttp:4.12.0 (needed for action=start)");
        McpProjectTools.prop(dl, "action", "string", "start | status | wait | cancel, default start");
        McpProjectTools.prop(dl, "timeout_seconds", "integer",
                "start: how long to wait inline before returning the running job (default 25, max 300). "
                        + "wait: how long to block (default 60, max 300)");
        McpProjectTools.prop(dl, "skip_subdependencies", "boolean", "skip downloading sub-dependencies, default false");
        out.add(dl);

        return out;
    }

    static boolean handles(String name) {
        return "library_manager".equals(name) || "library_download".equals(name);
    }

    static McpProjectTools.Result execute(String scId, String name, JsonObject args) {
        if ("library_download".equals(name)) return download(scId, args);
        return manage(scId, args);
    }

    // ------------------------------------------------------------------ library_manager

    private static McpProjectTools.Result manage(String scId, JsonObject args) {
        String action = McpProjectTools.str(args, "action", "get");
        try {
            McpProjectTools.ensureProject(scId);
            iC libs = jC.c(scId);

            switch (action) {
                case "list_local": {
                    ArrayList<HashMap<String, Object>> enabled = LocalLibrariesUtil.getLocalLibraries(scId);
                    JsonObject out = new JsonObject();
                    JsonArray on = new JsonArray();
                    for (HashMap<String, Object> m : enabled) {
                        Object n = m.get("name");
                        if (n != null) on.add(String.valueOf(n));
                    }
                    JsonArray available = new JsonArray();
                    for (String n : LocalLibrariesUtil.getAllLocalLibraryNames()) available.add(n);
                    out.add("enabled", on);
                    out.add("available", available);
                    return McpProjectTools.ok(out.toString(), "Listed local libraries");
                }

                case "set_local": {
                    String query = McpProjectTools.str(args, "name", "");
                    boolean enable = McpProjectTools.bool(args, "enabled", true);
                    if (query.isEmpty()) return McpProjectTools.fail("Missing 'name'");
                    ArrayList<HashMap<String, Object>> projectLibs = LocalLibrariesUtil.getLocalLibraries(scId);
                    List<String> pool = enable ? LocalLibrariesUtil.getAllLocalLibraryNames() : names(projectLibs);
                    String match = matchName(pool, query);
                    if (match == null) {
                        return McpProjectTools.fail(enable
                                ? "No local library matching '" + query + "' in /.sketchware/libs/local_libs/"
                                : "No enabled local library matching '" + query + "'.");
                    }
                    int idx = names(projectLibs).indexOf(match);
                    if (enable == (idx >= 0)) {
                        return McpProjectTools.fail("Local library '" + match + "' is already " + (enable ? "enabled" : "disabled"));
                    }
                    File libFile = LocalLibrariesUtil.getLocalLibFile(scId);
                    List<McpLog.FileSnapshot> snaps = new ArrayList<>();
                    snaps.add(McpLog.captureSnapshot(libFile));
                    if (enable) projectLibs.add(LocalLibrariesUtil.createLibraryMap(match, null));
                    else projectLibs.remove(idx);
                    LocalLibrariesUtil.rewriteLocalLibFile(scId, GSON.toJson(projectLibs));
                    JsonObject out = new JsonObject();
                    out.addProperty("library", match);
                    out.addProperty("enabled", enable);
                    return McpProjectTools.ok(out.toString(), (enable ? "Enabled" : "Disabled") + " local library " + match, snaps);
                }

                case "set_builtin": {
                    String library = McpProjectTools.str(args, "library", "").toLowerCase();
                    boolean enable = McpProjectTools.bool(args, "enabled", true);
                    String useYn = enable ? "Y" : "N";
                    List<McpLog.FileSnapshot> snaps = new ArrayList<>();
                    snaps.add(McpLog.captureSnapshot(new File(McpProjectTools.dataDir(scId) + "/project_library")));
                    snaps.add(McpLog.captureSnapshot(new File(McpProjectTools.dataDir(scId) + "/firebase")));

                    if ("appcompat".equals(library)) {
                        com.besome.sketch.beans.ProjectLibraryBean bean = libs.c();
                        if (bean == null) return McpProjectTools.fail("AppCompat library bean is not available for this project");
                        bean.useYn = useYn;
                        libs.d = bean;
                    } else if ("firebase".equals(library)) {
                        com.besome.sketch.beans.ProjectLibraryBean bean = libs.d();
                        if (bean == null) return McpProjectTools.fail("Firebase library bean is not available for this project");
                        bean.useYn = useYn;
                        libs.c = bean;
                    } else if ("admob".equals(library)) {
                        com.besome.sketch.beans.ProjectLibraryBean bean = libs.b();
                        if (bean == null) return McpProjectTools.fail("AdMob library bean is not available for this project");
                        bean.useYn = useYn;
                        libs.a(bean);
                    } else if ("googlemap".equals(library)) {
                        com.besome.sketch.beans.ProjectLibraryBean bean = libs.e();
                        if (bean == null) return McpProjectTools.fail("Google Maps library bean is not available for this project");
                        bean.useYn = useYn;
                        libs.d(bean);
                    } else {
                        return McpProjectTools.fail("Unknown built-in library '" + library
                                + "'. Use appcompat, firebase, admob, googlemap or supabase.");
                    }
                    saveLibraryConfiguration(scId, libs);
                    JsonObject out = new JsonObject();
                    out.addProperty("library", library);
                    out.addProperty("enabled", enable);
                    return McpProjectTools.ok(out.toString(), "Set " + library + " library to " + (enable ? "on" : "off"), snaps);
                }

                default: {
                    JsonObject out = new JsonObject();
                    out.add("appcompat", beanState(libs.c()));
                    out.add("firebase", beanState(libs.d()));
                    out.add("admob", beanState(libs.b()));
                    JsonArray local = new JsonArray();
                    for (HashMap<String, Object> m : LocalLibrariesUtil.getLocalLibraries(scId)) {
                        Object n = m.get("name");
                        if (n != null) local.add(String.valueOf(n));
                    }
                    out.add("local_libraries", local);
                    return McpProjectTools.ok(out.toString(), "Read library state");
                }
            }
        } catch (Throwable t) {
            return McpProjectTools.fail("library_manager failed: " + msg(t));
        }
    }

    private static JsonObject beanState(com.besome.sketch.beans.ProjectLibraryBean bean) {
        JsonObject o = new JsonObject();
        if (bean == null) {
            o.addProperty("available", false);
            return o;
        }
        o.addProperty("available", true);
        o.addProperty("enabled", "Y".equals(bean.useYn));
        if (bean.reserved1 != null) o.addProperty("reserved1", bean.reserved1);
        if (bean.reserved2 != null) o.addProperty("reserved2", bean.reserved2);
        if (bean.reserved3 != null) o.addProperty("reserved3", bean.reserved3);
        return o;
    }

    /** Same sequence as ManageLibraryActivity#saveLibraryConfiguration. */
    private static void saveLibraryConfiguration(String scId, iC libs) {
        libs.k();
        libs.l();
        jC.saveFirebaseLibraryToDisk(scId, libs.d());
        jC.b(scId).a(libs);
        jC.a(scId).a(jC.b(scId));
        jC.a(scId).a(libs.d());
        jC.a(scId).a(libs.b(), jC.b(scId));
        jC.a(scId).b(libs.e(), jC.b(scId));
    }

    // ------------------------------------------------------------------ library_download

    private static McpProjectTools.Result download(String scId, JsonObject args) {
        String action = McpProjectTools.str(args, "action", "start").trim().toLowerCase();
        if ("status".equals(action)) return McpDependencyDownloader.status();
        if ("cancel".equals(action)) return McpDependencyDownloader.cancel();
        if ("wait".equals(action)) {
            int timeout = McpProjectTools.num(args, "timeout_seconds", 60);
            if (timeout <= 0) timeout = 60;
            if (timeout > 300) timeout = 300;
            return McpDependencyDownloader.waitFor(timeout);
        }
        if (!"start".equals(action)) {
            return McpProjectTools.fail("Unknown action '" + action + "'. Use start, status, wait or cancel.");
        }

        String dependency = McpProjectTools.str(args, "dependency", "").trim();
        boolean skip = McpProjectTools.bool(args, "skip_subdependencies", false);
        if (dependency.isEmpty()) return McpProjectTools.fail("Missing 'dependency' (group:artifact:version)");
        String[] parts = dependency.split(":");
        if (parts.length != 3) {
            return McpProjectTools.fail("Invalid dependency '" + dependency + "'. Expected group:artifact:version");
        }
        int grace = McpProjectTools.num(args, "timeout_seconds", 25);
        if (grace < 0) grace = 0;
        if (grace > 300) grace = 300;
        try {
            McpProjectTools.ensureProject(scId);
            return McpDependencyDownloader.start(scId, dependency, parts[0], parts[1], parts[2], skip, grace);
        } catch (Throwable t) {
            return McpProjectTools.fail("library_download failed: " + msg(t));
        }
    }

    // ------------------------------------------------------------------ helpers

    private static String msg(Throwable t) {
        return t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName();
    }

    private static List<String> names(List<HashMap<String, Object>> libs) {
        List<String> out = new ArrayList<>();
        for (HashMap<String, Object> lib : libs) {
            Object n = lib.get("name");
            if (n instanceof String) out.add((String) n);
        }
        return out;
    }

    private static String matchName(List<String> names, String query) {
        String q = query.toLowerCase();
        String starts = null, contains = null;
        for (String n : names) {
            String l = n.toLowerCase();
            if (l.equals(q)) return n;
            if (starts == null && l.startsWith(q)) starts = n;
            if (contains == null && l.contains(q)) contains = n;
        }
        return starts != null ? starts : contains;
    }

    static void addDownloadedLibraries(String scId, String dependency, List<String> downloaded) {
        if (downloaded == null || downloaded.isEmpty()) return;
        File libFile = LocalLibrariesUtil.getLocalLibFile(scId);
        ArrayList<HashMap<String, Object>> enabled;
        try {
            enabled = GSON.fromJson(FileUtil.readFile(libFile.getAbsolutePath()), Helper.TYPE_MAP_LIST);
        } catch (Exception e) {
            enabled = null;
        }
        if (enabled == null) enabled = new ArrayList<>();
        for (String name : downloaded) {
            enabled.add(LocalLibrariesUtil.createLibraryMap(name, dependency));
        }
        LocalLibrariesUtil.rewriteLocalLibFile(scId, GSON.toJson(enabled));
    }
}
