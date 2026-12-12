package sketchware.plus.ai.mcp;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import sketchware.plus.utility.FilePathUtil;
import sketchware.plus.utility.FileResConfig;
import sketchware.plus.utility.FileUtil;
import sketchware.plus.utility.GsonUtils;

/**
 * File-backed manager tools: Java/Kotlin Manager, Resource Manager, Asset Manager,
 * Permission Manager, AppCompat Manager, AndroidManifest Manager injections and the
 * XML/Java Command managers. Each one writes the same files, in the same shape, as the
 * matching manager screen.
 */
final class McpFileTools {

    private static final Gson GSON = GsonUtils.getGson();

    private McpFileTools() {
    }

    static List<JsonObject> definitions() {
        List<JsonObject> out = new ArrayList<>();

        JsonObject java = McpProjectTools.def("java_manager",
                "Java/Kotlin Manager: list, read, create, overwrite, delete or rename the project's extra Java/Kotlin "
                        + "source files, keeping the java manifest the screen maintains.");
        McpProjectTools.prop(java, "action", "string", "list | read | create | write | delete | rename");
        McpProjectTools.prop(java, "name", "string", "file name, e.g. MyHelper.java");
        McpProjectTools.prop(java, "new_name", "string", "new file name, for rename");
        McpProjectTools.prop(java, "content", "string", "file content, for create/write");
        McpProjectTools.require(java, "action");
        out.add(java);

        JsonObject res = McpProjectTools.def("resource_manager",
                "Resource Manager: list, read, write, create, delete or rename files under the project's resource "
                        + "folder (layout, drawable, values, menu, anim, ...).");
        McpProjectTools.prop(res, "action", "string", "list | read | write | create_dir | delete | rename");
        McpProjectTools.prop(res, "path", "string", "path relative to the project resource folder, e.g. values/strings.xml");
        McpProjectTools.prop(res, "new_path", "string", "new relative path, for rename");
        McpProjectTools.prop(res, "content", "string", "file content, for write");
        McpProjectTools.require(res, "action");
        out.add(res);

        JsonObject assets = McpProjectTools.def("asset_manager",
                "Asset Manager: list, read, write, create, delete or rename files under the project's assets folder.");
        McpProjectTools.prop(assets, "action", "string", "list | read | write | create_dir | delete | rename");
        McpProjectTools.prop(assets, "path", "string", "path relative to the assets folder");
        McpProjectTools.prop(assets, "new_path", "string", "new relative path, for rename");
        McpProjectTools.prop(assets, "content", "string", "file content, for write");
        McpProjectTools.require(assets, "action");
        out.add(assets);

        JsonObject perm = McpProjectTools.def("permission_manager",
                "Permission Manager: list, add, remove or reset the project's permission list "
                        + "(the same file the Permission Manager screen edits).");
        McpProjectTools.prop(perm, "action", "string", "list | add | remove | reset");
        McpProjectTools.prop(perm, "permission", "string", "permission name, e.g. android.permission.CAMERA");
        McpProjectTools.require(perm, "action");
        out.add(perm);

        JsonObject compat = McpProjectTools.def("appcompat_manager",
                "AppCompat Manager: list, add, remove or reset the AppCompat attribute injections of one activity layout, "
                + "the same list the AppCompat Manager screen edits.");
        McpProjectTools.prop(compat, "action", "string", "list | add | remove | reset");
        McpProjectTools.prop(compat, "xml_name", "string", "layout file the injections belong to, e.g. main.xml");
        McpProjectTools.prop(compat, "type", "string", "injection group: activity | application");
        McpProjectTools.prop(compat, "attribute", "string", "attribute name, e.g. android:windowSoftInputMode");
        McpProjectTools.prop(compat, "value", "string", "attribute value");
        McpProjectTools.prop(compat, "index", "integer", "0-based index to remove, when removing by position");
        McpProjectTools.require(compat, "action", "xml_name");
        out.add(compat);

        JsonObject manifest = McpProjectTools.def("manifest_injections",
                "AndroidManifest Manager: list the injected activities, their attributes and the application permissions, "
                        + "add an attribute to an activity or to the application, or remove an activity's injections. "
                        + "These are the entries the manager merges into the manifest, so future project additions survive.");
        McpProjectTools.prop(manifest, "action", "string", "list | add_attribute | remove_activity");
        McpProjectTools.prop(manifest, "activity", "string", "activity name, or _application_attrs for the application");
        McpProjectTools.prop(manifest, "attribute", "string", "attribute name, e.g. android:screenOrientation");
        McpProjectTools.prop(manifest, "value", "string", "attribute value, e.g. portrait");
        McpProjectTools.require(manifest, "action");
        out.add(manifest);

        JsonObject xmlCmd = McpProjectTools.def("xml_commands",
                "XML Command Manager: list, add, remove or reorder the XML commands that are applied when the project's "
                        + "XML is generated.");
        addCommandProps(xmlCmd);
        out.add(xmlCmd);

        JsonObject javaCmd = McpProjectTools.def("java_commands",
                "Java Command Manager: list, add, remove or reorder the Java commands that are applied when the project's "
                        + "Java is generated.");
        addCommandProps(javaCmd);
        out.add(javaCmd);

        return out;
    }

    private static void addCommandProps(JsonObject tool) {
        McpProjectTools.prop(tool, "action", "string", "list | add | remove | move");
        McpProjectTools.prop(tool, "file", "string", "target file, e.g. main.xml or MainActivity.java");
        McpProjectTools.prop(tool, "reference", "string", "exact anchor line the command applies at");
        McpProjectTools.prop(tool, "command", "string", "insert | add | replace | find-replace | find-replace-first | find-replace-all");
        McpProjectTools.prop(tool, "distance", "integer", "offset from the anchor, default 0");
        McpProjectTools.prop(tool, "after", "integer", "lines to delete after the anchor, default 0");
        McpProjectTools.prop(tool, "before", "integer", "lines to delete before the anchor, default 0");
        McpProjectTools.prop(tool, "changes", "string", "the code or XML the command inserts");
        McpProjectTools.prop(tool, "index", "integer", "0-based command index, for remove");
        McpProjectTools.prop(tool, "direction", "string", "up | down, for move");
        McpProjectTools.require(tool, "action");
    }

    static boolean handles(String name) {
        switch (name) {
            case "java_manager":
            case "resource_manager":
            case "asset_manager":
            case "permission_manager":
            case "appcompat_manager":
            case "manifest_injections":
            case "xml_commands":
            case "java_commands":
                return true;
            default:
                return false;
        }
    }

    static McpProjectTools.Result execute(String scId, String name, JsonObject args) {
        try {
            switch (name) {
                case "java_manager":
                    return javaManager(scId, args);
                case "resource_manager":
                    return treeTool(scId, args, new FilePathUtil().getPathResource(scId), "resource");
                case "asset_manager":
                    return treeTool(scId, args, new FilePathUtil().getPathAssets(scId), "asset");
                case "permission_manager":
                    return permissionManager(scId, args);
                case "appcompat_manager":
                    return appcompatManager(scId, args);
                case "manifest_injections":
                    return manifestInjections(scId, args);
                case "xml_commands":
                    return commands(scId, args, "command");
                case "java_commands":
                    return commands(scId, args, "command");
                default:
                    return McpProjectTools.fail("Unknown tool: " + name);
            }
        } catch (Throwable t) {
            return McpProjectTools.fail(name + " failed: " + (t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName()));
        }
    }

    // ------------------------------------------------------------------ java manager

    private static McpProjectTools.Result javaManager(String scId, JsonObject args) {
        String action = McpProjectTools.str(args, "action", "list");
        FilePathUtil fpu = new FilePathUtil();
        String root = fpu.getPathJava(scId);
        String name = McpProjectTools.str(args, "name", "");

        if ("list".equals(action)) {
            if (!FileUtil.isExistFile(root)) return McpProjectTools.ok("{\"files\":[]}", "Listed Java files");
            ArrayList<String> entries = new ArrayList<>();
            FileUtil.listDir(root, entries);
            JsonArray files = new JsonArray();
            for (String path : entries) {
                File f = new File(path);
                if (f.isFile()) files.add(f.getName());
            }
            JsonObject out = new JsonObject();
            out.add("files", files);
            return McpProjectTools.ok(out.toString(), "Listed Java files");
        }

        if (name.isEmpty()) return McpProjectTools.fail("Missing 'name'");

        if ("read".equals(action)) {
            String path = inside(root, name);
            if (!FileUtil.isExistFile(path)) return McpProjectTools.fail("File not found: " + name);
            JsonObject out = new JsonObject();
            out.addProperty("name", new File(path).getName());
            out.addProperty("content", FileUtil.readFile(path));
            return McpProjectTools.ok(out.toString(), "Read " + name);
        }

        if ("create".equals(action) || "write".equals(action)) {
            String path = inside(root, name);
            List<McpLog.FileSnapshot> snaps = new ArrayList<>();
            snaps.add(McpLog.captureSnapshot(new File(path)));
            if (!FileUtil.isExistFile(root)) FileUtil.makeDir(root);
            FileUtil.writeFile(path, McpProjectTools.str(args, "content", ""));
            addToJavaManifest(scId, new File(path).getName());
            JsonObject out = new JsonObject();
            out.addProperty("name", new File(path).getName());
            out.addProperty("path", path);
            return McpProjectTools.ok(out.toString(), "Wrote " + name, snaps);
        }

        if ("delete".equals(action)) {
            String path = inside(root, name);
            if (!FileUtil.isExistFile(path)) return McpProjectTools.fail("File not found: " + name);
            List<McpLog.FileSnapshot> snaps = new ArrayList<>();
            snaps.add(McpLog.captureSnapshot(new File(path)));
            FileUtil.deleteFile(path);
            removeFromJavaManifest(scId, new File(path).getName());
            return McpProjectTools.ok("{\"deleted\":\"" + new File(path).getName() + "\"}", "Deleted " + name, snaps);
        }

        if ("rename".equals(action)) {
            String newName = McpProjectTools.str(args, "new_name", "");
            if (newName.isEmpty()) return McpProjectTools.fail("Missing 'new_name'");
            String from = inside(root, name);
            String to = inside(root, newName);
            if (!FileUtil.isExistFile(from)) return McpProjectTools.fail("File not found: " + name);
            List<McpLog.FileSnapshot> snaps = new ArrayList<>();
            snaps.add(McpLog.captureSnapshot(new File(from)));
            snaps.add(McpLog.captureSnapshot(new File(to)));
            if (!FileUtil.renameFile(from, to)) return McpProjectTools.fail("Could not rename " + name + " to " + newName);
            removeFromJavaManifest(scId, new File(from).getName());
            addToJavaManifest(scId, new File(to).getName());
            JsonObject out = new JsonObject();
            out.addProperty("from", new File(from).getName());
            out.addProperty("to", new File(to).getName());
            return McpProjectTools.ok(out.toString(), "Renamed " + name + " to " + newName, snaps);
        }

        return McpProjectTools.fail("Unknown action '" + action + "'");
    }

    /** ManageJavaActivity rewrites this json whenever the java file list changes. */
    private static void addToJavaManifest(String scId, String fileName) {
        FileResConfig frc = new FileResConfig(scId);
        if (!frc.listJavaManifest.contains(fileName)) frc.listJavaManifest.add(fileName);
        FileUtil.writeFile(new FilePathUtil().getManifestJava(scId), GSON.toJson(frc.listJavaManifest));
    }

    private static void removeFromJavaManifest(String scId, String fileName) {
        FileResConfig frc = new FileResConfig(scId);
        frc.listJavaManifest.remove(fileName);
        FileUtil.writeFile(new FilePathUtil().getManifestJava(scId), GSON.toJson(frc.listJavaManifest));
    }

    // ------------------------------------------------------------------ resource / asset tree

    private static McpProjectTools.Result treeTool(String scId, JsonObject args, String root, String label) {
        String action = McpProjectTools.str(args, "action", "list");
        String rel = McpProjectTools.str(args, "path", "");

        if ("list".equals(action)) {
            String dir = inside(root, rel);
            if (!FileUtil.isExistFile(dir)) {
                JsonObject out = new JsonObject();
                out.add("entries", new JsonArray());
                return McpProjectTools.ok(out.toString(), "Listed " + label + " folder");
            }
            ArrayList<String> entries = new ArrayList<>();
            FileUtil.listDir(dir, entries);
            JsonArray arr = new JsonArray();
            String prefix = dir.endsWith(File.separator) ? dir : dir + File.separator;
            for (String path : entries) {
                JsonObject o = new JsonObject();
                String shown = path.startsWith(prefix) ? path.substring(prefix.length()) : new File(path).getName();
                o.addProperty("name", shown);
                o.addProperty("path", shown);
                o.addProperty("directory", new File(path).isDirectory());
                if (new File(path).isFile()) o.addProperty("size", new File(path).length());
                arr.add(o);
            }
            JsonObject out = new JsonObject();
            out.add("entries", arr);
            return McpProjectTools.ok(out.toString(), "Listed " + label + " folder");
        }

        if ("read".equals(action)) {
            String path = inside(root, rel);
            if (!FileUtil.isExistFile(path)) return McpProjectTools.fail(label + " file not found: " + rel);
            JsonObject out = new JsonObject();
            out.addProperty("path", rel);
            out.addProperty("content", FileUtil.readFile(path));
            return McpProjectTools.ok(out.toString(), "Read " + label + " " + rel);
        }

        if ("write".equals(action)) {
            String path = inside(root, rel);
            List<McpLog.FileSnapshot> snaps = new ArrayList<>();
            snaps.add(McpLog.captureSnapshot(new File(path)));
            File parent = new File(path).getParentFile();
            if (parent != null && !parent.exists()) FileUtil.makeDir(parent.getAbsolutePath());
            FileUtil.writeFile(path, McpProjectTools.str(args, "content", ""));
            return McpProjectTools.ok("{\"path\":\"" + rel + "\"}", "Wrote " + label + " " + rel, snaps);
        }

        if ("create_dir".equals(action)) {
            String path = inside(root, rel);
            if (FileUtil.isExistFile(path)) return McpProjectTools.fail("Already exists: " + rel);
            FileUtil.makeDir(path);
            return McpProjectTools.ok("{\"path\":\"" + rel + "\"}", "Created " + label + " folder " + rel);
        }

        if ("delete".equals(action)) {
            String path = inside(root, rel);
            if (!FileUtil.isExistFile(path)) return McpProjectTools.fail(label + " not found: " + rel);
            List<McpLog.FileSnapshot> snaps = new ArrayList<>();
            snaps.add(McpLog.captureSnapshot(new File(path)));
            FileUtil.deleteFile(path);
            return McpProjectTools.ok("{\"deleted\":\"" + rel + "\"}", "Deleted " + label + " " + rel, snaps);
        }

        if ("rename".equals(action)) {
            String newRel = McpProjectTools.str(args, "new_path", "");
            if (newRel.isEmpty()) return McpProjectTools.fail("Missing 'new_path'");
            String from = inside(root, rel);
            String to = inside(root, newRel);
            if (!FileUtil.isExistFile(from)) return McpProjectTools.fail(label + " not found: " + rel);
            List<McpLog.FileSnapshot> snaps = new ArrayList<>();
            snaps.add(McpLog.captureSnapshot(new File(from)));
            snaps.add(McpLog.captureSnapshot(new File(to)));
            if (!FileUtil.renameFile(from, to)) return McpProjectTools.fail("Could not rename " + rel + " to " + newRel);
            JsonObject out = new JsonObject();
            out.addProperty("from", rel);
            out.addProperty("to", newRel);
            return McpProjectTools.ok(out.toString(), "Renamed " + rel + " to " + newRel, snaps);
        }

        return McpProjectTools.fail("Unknown action '" + action + "'");
    }

    // ------------------------------------------------------------------ permission manager

    private static McpProjectTools.Result permissionManager(String scId, JsonObject args) {
        String action = McpProjectTools.str(args, "action", "list");
        String path = new FilePathUtil().getPathPermission(scId);

        if ("list".equals(action)) {
            FileResConfig frc = new FileResConfig(scId);
            JsonArray arr = new JsonArray();
            for (String p : frc.getPermissionList()) arr.add(p);
            JsonObject out = new JsonObject();
            out.add("permissions", arr);
            return McpProjectTools.ok(out.toString(), "Listed permissions");
        }

        List<McpLog.FileSnapshot> snaps = new ArrayList<>();
        snaps.add(McpLog.captureSnapshot(new File(path)));

        if ("reset".equals(action)) {
            FileUtil.writeFile(path, "[]");
            return McpProjectTools.ok("{\"permissions\":[]}", "Reset permissions", snaps);
        }

        String permission = McpProjectTools.str(args, "permission", "");
        if (permission.isEmpty()) return McpProjectTools.fail("Missing 'permission'");

        FileResConfig frc = new FileResConfig(scId);
        ArrayList<String> list = frc.getPermissionList();
        if ("add".equals(action)) {
            if (!list.contains(permission)) list.add(permission);
        } else if ("remove".equals(action)) {
            list.remove(permission);
        } else {
            return McpProjectTools.fail("Unknown action '" + action + "'");
        }
        FileUtil.writeFile(path, GSON.toJson(list));
        JsonArray arr = new JsonArray();
        for (String p : list) arr.add(p);
        JsonObject out = new JsonObject();
        out.add("permissions", arr);
        return McpProjectTools.ok(out.toString(),
                ("add".equals(action) ? "Added" : "Removed") + " permission " + permission, snaps);
    }

    // ------------------------------------------------------------------ appcompat manager

    private static McpProjectTools.Result appcompatManager(String scId, JsonObject args) {
        String action = McpProjectTools.str(args, "action", "list");
        String xmlName = McpProjectTools.str(args, "xml_name", "");
        if (xmlName.isEmpty()) return McpProjectTools.fail("Missing 'xml_name'");
        String path = McpProjectTools.dataDir(scId) + "/injection/appcompat/" + xmlName.replaceAll("\\.xml$", "");

        ArrayList<HashMap<String, Object>> injections;
        if (!FileUtil.isExistFile(path) || FileUtil.readFile(path).isEmpty()) {
            injections = GSON.fromJson(dev.aldi.sayuti.editor.injection.AppCompatInjection.getDefaultActivityInjections(), mod.hey.studios.util.Helper.TYPE_MAP_LIST);
        } else {
            injections = GSON.fromJson(FileUtil.readFile(path), mod.hey.studios.util.Helper.TYPE_MAP_LIST);
        }
        if (injections == null) injections = new ArrayList<>();

        if ("list".equals(action)) {
            JsonArray arr = new JsonArray();
            for (HashMap<String, Object> m : injections) {
                JsonObject o = new JsonObject();
                Object type = m.get("type");
                Object value = m.get("value");
                o.addProperty("type", type != null ? String.valueOf(type) : "");
                o.addProperty("value", value != null ? String.valueOf(value) : "");
                arr.add(o);
            }
            JsonObject out = new JsonObject();
            out.addProperty("xml_name", xmlName);
            out.add("injections", arr);
            return McpProjectTools.ok(out.toString(), "Listed AppCompat injections");
        }

        List<McpLog.FileSnapshot> snaps = new ArrayList<>();
        snaps.add(McpLog.captureSnapshot(new File(path)));

        if ("reset".equals(action)) {
            FileUtil.writeFile(path, dev.aldi.sayuti.editor.injection.AppCompatInjection.getDefaultActivityInjections());
            dev.aldi.sayuti.editor.injection.AppCompatInjection.refreshInjections();
            return McpProjectTools.ok("{\"reset\":true}", "Reset AppCompat injections", snaps);
        }

        String attribute = McpProjectTools.str(args, "attribute", "");
        String value = McpProjectTools.str(args, "value", "");
        String type = McpProjectTools.str(args, "type", "activity");

        if ("add".equals(action)) {
            if (attribute.isEmpty()) return McpProjectTools.fail("Missing 'attribute'");
            HashMap<String, Object> map = new HashMap<>();
            map.put("type", type);
            map.put("value", attribute + "=\"" + value + "\"");
            injections.add(map);
        } else if ("remove".equals(action)) {
            int index = McpProjectTools.num(args, "index", -1);
            if (index >= 0 && index < injections.size()) {
                injections.remove(index);
            } else {
                String wanted = attribute + "=\"" + value + "\"";
                boolean removed = false;
                for (int i = injections.size() - 1; i >= 0; i--) {
                    Object v = injections.get(i).get("value");
                    if (v != null && String.valueOf(v).equals(wanted)) {
                        injections.remove(i);
                        removed = true;
                        break;
                    }
                }
                if (!removed) return McpProjectTools.fail("No injection matching " + wanted);
            }
        } else {
            return McpProjectTools.fail("Unknown action '" + action + "'");
        }

        File parent = new File(path).getParentFile();
        if (parent != null && !parent.exists()) FileUtil.makeDir(parent.getAbsolutePath());
        FileUtil.writeFile(path, GSON.toJson(injections));
        dev.aldi.sayuti.editor.injection.AppCompatInjection.refreshInjections();
        return McpProjectTools.ok("{\"count\":" + injections.size() + "}", "Updated AppCompat injections for " + xmlName, snaps);
    }

    // ------------------------------------------------------------------ manifest injections

    private static McpProjectTools.Result manifestInjections(String scId, JsonObject args) {
        String action = McpProjectTools.str(args, "action", "list");
        String dir = McpProjectTools.dataDir(scId) + "/Injection/androidmanifest";
        String attributesPath = dir + "/attributes.json";
        String componentsPath = dir + "/activities_components.json";

        ArrayList<HashMap<String, Object>> attributes = readListMap(attributesPath);

        if ("list".equals(action)) {
            JsonArray activities = new JsonArray();
            JsonArray application = new JsonArray();
            JsonArray permissions = new JsonArray();
            ArrayList<String> seen = new ArrayList<>();
            for (HashMap<String, Object> entry : attributes) {
                Object name = entry.get("name");
                Object value = entry.get("value");
                String n = name != null ? String.valueOf(name) : "";
                String v = value != null ? String.valueOf(value) : "";
                if ("_application_attrs".equals(n)) {
                    application.add(v);
                } else if ("_application_permissions".equals(n)) {
                    permissions.add(v);
                } else if ("_apply_for_all_activities".equals(n)) {
                    application.add(v);
                } else if (!seen.contains(n)) {
                    seen.add(n);
                    activities.add(n);
                }
            }
            JsonObject out = new JsonObject();
            out.add("activities", activities);
            out.add("application_attributes", application);
            out.add("application_permissions", permissions);
            return McpProjectTools.ok(out.toString(), "Listed manifest injections");
        }

        List<McpLog.FileSnapshot> snaps = new ArrayList<>();
        snaps.add(McpLog.captureSnapshot(new File(attributesPath)));
        snaps.add(McpLog.captureSnapshot(new File(componentsPath)));

        if ("add_attribute".equals(action)) {
            String activity = McpProjectTools.str(args, "activity", "_application_attrs");
            String attribute = McpProjectTools.str(args, "attribute", "");
            String value = McpProjectTools.str(args, "value", "");
            if (attribute.isEmpty()) return McpProjectTools.fail("Missing 'attribute'");
            HashMap<String, Object> item = new HashMap<>();
            item.put("name", activity);
            item.put("value", attribute + "=\"" + value + "\"");
            attributes.add(item);
            File parent = new File(attributesPath).getParentFile();
            if (parent != null && !parent.exists()) FileUtil.makeDir(parent.getAbsolutePath());
            FileUtil.writeFile(attributesPath, GSON.toJson(attributes));
            return McpProjectTools.ok("{\"activity\":\"" + activity + "\",\"count\":" + attributes.size() + "}",
                    "Added " + attribute + " to " + activity, snaps);
        }

        if ("remove_activity".equals(action)) {
            String activity = McpProjectTools.str(args, "activity", "");
            if (activity.isEmpty()) return McpProjectTools.fail("Missing 'activity'");
            for (int i = attributes.size() - 1; i >= 0; i--) {
                Object name = attributes.get(i).get("name");
                if (name != null && activity.equals(String.valueOf(name))) attributes.remove(i);
            }
            FileUtil.writeFile(attributesPath, GSON.toJson(attributes));
            ArrayList<HashMap<String, Object>> components = readListMap(componentsPath);
            for (int i = components.size() - 1; i >= 0; i--) {
                Object name = components.get(i).get("name");
                if (name != null && activity.equals(String.valueOf(name))) {
                    components.remove(i);
                    break;
                }
            }
            FileUtil.writeFile(componentsPath, GSON.toJson(components));
            return McpProjectTools.ok("{\"removed\":\"" + activity + "\"}", "Removed injections for " + activity, snaps);
        }

        return McpProjectTools.fail("Unknown action '" + action + "'");
    }

    private static ArrayList<HashMap<String, Object>> readListMap(String path) {
        if (FileUtil.isExistFile(path)) {
            try {
                ArrayList<HashMap<String, Object>> data = GSON.fromJson(FileUtil.readFile(path), mod.hey.studios.util.Helper.TYPE_MAP_LIST);
                if (data != null) return data;
            } catch (Exception ignored) {
            }
        }
        return new ArrayList<>();
    }

    // ------------------------------------------------------------------ command managers

    private static McpProjectTools.Result commands(String scId, JsonObject args, String ignored) {
        String action = McpProjectTools.str(args, "action", "list");
        String path = a.a.a.wq.b(scId) + "/command";
        ArrayList<HashMap<String, Object>> commands = readListMap(path);

        if ("list".equals(action)) {
            JsonArray arr = new JsonArray();
            for (HashMap<String, Object> c : commands) {
                JsonObject o = new JsonObject();
                for (String key : new String[]{"input", "reference", "command", "distance", "after", "before"}) {
                    Object v = c.get(key);
                    if (v != null) o.addProperty(key, String.valueOf(v));
                }
                arr.add(o);
            }
            JsonObject out = new JsonObject();
            out.add("commands", arr);
            return McpProjectTools.ok(out.toString(), "Listed commands");
        }

        List<McpLog.FileSnapshot> snaps = new ArrayList<>();
        snaps.add(McpLog.captureSnapshot(new File(path)));

        if ("add".equals(action)) {
            String file = McpProjectTools.str(args, "file", "");
            String reference = McpProjectTools.str(args, "reference", "");
            if (file.isEmpty()) return McpProjectTools.fail("Missing 'file'");
            if (reference.isEmpty()) return McpProjectTools.fail("Missing 'reference'");
            HashMap<String, Object> map = new HashMap<>();
            map.put("reference", reference);
            map.put("distance", McpProjectTools.num(args, "distance", 0));
            map.put("after", McpProjectTools.num(args, "after", 0));
            map.put("before", McpProjectTools.num(args, "before", 0));
            map.put("command", McpProjectTools.str(args, "command", "insert"));
            map.put("input", ">" + file + "\n" + McpProjectTools.str(args, "changes", ""));
            commands.add(map);
        } else if ("remove".equals(action)) {
            int index = McpProjectTools.num(args, "index", -1);
            if (index < 0 || index >= commands.size()) return McpProjectTools.fail("No command at index " + index);
            commands.remove(index);
        } else if ("move".equals(action)) {
            int index = McpProjectTools.num(args, "index", -1);
            if (index < 0 || index >= commands.size()) return McpProjectTools.fail("No command at index " + index);
            int target = "down".equalsIgnoreCase(McpProjectTools.str(args, "direction", "up")) ? index + 1 : index - 1;
            if (target < 0 || target >= commands.size()) return McpProjectTools.fail("Cannot move command at index " + index);
            java.util.Collections.swap(commands, index, target);
        } else {
            return McpProjectTools.fail("Unknown action '" + action + "'");
        }

        File parent = new File(path).getParentFile();
        if (parent != null && !parent.exists()) FileUtil.makeDir(parent.getAbsolutePath());
        FileUtil.writeFile(path, GSON.toJson(commands));
        return McpProjectTools.ok("{\"count\":" + commands.size() + "}", "Updated commands (" + commands.size() + ")", snaps);
    }

    // ------------------------------------------------------------------ path safety

    static String inside(String root, String relative) {
        String rel = relative == null ? "" : relative.trim();
        while (rel.startsWith("/")) rel = rel.substring(1);
        File base = new File(root);
        File target = rel.isEmpty() ? base : new File(base, rel);
        try {
            String canonRoot = base.getCanonicalPath();
            String canonTarget = target.getCanonicalPath();
            if (!canonTarget.equals(canonRoot) && !canonTarget.startsWith(canonRoot + File.separator)) {
                throw new IllegalArgumentException("Path escapes " + root + ": " + relative);
            }
            return canonTarget;
        } catch (java.io.IOException e) {
            throw new IllegalArgumentException("Bad path: " + relative);
        }
    }
}
