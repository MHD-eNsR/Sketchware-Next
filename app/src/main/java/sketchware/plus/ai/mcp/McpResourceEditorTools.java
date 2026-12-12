package sketchware.plus.ai.mcp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import a.a.a.wq;
import sketchware.plus.activities.resourceseditor.components.models.ColorModel;
import sketchware.plus.activities.resourceseditor.components.utils.ColorsEditorManager;
import sketchware.plus.activities.resourceseditor.components.utils.StringsEditorManager;
import sketchware.plus.utility.FileUtil;
import sketchware.plus.utility.XmlUtil;

/**
 * Resource Editor: structured strings.xml and colors.xml editing through the same editors
 * the Resources Editor screen uses, so entries are written in the exact shape it produces.
 */
final class McpResourceEditorTools {

    private McpResourceEditorTools() {
    }

    static List<JsonObject> definitions() {
        List<JsonObject> out = new ArrayList<>();
        JsonObject tool = McpProjectTools.def("resource_editor",
                "Resource Editor: list, add, update or delete string and color resources in values/strings.xml and "
                        + "values/colors.xml through the Resources Editor's own editors.");
        McpProjectTools.prop(tool, "action", "string", "list | add | update | delete");
        McpProjectTools.prop(tool, "kind", "string", "string | color");
        McpProjectTools.prop(tool, "key", "string", "resource name, e.g. app_title");
        McpProjectTools.prop(tool, "value", "string", "resource value, e.g. My App or #FF112233");
        McpProjectTools.require(tool, "action", "kind");
        out.add(tool);
        return out;
    }

    static boolean handles(String name) {
        return "resource_editor".equals(name);
    }

    static McpProjectTools.Result execute(String scId, String name, JsonObject args) {
        try {
            String action = McpProjectTools.str(args, "action", "list");
            String kind = McpProjectTools.str(args, "kind", "string");
            String key = McpProjectTools.str(args, "key", "");
            String value = McpProjectTools.str(args, "value", "");
            String dir = wq.b(scId) + "/files/resource/values";
            if ("color".equalsIgnoreCase(kind)) return colors(dir, action, key, value);
            return strings(scId, dir, action, key, value);
        } catch (Throwable t) {
            return McpProjectTools.fail("resource_editor failed: " + (t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName()));
        }
    }

    private static McpProjectTools.Result strings(String scId, String dir, String action, String key, String value) {
        String path = dir + "/strings.xml";
        StringsEditorManager manager = new StringsEditorManager();
        manager.sc_id = scId;
        manager.isDefaultVariant = true;
        ArrayList<HashMap<String, Object>> entries = new ArrayList<>();
        if (FileUtil.isExistFile(path)) {
            manager.convertXmlStringsToListMap(FileUtil.readFile(path), entries);
        }

        if ("list".equals(action)) {
            return McpProjectTools.ok(toJson(entries, "key", "text"), "Listed strings");
        }

        if (key.isEmpty()) return McpProjectTools.fail("Missing 'key'");

        List<McpLog.FileSnapshot> snaps = new ArrayList<>();
        snaps.add(McpLog.captureSnapshot(new File(path)));
        int existing = indexOf(entries, "key", key);

        if ("add".equals(action) || "update".equals(action)) {
            HashMap<String, Object> entry = new HashMap<>();
            entry.put("key", key);
            entry.put("text", value);
            if (existing >= 0) entries.set(existing, entry);
            else entries.add(entry);
        } else if ("delete".equals(action)) {
            if (existing < 0) return McpProjectTools.fail("No string named '" + key + "'");
            entries.remove(existing);
        } else {
            return McpProjectTools.fail("Unknown action '" + action + "'");
        }

        File parent = new File(dir);
        if (!parent.exists()) FileUtil.makeDir(dir);
        XmlUtil.saveXml(path, manager.convertListMapToXmlStrings(entries, manager.notesMap));
        return McpProjectTools.ok(toJson(entries, "key", "text"), "Saved strings.xml", snaps);
    }

    private static McpProjectTools.Result colors(String dir, String action, String key, String value) {
        String path = dir + "/colors.xml";
        ColorsEditorManager manager = new ColorsEditorManager();
        manager.contentPath = path;
        ArrayList<ColorModel> entries = new ArrayList<>();
        if (FileUtil.isExistFile(path)) {
            manager.parseColorsXML(entries, FileUtil.readFile(path));
        }

        if ("list".equals(action)) {
            JsonArray arr = new JsonArray();
            for (ColorModel model : entries) {
                JsonObject o = new JsonObject();
                o.addProperty("key", model.getColorName());
                o.addProperty("value", model.getColorValue());
                arr.add(o);
            }
            JsonObject out = new JsonObject();
            out.add("items", arr);
            return McpProjectTools.ok(out.toString(), "Listed colors");
        }

        if (key.isEmpty()) return McpProjectTools.fail("Missing 'key'");

        List<McpLog.FileSnapshot> snaps = new ArrayList<>();
        snaps.add(McpLog.captureSnapshot(new File(path)));
        int existing = -1;
        for (int i = 0; i < entries.size(); i++) {
            if (entries.get(i).getColorName().equals(key)) {
                existing = i;
                break;
            }
        }

        if ("add".equals(action) || "update".equals(action)) {
            if (existing >= 0) {
                entries.get(existing).setColorValue(value);
            } else {
                entries.add(new ColorModel(key, value));
            }
        } else if ("delete".equals(action)) {
            if (existing < 0) return McpProjectTools.fail("No color named '" + key + "'");
            entries.remove(existing);
        } else {
            return McpProjectTools.fail("Unknown action '" + action + "'");
        }

        File parent = new File(dir);
        if (!parent.exists()) FileUtil.makeDir(dir);
        XmlUtil.saveXml(path, manager.convertListToXml(entries, manager.notesMap));
        JsonArray arr = new JsonArray();
        for (ColorModel model : entries) {
            JsonObject o = new JsonObject();
            o.addProperty("key", model.getColorName());
            o.addProperty("value", model.getColorValue());
            arr.add(o);
        }
        JsonObject out = new JsonObject();
        out.add("items", arr);
        return McpProjectTools.ok(out.toString(), "Saved colors.xml", snaps);
    }

    private static int indexOf(ArrayList<HashMap<String, Object>> entries, String field, String key) {
        for (int i = 0; i < entries.size(); i++) {
            Object v = entries.get(i).get(field);
            if (v != null && key.equals(String.valueOf(v))) return i;
        }
        return -1;
    }

    private static String toJson(ArrayList<HashMap<String, Object>> entries, String keyField, String valueField) {
        JsonArray arr = new JsonArray();
        for (HashMap<String, Object> entry : entries) {
            JsonObject o = new JsonObject();
            Object k = entry.get(keyField);
            Object v = entry.get(valueField);
            o.addProperty("key", k != null ? String.valueOf(k) : "");
            o.addProperty("value", v != null ? String.valueOf(v) : "");
            arr.add(o);
        }
        JsonObject out = new JsonObject();
        out.add("items", arr);
        return out.toString();
    }
}
