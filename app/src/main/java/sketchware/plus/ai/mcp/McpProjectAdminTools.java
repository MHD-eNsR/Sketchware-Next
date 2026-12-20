package sketchware.plus.ai.mcp;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import a.a.a.GB;
import a.a.a.lC;
import a.a.a.nB;
import a.a.a.oB;
import a.a.a.wq;
import a.a.a.yB;
import com.besome.sketch.design.DesignActivity;
import mod.hey.studios.project.ProjectSettings;
import sketchware.plus.SketchApplication;
import sketchware.plus.utility.FileUtil;

/**
 * Project level tools: create a project, list the projects on the device, and change a project's
 * identity (workspace name, app name, package, version, theme colours).
 *
 * Creating a project here runs exactly the sequence the new-project screen runs in
 * {@code MyProjectSettingActivity.SaveProjectAsyncTask}: the metadata is written through
 * {@link lC}, the project folders are created with {@link wq#a(Context, String)}, the template is
 * copied by {@link oB}, and the two project settings the editor needs are switched on. The
 * project then opens in the app like one made by hand.
 *
 * The bridge keeps a default project, but it is not limited to it: any tool call may name the
 * project it works on ({@code sc_id}), {@code switch} moves the default, and {@code create} binds
 * the bridge to the project it just made ({@code activate}, on by default) without a restart.
 */
final class McpProjectAdminTools {

    /** The colour names the project screen edits, in the order it edits them. */
    private static final String[] THEME_KEYS = {
            "color_accent", "color_primary", "color_primary_dark", "color_control_highlight", "color_control_normal"};
    private static final String[] THEME_COLOR_NAMES = {
            "colorAccent", "colorPrimary", "colorPrimaryDark", "colorControlHighlight", "colorControlNormal"};

    private static final String PACKAGE_RULE = "^[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z][a-zA-Z0-9_]*)+$";

    private McpProjectAdminTools() {
    }

    static List<JsonObject> definitions() {
        List<JsonObject> out = new ArrayList<>();

        JsonObject manager = McpProjectTools.def("project_manager",
                "Project manager: list the projects on this device, report which one the bridge works on by default, "
                        + "switch that default, create a new project from scratch, or change an existing project's name, "
                        + "app name, package name, version or theme colours. Creating one runs the same steps the "
                        + "new-project screen runs, so the result opens in the editor like a project made by hand, with "
                        + "its main screen ready. A change to the identity takes effect in the open editor and in the next "
                        + "build straight away, with no need to leave and reopen the project. "
                        + "Actions: list | current | switch | create | update.");
        McpProjectTools.prop(manager, "action", "string", "list | current | switch | create | update");
        McpProjectTools.prop(manager, "name", "string", "create/update: workspace name, the name shown in the project list (default: NewProjectN)");
        McpProjectTools.prop(manager, "package_name", "string", "create/update: application id, at least two parts, e.g. com.example.myapp");
        McpProjectTools.prop(manager, "app_name", "string", "create/update: the name shown under the launcher icon (default: the workspace name)");
        McpProjectTools.prop(manager, "version_code", "string", "create/update: version code, e.g. 1");
        McpProjectTools.prop(manager, "version_name", "string", "create/update: version name, e.g. 1.0");
        McpProjectTools.prop(manager, "theme", "object", "update: colours by name, e.g. {\"colorPrimary\":\"#3F51B5\"}; names are colorAccent, colorPrimary, colorPrimaryDark, colorControlHighlight, colorControlNormal");
        McpProjectTools.prop(manager, "sc_id", "string", "switch/update: project to work on (default: the project this bridge is bound to)");
        McpProjectTools.prop(manager, "activate", "boolean", "create: make the new project the bridge's default, so the next call without sc_id works on it (default true)");
        McpProjectTools.require(manager, "action");
        out.add(manager);

        return out;
    }

    static boolean handles(String name) {
        return "project_manager".equals(name);
    }

    static McpProjectTools.Result execute(String scId, String name, JsonObject args) {
        try {
            if (!"project_manager".equals(name)) return McpProjectTools.fail("Unknown tool: " + name);
            String action = McpProjectTools.str(args, "action", "list");
            if ("list".equals(action)) return list();
            if ("current".equals(action)) return current();
            if ("switch".equals(action)) return switchProject(args);
            if ("create".equals(action)) return create(args);
            if ("update".equals(action)) return update(scId, args);
            return McpProjectTools.fail("Unknown action '" + action + "'. Use list, current, switch, create or update.");
        } catch (Throwable t) {
            return McpProjectTools.fail("project_manager failed: "
                    + (t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName()));
        }
    }

    // ------------------------------------------------------------------ list

    private static McpProjectTools.Result list() {
        ArrayList<HashMap<String, Object>> projects = lC.a();
        JsonArray items = new JsonArray();
        for (HashMap<String, Object> project : projects) {
            JsonObject item = new JsonObject();
            item.addProperty("sc_id", yB.c(project, "sc_id"));
            item.addProperty("name", yB.c(project, "my_ws_name"));
            item.addProperty("app_name", yB.c(project, "my_app_name"));
            item.addProperty("package_name", yB.c(project, "my_sc_pkg_name"));
            item.addProperty("version_code", yB.c(project, "sc_ver_code"));
            item.addProperty("version_name", yB.c(project, "sc_ver_name"));
            item.addProperty("created_at", yB.c(project, "my_sc_reg_dt"));
            Object customIcon = project.get("custom_icon");
            item.addProperty("custom_icon", customIcon instanceof Boolean
                    ? (Boolean) customIcon : "true".equals(String.valueOf(customIcon)));
            items.add(item);
        }
        JsonObject out = new JsonObject();
        out.addProperty("success", true);
        out.addProperty("count", items.size());
        out.add("projects", items);
        return McpProjectTools.ok(out.toString(), "Listed " + items.size() + " project(s)");
    }

    // ------------------------------------------------------------------ create

    private static McpProjectTools.Result create(JsonObject args) {
        Context context = SketchApplication.getContext();
        String name = McpProjectTools.str(args, "name", "").trim();
        String packageName = McpProjectTools.str(args, "package_name", "").trim();
        String appName = McpProjectTools.str(args, "app_name", "").trim();
        String versionCode = McpProjectTools.str(args, "version_code", "1").trim();
        String versionName = McpProjectTools.str(args, "version_name", "1.0").trim();
        boolean activate = McpProjectTools.bool(args, "activate", true);

        if (packageName.isEmpty()) {
            return McpProjectTools.fail("Missing 'package_name'. It is the application id, for example com.example.myapp.");
        }
        if (!packageName.matches(PACKAGE_RULE)) {
            return McpProjectTools.fail("'" + packageName + "' is not a usable package name. Use at least two parts, "
                    + "each starting with a letter, like com.example.myapp.");
        }
        if (name.isEmpty()) name = lC.c();
        if (appName.isEmpty()) appName = name;

        for (HashMap<String, Object> existing : lC.a()) {
            if (name.equalsIgnoreCase(yB.c(existing, "my_ws_name"))) {
                return McpProjectTools.fail("A project named '" + name + "' already exists (sc_id "
                        + yB.c(existing, "sc_id") + "). Pick another name.");
            }
            if (packageName.equalsIgnoreCase(yB.c(existing, "my_sc_pkg_name"))) {
                return McpProjectTools.fail("The package name '" + packageName + "' is already used by project "
                        + yB.c(existing, "sc_id") + " (" + yB.c(existing, "my_ws_name") + ").");
            }
        }

        String scId = lC.b();
        HashMap<String, Object> data = new HashMap<>();
        data.put("sc_id", scId);
        data.put("my_sc_pkg_name", packageName);
        data.put("my_ws_name", name);
        data.put("my_app_name", appName);
        // Latin digits whatever the phone's locale is: this string is compared and sorted as text.
        data.put("my_sc_reg_dt", new java.text.SimpleDateFormat("yyyyMMddHHmmss", java.util.Locale.US).format(new java.util.Date()));
        data.put("custom_icon", false);
        data.put("isIconAdaptive", false);
        data.put("sc_ver_code", versionCode);
        data.put("sc_ver_name", versionName);
        data.put("sketchware_ver", GB.d(context));

        lC.a(scId, data);
        wq.a(context, scId);
        new oB().b(wq.b(scId));

        // The template's own colours become the project's colours, so the project screen shows the
        // same five values the editor will use instead of leaving them unset. Read after the
        // template is copied, because colors.xml comes from it.
        Map<String, String> templateColors = readColors(scId);
        boolean hasColors = false;
        for (int i = 0; i < THEME_KEYS.length; i++) {
            String hex = templateColors.get(THEME_COLOR_NAMES[i]);
            if (hex != null) {
                data.put(THEME_KEYS[i], parseColor(hex));
                hasColors = true;
            }
        }
        if (hasColors) lC.b(scId, data);

        patchAppName(scId, appName);
        ProjectSettings settings = new ProjectSettings(scId);
        settings.setValue(ProjectSettings.SETTING_NEW_XML_COMMAND, ProjectSettings.SETTING_GENERIC_VALUE_TRUE);
        settings.setValue(ProjectSettings.SETTING_ENABLE_VIEWBINDING, ProjectSettings.SETTING_GENERIC_VALUE_TRUE);

        HashMap<String, Object> written = lC.b(scId);
        if (written == null) {
            return McpProjectTools.fail("The project folders were created but its metadata could not be read back; "
                    + "the project may not open in the app.");
        }

        boolean activated = false;
        if (activate) activated = bindServerTo(scId);

        JsonObject out = new JsonObject();
        out.addProperty("success", true);
        out.addProperty("sc_id", scId);
        out.addProperty("name", yB.c(written, "my_ws_name"));
        out.addProperty("app_name", yB.c(written, "my_app_name"));
        out.addProperty("package_name", yB.c(written, "my_sc_pkg_name"));
        out.addProperty("version_code", yB.c(written, "sc_ver_code"));
        out.addProperty("version_name", yB.c(written, "sc_ver_name"));
        out.addProperty("project_dir", wq.b(scId));
        out.addProperty("server_switched", activated);
        if (activate && !activated) {
            out.addProperty("note", "The project was created but the bridge could not make it the default; "
                    + "name it with sc_id on the next call instead.");
        }
        List<McpLog.FileSnapshot> snaps = new ArrayList<>();
        snaps.add(McpLog.captureSnapshot(new File(wq.c(scId) + File.separator + "project")));
        return McpProjectTools.ok(out.toString(), "Created project " + scId + " (" + name + ", " + packageName + ")", snaps);
    }

    // ------------------------------------------------------------------ update

    private static McpProjectTools.Result update(String currentScId, JsonObject args) {
        Context context = SketchApplication.getContext();
        String scId = McpProjectTools.str(args, "sc_id", "").trim();
        if (scId.isEmpty()) scId = currentScId;
        if (scId == null || scId.isEmpty()) return McpProjectTools.fail("Missing 'sc_id' and this server is not bound to a project");

        HashMap<String, Object> existing = lC.b(scId);
        if (existing == null) return McpProjectTools.fail("No project with sc_id " + scId);

        HashMap<String, Object> merged = new HashMap<>(existing);
        List<String> changed = new ArrayList<>();

        String name = McpProjectTools.str(args, "name", "").trim();
        if (!name.isEmpty() && !name.equals(yB.c(existing, "my_ws_name"))) {
            merged.put("my_ws_name", name);
            changed.add("name");
        }
        String appName = McpProjectTools.str(args, "app_name", "").trim();
        if (!appName.isEmpty() && !appName.equals(yB.c(existing, "my_app_name"))) {
            merged.put("my_app_name", appName);
            changed.add("app_name");
        }
        String packageName = McpProjectTools.str(args, "package_name", "").trim();
        if (!packageName.isEmpty()) {
            if (!packageName.matches(PACKAGE_RULE)) {
                return McpProjectTools.fail("'" + packageName + "' is not a usable package name. Use at least two parts, "
                        + "each starting with a letter, like com.example.myapp.");
            }
            merged.put("my_sc_pkg_name", packageName);
            changed.add("package_name");
        }
        String versionCode = McpProjectTools.str(args, "version_code", "").trim();
        if (!versionCode.isEmpty()) {
            merged.put("sc_ver_code", versionCode);
            changed.add("version_code");
        }
        String versionName = McpProjectTools.str(args, "version_name", "").trim();
        if (!versionName.isEmpty()) {
            merged.put("sc_ver_name", versionName);
            changed.add("version_name");
        }
        if (args.has("theme") && args.get("theme").isJsonObject()) {
            JsonObject theme = args.getAsJsonObject("theme");
            for (int i = 0; i < THEME_KEYS.length; i++) {
                String colorName = THEME_COLOR_NAMES[i];
                if (theme.has(colorName)) {
                    String hex = theme.get(colorName).getAsString();
                    int color = parseColor(hex);
                    if (color == 0) return McpProjectTools.fail("'" + hex + "' is not a colour. Use #RRGGBB.");
                    merged.put(THEME_KEYS[i], color);
                    changed.add(colorName);
                }
            }
        }
        if (changed.isEmpty()) return McpProjectTools.fail("Nothing to change: pass name, app_name, package_name, version_code, version_name or theme");

        merged.put("sketchware_ver", GB.d(context));

        List<McpLog.FileSnapshot> snaps = new ArrayList<>();
        snaps.add(McpLog.captureSnapshot(new File(wq.c(scId) + File.separator + "project")));
        snaps.add(McpLog.captureSnapshot(new File(wq.b(scId) + File.separator + "files/resource/values/strings.xml")));
        snaps.add(McpLog.captureSnapshot(new File(wq.b(scId) + File.separator + "files/resource/values/colors.xml")));

        lC.b(scId, merged);
        if (changed.contains("app_name")) patchAppName(scId, appName);
        if (changed.contains("colorAccent") || changed.contains("colorPrimary") || changed.contains("colorPrimaryDark")
                || changed.contains("colorControlHighlight") || changed.contains("colorControlNormal")) {
            HashMap<String, String> colors = new HashMap<>();
            for (int i = 0; i < THEME_KEYS.length; i++) {
                Object value = merged.get(THEME_KEYS[i]);
                if (value != null) colors.put(THEME_COLOR_NAMES[i], String.format("#%06X", 0xFFFFFF & yB.b(merged, THEME_KEYS[i])));
            }
            patchColors(scId, colors);
        }

        // The editor builds its workspace from the metadata it read when the project opened, and the
        // Run button builds with that copy. Push the change into the open screen, so the version,
        // package name and colours are the ones the next build uses without leaving the project.
        DesignActivity.refreshProjectMetadata(scId);

        HashMap<String, Object> written = lC.b(scId);
        JsonObject out = new JsonObject();
        out.addProperty("success", true);
        out.addProperty("sc_id", scId);
        out.addProperty("name", written != null ? yB.c(written, "my_ws_name") : name);
        out.addProperty("app_name", written != null ? yB.c(written, "my_app_name") : appName);
        out.addProperty("package_name", written != null ? yB.c(written, "my_sc_pkg_name") : packageName);
        out.addProperty("version_code", written != null ? yB.c(written, "sc_ver_code") : versionCode);
        out.addProperty("version_name", written != null ? yB.c(written, "sc_ver_name") : versionName);
        JsonArray fields = new JsonArray();
        for (String field : changed) fields.add(field);
        out.add("changed", fields);
        out.addProperty("note", "The open editor and the next build use the new values; there is no need to leave "
                + "and reopen the project.");
        return McpProjectTools.ok(out.toString(), "Updated " + scId + ": " + String.join(", ", changed), snaps);
    }

    // ------------------------------------------------------------------ helpers

    /**
     * Makes {@code scId} the project the bridge works on when a call names none. The default lives
     * in the running server and in the preference the service reads on a restart, so nothing is
     * stopped, restarted or handed over: calls that name another project keep working meanwhile.
     */
    private static boolean bindServerTo(String scId) {
        try {
            McpServer.getInstance().setActiveScId(scId);
            Context context = SketchApplication.getContext();
            SharedPreferences preferences = context.getSharedPreferences("sw_mcp_service_state", Context.MODE_PRIVATE);
            preferences.edit().putString("sc_id", scId).apply();
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    // ------------------------------------------------------------------ current / switch

    private static McpProjectTools.Result current() {
        String scId = McpServer.getInstance().getActiveScId();
        JsonObject out = new JsonObject();
        out.addProperty("success", true);
        out.addProperty("sc_id", scId);
        HashMap<String, Object> project = scId != null && !scId.isEmpty() ? lC.b(scId) : null;
        if (project != null) {
            out.addProperty("name", yB.c(project, "my_ws_name"));
            out.addProperty("app_name", yB.c(project, "my_app_name"));
            out.addProperty("package_name", yB.c(project, "my_sc_pkg_name"));
            out.addProperty("version_code", yB.c(project, "sc_ver_code"));
            out.addProperty("version_name", yB.c(project, "sc_ver_name"));
        }
        out.addProperty("project_count", lC.a().size());
        out.addProperty("note", "Any tool call can name another project with sc_id; this is only the default.");
        return McpProjectTools.ok(out.toString(), "Bridge bound to project " + scId);
    }

    private static McpProjectTools.Result switchProject(JsonObject args) {
        String scId = McpProjectTools.str(args, "sc_id", "").trim();
        if (scId.isEmpty()) {
            return McpProjectTools.fail("Missing 'sc_id'. Call project_manager action=list to see the projects on the device.");
        }
        HashMap<String, Object> project = lC.b(scId);
        if (project == null) return McpProjectTools.fail("No project with sc_id " + scId);
        if (!bindServerTo(scId)) return McpProjectTools.fail("Could not switch the bridge to project " + scId);
        JsonObject out = new JsonObject();
        out.addProperty("success", true);
        out.addProperty("sc_id", scId);
        out.addProperty("name", yB.c(project, "my_ws_name"));
        out.addProperty("app_name", yB.c(project, "my_app_name"));
        out.addProperty("package_name", yB.c(project, "my_sc_pkg_name"));
        out.addProperty("version_code", yB.c(project, "sc_ver_code"));
        out.addProperty("version_name", yB.c(project, "sc_ver_name"));
        out.addProperty("server_restarted", false);
        return McpProjectTools.ok(out.toString(), "Bridge switched to project " + scId);
    }

    /** The same rewrite the project screen does, so the launcher label matches the metadata. */
    private static void patchAppName(String scId, String appName) {
        if (appName == null || appName.isEmpty()) return;
        String path = wq.b(scId) + File.separator + "files/resource/values/strings.xml";
        if (!FileUtil.isExistFile(path)) return;
        String content = FileUtil.readFile(path);
        String updated = content.replaceAll("(<string\\s+name=\"app_name\">)(.*?)(</string>)",
                "$1" + java.util.regex.Matcher.quoteReplacement(appName) + "$3");
        if (!updated.equals(content)) FileUtil.writeFile(path, updated);
    }

    private static void patchColors(String scId, HashMap<String, String> colors) {
        String path = wq.b(scId) + File.separator + "files/resource/values/colors.xml";
        if (!FileUtil.isExistFile(path)) return;
        String content = FileUtil.readFile(path);
        String updated = content;
        for (Map.Entry<String, String> entry : colors.entrySet()) {
            updated = updated.replaceAll("(<color\\s+name=\"" + entry.getKey() + "\">)(.*?)(</color>)",
                    "$1" + entry.getValue() + "$3");
        }
        if (!updated.equals(content)) FileUtil.writeFile(path, updated);
    }

    /** Reads the colours out of the project's colors.xml, keyed by their colour name. */
    private static Map<String, String> readColors(String scId) {
        HashMap<String, String> colors = new HashMap<>();
        String path = wq.b(scId) + File.separator + "files/resource/values/colors.xml";
        if (!FileUtil.isExistFile(path)) return colors;
        String content = FileUtil.readFile(path);
        for (String name : THEME_COLOR_NAMES) {
            java.util.regex.Matcher matcher = java.util.regex.Pattern
                    .compile("<color\\s+name=\"" + name + "\">(#[0-9a-fA-F]{6,8})</color>").matcher(content);
            if (matcher.find()) colors.put(name, matcher.group(1));
        }
        return colors;
    }

    private static int parseColor(String hex) {
        try {
            return Color.parseColor(hex.trim());
        } catch (Throwable t) {
            return 0;
        }
    }
}
