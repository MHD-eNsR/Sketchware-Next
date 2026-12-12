package sketchware.plus.ai.mcp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import dev.aldi.sayuti.editor.manage.LocalLibrariesUtil;
import sketchware.plus.SketchApplication;
import sketchware.plus.ai.SketchwareManifestAiHelper;
import sketchware.plus.utility.GsonUtils;

/**
 * AndroidManifest editing over MCP and Supabase client libraries.
 *
 * The manifest tools go through SketchwareManifestAiHelper, the same helper the manifest
 * editor screen uses, so direct edits are stored as baseline+edit pairs and future project
 * additions still merge into them.
 */
final class McpManifestTools {

    private static final String SUPABASE_GROUP = "io.github.jan-tennert.supabase";

    private McpManifestTools() {
    }

    static List<JsonObject> definitions() {
        List<JsonObject> out = new ArrayList<>();

        JsonObject read = McpProjectTools.def("manifest_read",
                "Read the project's full AndroidManifest.xml, including edits made in the manifest editor.");
        out.add(read);

        JsonObject edit = McpProjectTools.def("manifest_edit",
                "Edit AndroidManifest.xml the way the manifest editor saves it: pass the complete new XML in 'content', "
                        + "or patch it by anchor with reference/command/input_code. Edits are stored as a baseline plus edit "
                        + "pair, so later project additions still merge in. Validated before saving.");
        McpProjectTools.prop(edit, "content", "string", "complete replacement AndroidManifest.xml");
        McpProjectTools.prop(edit, "reference", "string", "exact anchor line to patch at");
        McpProjectTools.prop(edit, "command", "string", "insert | add | replace | find-replace");
        McpProjectTools.prop(edit, "input_code", "string", "XML to insert or replace with");
        McpProjectTools.prop(edit, "distance", "integer", "offset from the anchor, default 0");
        McpProjectTools.prop(edit, "after", "integer", "lines to delete after the anchor, default 0");
        McpProjectTools.prop(edit, "before", "integer", "lines to delete before the anchor, default 0");
        out.add(edit);

        JsonObject supabase = McpProjectTools.def("supabase_manager",
                "Supabase libraries: list the Supabase client libraries enabled in this project, add one by downloading "
                        + "its Maven artifact through the same dependency path the Library Manager uses, or remove one. "
                        + "Supabase is not a built-in library in this app, so it is added as downloaded local libraries.");
        McpProjectTools.prop(supabase, "action", "string", "list | enable | disable");
        McpProjectTools.prop(supabase, "artifact", "string", "postgrest-kt | gotrue-kt | storage-kt | realtime-kt | functions-kt, or a full group:artifact:version");
        McpProjectTools.prop(supabase, "version", "string", "client library version, e.g. 3.0.3");
        McpProjectTools.prop(supabase, "name", "string", "enabled library name to remove, for disable");
        McpProjectTools.require(supabase, "action");
        out.add(supabase);

        return out;
    }

    static boolean handles(String name) {
        return "manifest_read".equals(name) || "manifest_edit".equals(name) || "supabase_manager".equals(name);
    }

    static McpProjectTools.Result execute(String scId, String name, JsonObject args) {
        try {
            if ("manifest_read".equals(name)) return read(scId);
            if ("manifest_edit".equals(name)) return edit(scId, args);
            return supabase(scId, args);
        } catch (Throwable t) {
            return McpProjectTools.fail(name + " failed: " + (t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName()));
        }
    }

    // ------------------------------------------------------------------ manifest

    private static McpProjectTools.Result read(String scId) throws Exception {
        String xml = SketchwareManifestAiHelper.read(SketchApplication.getContext(), scId, null);
        JsonObject out = new JsonObject();
        out.addProperty("content", xml);
        return McpProjectTools.ok(out.toString(), "Read AndroidManifest.xml");
    }

    private static McpProjectTools.Result edit(String scId, JsonObject args) {
        String content = McpProjectTools.str(args, "content", "");
        JSONObject result;
        List<McpLog.FileSnapshot> snaps = new ArrayList<>();
        snaps.add(McpLog.captureSnapshot(new java.io.File(
                sketchware.plus.utility.FileUtil.getExternalStorageDir() + "/.sketchware/data/" + scId
                        + "/Injection/androidmanifest/direct-edits.json")));

        if (!content.trim().isEmpty()) {
            result = SketchwareManifestAiHelper.applyDirectXmlEdit(SketchApplication.getContext(), scId, content, null);
        } else {
            String reference = McpProjectTools.str(args, "reference", "");
            String input = McpProjectTools.str(args, "input_code", "");
            if (reference.isEmpty() || input.isEmpty()) {
                return McpProjectTools.fail("Pass either 'content' or both 'reference' and 'input_code'");
            }
            result = SketchwareManifestAiHelper.applyXmlPatch(
                    SketchApplication.getContext(), scId, reference,
                    McpProjectTools.num(args, "distance", 0),
                    McpProjectTools.num(args, "after", 0),
                    McpProjectTools.num(args, "before", 0),
                    McpProjectTools.str(args, "command", "insert"),
                    input, null);
        }

        String status = result.optString("status", "");
        String message = result.optString("message", "");
        if (!"success".equals(status)) {
            return McpProjectTools.fail("Manifest edit rejected: " + message);
        }
        JsonObject out = new JsonObject();
        out.addProperty("status", status);
        out.addProperty("message", message);
        return McpProjectTools.ok(out.toString(), "Edited AndroidManifest.xml", snaps);
    }

    // ------------------------------------------------------------------ supabase

    private static McpProjectTools.Result supabase(String scId, JsonObject args) {
        String action = McpProjectTools.str(args, "action", "list");
        McpProjectTools.ensureProject(scId);
        ArrayList<HashMap<String, Object>> libs = LocalLibrariesUtil.getLocalLibraries(scId);

        if ("list".equals(action)) {
            JsonArray arr = new JsonArray();
            for (HashMap<String, Object> lib : libs) {
                Object n = lib.get("name");
                if (n == null) continue;
                String name = String.valueOf(n);
                if (name.toLowerCase().contains("supabase")) arr.add(name);
            }
            JsonObject out = new JsonObject();
            out.add("enabled", arr);
            out.addProperty("note", "Supabase client libraries enabled as downloaded local libraries");
            return McpProjectTools.ok(out.toString(), "Listed Supabase libraries");
        }

        if ("enable".equals(action)) {
            String artifact = McpProjectTools.str(args, "artifact", "");
            if (artifact.isEmpty()) return McpProjectTools.fail("Missing 'artifact' (e.g. postgrest-kt)");
            String coordinate = artifact.contains(":") ? artifact
                    : SUPABASE_GROUP + ":" + artifact + ":" + McpProjectTools.str(args, "version", "");
            if (coordinate.endsWith(":")) {
                return McpProjectTools.fail("Missing 'version' for " + artifact
                        + ". Pass the client library version to download, e.g. 3.0.3.");
            }
            String[] parts = coordinate.split(":");
            if (parts.length != 3) {
                return McpProjectTools.fail("Invalid coordinate '" + coordinate + "'. Expected group:artifact:version");
            }
            return McpDependencyDownloader.download(scId, coordinate, parts[0], parts[1], parts[2], false);
        }

        if ("disable".equals(action)) {
            String name = McpProjectTools.str(args, "name", "");
            if (name.isEmpty()) return McpProjectTools.fail("Missing 'name'");
            List<McpLog.FileSnapshot> snaps = new ArrayList<>();
            snaps.add(McpLog.captureSnapshot(LocalLibrariesUtil.getLocalLibFile(scId)));
            boolean removed = false;
            for (int i = libs.size() - 1; i >= 0; i--) {
                Object n = libs.get(i).get("name");
                if (n != null && name.equals(String.valueOf(n))) {
                    libs.remove(i);
                    removed = true;
                    break;
                }
            }
            if (!removed) return McpProjectTools.fail("No enabled library named '" + name + "'");
            LocalLibrariesUtil.rewriteLocalLibFile(scId, GsonUtils.getGson().toJson(libs));
            return McpProjectTools.ok("{\"removed\":\"" + name + "\"}", "Removed library " + name, snaps);
        }

        return McpProjectTools.fail("Unknown action '" + action + "'");
    }
}
