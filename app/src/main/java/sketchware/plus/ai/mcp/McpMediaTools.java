package sketchware.plus.ai.mcp;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import a.a.a.Np;
import a.a.a.Op;
import a.a.a.Qp;
import a.a.a.jC;
import a.a.a.wq;
import com.besome.sketch.beans.ProjectResourceBean;
import mod.hey.studios.project.proguard.ProguardHandler;
import mod.hey.studios.util.Helper;
import sketchware.plus.security.SecurityGuardHandler;
import sketchware.plus.utility.FileUtil;
import sketchware.plus.utility.GsonUtils;

/**
 * Project-asset tools: image/sound/font managers, the collection manager, code shrinking
 * (R8/ProGuard) and the security guard. These drive the same resource manager (kC) and
 * handlers the matching screens use.
 */
final class McpMediaTools {

    private static final Gson GSON = GsonUtils.getGson();

    private McpMediaTools() {
    }

    static List<JsonObject> definitions() {
        List<JsonObject> out = new ArrayList<>();

        out.add(media("image_manager", "image", "Image Manager: list the project's images, copy one in from the collection, or delete one."));
        out.add(media("sound_manager", "sound", "Sound Manager: list the project's sounds, copy one in from the collection, or delete one."));
        out.add(media("font_manager", "font", "Font Manager: list the project's fonts, copy one in from the collection, or delete one."));

        JsonObject collection = McpProjectTools.def("collection_manager",
                "Collection Manager: list the shared image, sound and font collections, or delete an item from one.");
        McpProjectTools.prop(collection, "action", "string", "list | delete");
        McpProjectTools.prop(collection, "kind", "string", "image | sound | font");
        McpProjectTools.prop(collection, "name", "string", "collection item name");
        McpProjectTools.require(collection, "action");
        out.add(collection);

        JsonObject shrink = McpProjectTools.def("code_shrinking",
                "Code Shrinking Manager (R8/ProGuard): read or change whether shrinking is on, whether R8 or ProGuard runs, "
                        + "the debug files flag, the full-mode library list and the custom rules file.");
        McpProjectTools.prop(shrink, "action", "string", "get | set | get_rules | set_rules | set_full_mode_libs");
        McpProjectTools.prop(shrink, "enabled", "boolean", "shrinking enabled");
        McpProjectTools.prop(shrink, "r8", "boolean", "use R8 instead of ProGuard");
        McpProjectTools.prop(shrink, "debug", "boolean", "keep debug files");
        McpProjectTools.prop(shrink, "rules", "string", "content of proguard-rules.pro");
        McpProjectTools.prop(shrink, "libraries", "array", "local library names that run in full mode");
        McpProjectTools.require(shrink, "action");
        out.add(shrink);

        JsonObject guard = McpProjectTools.def("security_guard",
                "Security Guard: read or change the project's protection flags (package lock, signature check, "
                        + "root and emulator detection, anti-debug) and the expected signature.");
        McpProjectTools.prop(guard, "action", "string", "get | set");
        McpProjectTools.prop(guard, "feature", "string", "package_lock | signature_check | auto_signature_sync | expected_signature | root_detection | emulator_detection | anti_debug");
        McpProjectTools.prop(guard, "value", "boolean or string", "new value for the feature");
        McpProjectTools.require(guard, "action");
        out.add(guard);

        return out;
    }

    private static JsonObject media(String toolName, String kind, String description) {
        JsonObject tool = McpProjectTools.def(toolName, description);
        McpProjectTools.prop(tool, "action", "string", "list | add_from_collection | delete");
        McpProjectTools.prop(tool, "name", "string", kind + " name, as shown in the manager");
        McpProjectTools.require(tool, "action");
        return tool;
    }

    static boolean handles(String name) {
        switch (name) {
            case "image_manager":
            case "sound_manager":
            case "font_manager":
            case "collection_manager":
            case "code_shrinking":
            case "security_guard":
                return true;
            default:
                return false;
        }
    }

    static McpProjectTools.Result execute(String scId, String name, JsonObject args) {
        try {
            switch (name) {
                case "image_manager":
                    return resource(scId, args, 0);
                case "sound_manager":
                    return resource(scId, args, 1);
                case "font_manager":
                    return resource(scId, args, 2);
                case "collection_manager":
                    return collection(args);
                case "code_shrinking":
                    return shrinking(scId, args);
                case "security_guard":
                    return guard(scId, args);
                default:
                    return McpProjectTools.fail("Unknown tool: " + name);
            }
        } catch (Throwable t) {
            return McpProjectTools.fail(name + " failed: " + (t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName()));
        }
    }

    // ------------------------------------------------------------------ image / sound / font

    /** kind: 0 = image, 1 = sound, 2 = font. */
    private static McpProjectTools.Result resource(String scId, JsonObject args, int kind) {
        String action = McpProjectTools.str(args, "action", "list");
        McpProjectTools.ensureProject(scId);
        String name = McpProjectTools.str(args, "name", "");

        if ("list".equals(action)) {
            JsonArray arr = new JsonArray();
            for (ProjectResourceBean bean : projectBeans(scId, kind)) {
                JsonObject o = new JsonObject();
                o.addProperty("name", bean.resName);
                o.addProperty("file", bean.resFullName);
                o.addProperty("resource", bean.resType == ProjectResourceBean.PROJECT_RES_TYPE_RESOURCE);
                arr.add(o);
            }
            JsonObject out = new JsonObject();
            out.add("items", arr);
            return McpProjectTools.ok(out.toString(), "Listed " + kindName(kind) + "s");
        }

        if (name.isEmpty()) return McpProjectTools.fail("Missing 'name'");

        if ("add_from_collection".equals(action)) {
            ProjectResourceBean bean = collectionBean(kind, name);
            if (bean == null) return McpProjectTools.fail("No " + kindName(kind) + " named '" + name + "' in the collection");
            String source = collectionRoot() + "/" + kindName(kind) + "/data/" + bean.resFullName;
            String target = projectDir(scId, kind) + File.separator + bean.resFullName;
            List<McpLog.FileSnapshot> snaps = new ArrayList<>();
            snaps.add(McpLog.captureSnapshot(new File(target)));
            if (!FileUtil.isExistFile(source)) return McpProjectTools.fail("Collection file missing: " + source);
            File parent = new File(target).getParentFile();
            if (parent != null && !parent.exists()) FileUtil.makeDir(parent.getAbsolutePath());
            FileUtil.copyFile(source, target);
            List<ProjectResourceBean> beans = projectBeans(scId, kind);
            for (ProjectResourceBean existing : beans) {
                if (existing.resName.equalsIgnoreCase(bean.resName)) {
                    return McpProjectTools.fail("Project already has a " + kindName(kind) + " named '" + bean.resName + "'");
                }
            }
            beans.add(bean);
            saveProjectResources(scId, kind, beans);
            return McpProjectTools.ok("{\"added\":\"" + bean.resName + "\"}", "Added " + kindName(kind) + " " + bean.resName, snaps);
        }

        if ("delete".equals(action)) {
            List<ProjectResourceBean> beans = projectBeans(scId, kind);
            ProjectResourceBean found = null;
            for (ProjectResourceBean bean : beans) {
                if (bean.resName.equalsIgnoreCase(name)) {
                    found = bean;
                    break;
                }
            }
            if (found == null) return McpProjectTools.fail("No " + kindName(kind) + " named '" + name + "' in this project");
            List<McpLog.FileSnapshot> snaps = new ArrayList<>();
            String file = projectDir(scId, kind) + File.separator + found.resFullName;
            snaps.add(McpLog.captureSnapshot(new File(file)));
            beans.remove(found);
            saveProjectResources(scId, kind, beans);
            if (FileUtil.isExistFile(file)) FileUtil.deleteFile(file);
            return McpProjectTools.ok("{\"deleted\":\"" + found.resName + "\"}", "Deleted " + kindName(kind) + " " + found.resName, snaps);
        }

        return McpProjectTools.fail("Unknown action '" + action + "'");
    }

    @SuppressWarnings("unchecked")
    private static List<ProjectResourceBean> projectBeans(String scId, int kind) {
        List<ProjectResourceBean> out = new ArrayList<>();
        switch (kind) {
            case 0:
                if (jC.d(scId).b != null) out.addAll(jC.d(scId).b);
                break;
            case 1:
                if (jC.d(scId).c != null) out.addAll(jC.d(scId).c);
                break;
            default:
                if (jC.d(scId).d != null) out.addAll(jC.d(scId).d);
                break;
        }
        return out;
    }

    /** Writes the list back the way ImportFontFragment and MoreblockImporter do. */
    private static void saveProjectResources(String scId, int kind, List<ProjectResourceBean> beans) {
        ArrayList<ProjectResourceBean> list = new ArrayList<>(beans);
        switch (kind) {
            case 0:
                jC.d(scId).b = list;
                break;
            case 1:
                jC.d(scId).c = list;
                break;
            default:
                jC.d(scId).d = list;
                break;
        }
        jC.d(scId).y();
        jC.a(scId).a(jC.d(scId));
        jC.a(scId).k();
    }

    private static ProjectResourceBean collectionBean(int kind, String name) {
        switch (kind) {
            case 0:
                return Op.g().b(name) ? Op.g().a(name) : null;
            case 1:
                return Qp.g().b(name) ? Qp.g().a(name) : null;
            default:
                return Np.g().b(name) ? Np.g().a(name) : null;
        }
    }

    private static ArrayList<ProjectResourceBean> collectionBeans(int kind) {
        switch (kind) {
            case 0:
                return Op.g().f();
            case 1:
                return Qp.g().f();
            default:
                return Np.g().f();
        }
    }

    private static String collectionRoot() {
        return wq.a();
    }

    private static String projectDir(String scId, int kind) {
        switch (kind) {
            case 0:
                return wq.g() + File.separator + scId;
            case 1:
                return wq.t() + File.separator + scId;
            default:
                return wq.d() + File.separator + scId;
        }
    }

    private static String kindName(int kind) {
        switch (kind) {
            case 0:
                return "image";
            case 1:
                return "sound";
            default:
                return "font";
        }
    }

    // ------------------------------------------------------------------ collection manager

    private static McpProjectTools.Result collection(JsonObject args) {
        String action = McpProjectTools.str(args, "action", "list");
        String kindArg = McpProjectTools.str(args, "kind", "");

        if ("list".equals(action)) {
            JsonObject out = new JsonObject();
            for (int kind = 0; kind < 3; kind++) {
                JsonArray arr = new JsonArray();
                for (ProjectResourceBean bean : collectionBeans(kind)) {
                    JsonObject o = new JsonObject();
                    o.addProperty("name", bean.resName);
                    o.addProperty("file", bean.resFullName);
                    arr.add(o);
                }
                out.add(kindName(kind) + "s", arr);
            }
            return McpProjectTools.ok(out.toString(), "Listed collections");
        }

        if ("delete".equals(action)) {
            int kind = kindOf(kindArg);
            if (kind < 0) return McpProjectTools.fail("Missing or unknown 'kind' (image | sound | font)");
            String name = McpProjectTools.str(args, "name", "");
            if (name.isEmpty()) return McpProjectTools.fail("Missing 'name'");
            if (collectionBean(kind, name) == null) return McpProjectTools.fail("No " + kindName(kind) + " named '" + name + "' in the collection");
            switch (kind) {
                case 0:
                    Op.g().a(name, false);
                    Op.g().e();
                    break;
                case 1:
                    Qp.g().a(name, false);
                    Qp.g().e();
                    break;
                default:
                    Np.g().a(name, false);
                    Np.g().e();
                    break;
            }
            return McpProjectTools.ok("{\"deleted\":\"" + name + "\"}", "Deleted collection " + kindName(kind) + " " + name);
        }

        return McpProjectTools.fail("Unknown action '" + action + "'");
    }

    private static int kindOf(String kind) {
        if ("image".equalsIgnoreCase(kind)) return 0;
        if ("sound".equalsIgnoreCase(kind)) return 1;
        if ("font".equalsIgnoreCase(kind)) return 2;
        return -1;
    }

    // ------------------------------------------------------------------ code shrinking

    private static McpProjectTools.Result shrinking(String scId, JsonObject args) {
        String action = McpProjectTools.str(args, "action", "get");
        ProguardHandler handler = new ProguardHandler(scId);

        if ("get".equals(action)) {
            JsonObject out = new JsonObject();
            out.addProperty("enabled", handler.isShrinkingEnabled());
            out.addProperty("r8", handler.isR8Enabled());
            out.addProperty("debug", handler.isDebugFilesEnabled());
            out.addProperty("rules_path", handler.getCustomProguardRules());
            return McpProjectTools.ok(out.toString(), "Read code shrinking settings");
        }

        if ("get_rules".equals(action)) {
            String path = handler.getCustomProguardRules();
            JsonObject out = new JsonObject();
            out.addProperty("path", path);
            out.addProperty("content", FileUtil.isExistFile(path) ? FileUtil.readFile(path) : "");
            return McpProjectTools.ok(out.toString(), "Read proguard rules");
        }

        if ("set_rules".equals(action)) {
            String path = handler.getCustomProguardRules();
            List<McpLog.FileSnapshot> snaps = new ArrayList<>();
            snaps.add(McpLog.captureSnapshot(new File(path)));
            FileUtil.writeFile(path, McpProjectTools.str(args, "rules", ""));
            return McpProjectTools.ok("{\"path\":\"" + path + "\"}", "Wrote proguard rules", snaps);
        }

        if ("set_full_mode_libs".equals(action)) {
            JsonArray libs = args != null && args.has("libraries") ? args.getAsJsonArray("libraries") : new JsonArray();
            ArrayList<String> names = new ArrayList<>();
            for (int i = 0; i < libs.size(); i++) names.add(libs.get(i).getAsString());
            String path = FileUtil.getExternalStorageDir() + "/.sketchware/data/" + scId + "/proguard_fm";
            List<McpLog.FileSnapshot> snaps = new ArrayList<>();
            snaps.add(McpLog.captureSnapshot(new File(path)));
            handler.setProguardFMLibs(names);
            return McpProjectTools.ok("{\"count\":" + names.size() + "}", "Set full-mode libraries", snaps);
        }

        if ("set".equals(action)) {
            String configPath = FileUtil.getExternalStorageDir() + "/.sketchware/data/" + scId + "/proguard";
            List<McpLog.FileSnapshot> snaps = new ArrayList<>();
            snaps.add(McpLog.captureSnapshot(new File(configPath)));
            if (args != null && args.has("enabled")) handler.setProguardEnabled(McpProjectTools.bool(args, "enabled", false));
            if (args != null && args.has("r8")) handler.setR8Enabled(McpProjectTools.bool(args, "r8", true));
            if (args != null && args.has("debug")) handler.setDebugEnabled(McpProjectTools.bool(args, "debug", false));
            JsonObject out = new JsonObject();
            out.addProperty("enabled", handler.isShrinkingEnabled());
            out.addProperty("r8", handler.isR8Enabled());
            out.addProperty("debug", handler.isDebugFilesEnabled());
            return McpProjectTools.ok(out.toString(), "Updated code shrinking settings", snaps);
        }

        return McpProjectTools.fail("Unknown action '" + action + "'");
    }

    // ------------------------------------------------------------------ security guard

    private static McpProjectTools.Result guard(String scId, JsonObject args) {
        String action = McpProjectTools.str(args, "action", "get");
        SecurityGuardHandler handler = new SecurityGuardHandler(scId);
        String[] features = {"package_lock", "signature_check", "auto_signature_sync", "expected_signature",
                "root_detection", "emulator_detection", "anti_debug"};

        if ("get".equals(action)) {
            JsonObject out = new JsonObject();
            for (String f : features) {
                if ("expected_signature".equals(f)) out.addProperty(f, handler.getFeatureString(f));
                else out.addProperty(f, handler.isFeatureEnabled(f));
            }
            return McpProjectTools.ok(out.toString(), "Read security guard settings");
        }

        if ("set".equals(action)) {
            String feature = McpProjectTools.str(args, "feature", "");
            boolean known = false;
            for (String f : features) if (f.equals(feature)) known = true;
            if (!known) return McpProjectTools.fail("Unknown feature '" + feature + "'");
            String configPath = FileUtil.getExternalStorageDir() + "/.sketchware/data/" + scId + "/security_guard";
            List<McpLog.FileSnapshot> snaps = new ArrayList<>();
            snaps.add(McpLog.captureSnapshot(new File(configPath)));
            if ("expected_signature".equals(feature)) {
                handler.setFeatureValue(feature, McpProjectTools.str(args, "value", ""));
            } else {
                handler.setFeatureValue(feature, McpProjectTools.bool(args, "value", false));
            }
            JsonObject out = new JsonObject();
            out.addProperty("feature", feature);
            out.addProperty("value", String.valueOf(args != null && args.has("value") ? args.get("value") : null));
            return McpProjectTools.ok(out.toString(), "Set security guard " + feature, snaps);
        }

        return McpProjectTools.fail("Unknown action '" + action + "'");
    }
}
