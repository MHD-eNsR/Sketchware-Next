package sketchware.plus.ai.mcp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

import sketchware.plus.SketchApplication;
import sketchware.plus.ai.SketchwareManifestAiHelper;
import sketchware.plus.util.library.SupabaseLibraryHandler;

/**
 * AndroidManifest editing over MCP and Supabase client libraries.
 *
 * The manifest tools go through SketchwareManifestAiHelper, the same helper the manifest
 * editor screen uses, so direct edits are stored as baseline+edit pairs and future project
 * additions still merge into them.
 */
final class McpManifestTools {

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
                "Supabase built-in library: read its state, turn it on or off, and choose which Supabase modules are "
                        + "added. The Library Manager shows the same switch right under Firebase, and the enabled modules "
                        + "are written into the generated build.gradle.");
        McpProjectTools.prop(supabase, "action", "string", "status | enable | disable | set_modules | set_credentials");
        McpProjectTools.prop(supabase, "url", "string", "Supabase project URL, https://<ref>.supabase.co");
        McpProjectTools.prop(supabase, "anon_key", "string", "Supabase anon key (JWT) from the project dashboard");
        McpProjectTools.prop(supabase, "modules", "array", "postgrest | auth | storage | realtime | functions");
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

        List<String> renamed = new ArrayList<>();
        if (!content.trim().isEmpty()) {
            content = normalizeComponentNames(content, renamed);
            result = SketchwareManifestAiHelper.applyDirectXmlEdit(SketchApplication.getContext(), scId, content, null);
        } else {
            String reference = McpProjectTools.str(args, "reference", "");
            String input = McpProjectTools.str(args, "input_code", "");
            if (reference.isEmpty() || input.isEmpty()) {
                return McpProjectTools.fail("Pass either 'content' or both 'reference' and 'input_code'");
            }
            input = normalizeComponentNames(input, renamed);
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
        if (!renamed.isEmpty()) {
            JsonArray fixed = new JsonArray();
            for (String note : renamed) fixed.add(note);
            out.add("component_names_fixed", fixed);
            out.addProperty("component_names_note", "A component name is a class name, not a file name: the name was "
                    + "written the way Android resolves it, as .ClassName.");
        }
        return McpProjectTools.ok(out.toString(), "Edited AndroidManifest.xml", snaps);
    }

    // ------------------------------------------------------------------ component names

    /**
     * A component name in the manifest is a class name, never a file name. A model that reads the
     * project's file list and writes {@code <service android:name="SolveService.java">} produces a
     * manifest whose class can never exist, so the build fails the DEX check after a successful
     * compile. The same happens with a bare {@code Foo}, which Android reads as a class in the
     * default package. Both are rewritten here, and the reply says what was rewritten.
     */
    static String normalizeComponentNames(String xml, List<String> notes) {
        if (xml == null || xml.isEmpty()) return xml;
        java.util.regex.Pattern pattern = java.util.regex.Pattern.compile(
                "(<(?:activity|service|receiver|provider)\\b[^>]*?android:name\\s*=\\s*\")([^\"]+)(\")");
        java.util.regex.Matcher matcher = pattern.matcher(xml);
        StringBuffer out = new StringBuffer();
        while (matcher.find()) {
            String original = matcher.group(2);
            String fixed = componentClassName(original);
            if (!fixed.equals(original) && notes != null) notes.add(original + " -> " + fixed);
            matcher.appendReplacement(out,
                    java.util.regex.Matcher.quoteReplacement(matcher.group(1) + fixed + matcher.group(3)));
        }
        matcher.appendTail(out);
        return out.toString();
    }

    /** {@code SolveService.java} becomes {@code .SolveService}; a fully qualified name is left alone. */
    static String componentClassName(String name) {
        String value = name == null ? "" : name.trim();
        if (value.endsWith(".java")) value = value.substring(0, value.length() - 5);
        else if (value.endsWith(".kt")) value = value.substring(0, value.length() - 3);
        if (value.isEmpty()) return value;
        return value.contains(".") ? value : "." + value;
    }

    // ------------------------------------------------------------------ supabase

    /** Drives the project's Supabase built-in library slot, the same state the Library Manager row edits. */
    private static McpProjectTools.Result supabase(String scId, JsonObject args) {
        String action = McpProjectTools.str(args, "action", "status");
        SupabaseLibraryHandler handler = new SupabaseLibraryHandler(scId);

        List<McpLog.FileSnapshot> snaps = new ArrayList<>();
        snaps.add(McpLog.captureSnapshot(new java.io.File(
                sketchware.plus.utility.FileUtil.getExternalStorageDir() + "/.sketchware/data/" + scId + "/supabase")));

        if ("status".equals(action) || "list".equals(action)) {
            return McpProjectTools.ok(statusJson(handler).toString(), "Read Supabase library state");
        }

        if ("enable".equals(action) || "disable".equals(action)) {
            boolean enable = "enable".equals(action);
            handler.setEnabled(enable);
            if (enable && args != null && args.has("modules")) {
                JsonArray modules = args.getAsJsonArray("modules");
                ArrayList<String> wanted = new ArrayList<>();
                for (int i = 0; i < modules.size(); i++) {
                    String module = modules.get(i).getAsString().trim().toLowerCase();
                    if (SupabaseLibraryHandler.artifactOf(module) == null) {
                        return McpProjectTools.fail("Unknown Supabase module '" + module
                                + "'. Use postgrest, auth, storage, realtime or functions.");
                    }
                    wanted.add(module);
                }
                if (!wanted.isEmpty()) handler.setModules(wanted);
            }
            return McpProjectTools.ok(statusJson(handler).toString(),
                    (enable ? "Enabled" : "Disabled") + " the Supabase library", snaps);
        }

        if ("set_credentials".equals(action)) {
            String url = McpProjectTools.str(args, "url", "").trim();
            String anonKey = McpProjectTools.str(args, "anon_key", "").trim();
            if (url.isEmpty() || anonKey.isEmpty()) {
                return McpProjectTools.fail("Pass both 'url' and 'anon_key'");
            }
            if (!SupabaseLibraryHandler.isValidUrl(url)) {
                return McpProjectTools.fail("Invalid Supabase URL '" + url
                        + "'. Expected https://<project-ref>.supabase.co");
            }
            if (!SupabaseLibraryHandler.isValidAnonKey(anonKey)) {
                return McpProjectTools.fail("Invalid anon key: expected the JWT from the Supabase dashboard");
            }
            handler.setCredentials(url, anonKey);
            return McpProjectTools.ok(statusJson(handler).toString(), "Saved Supabase credentials", snaps);
        }

        if ("set_modules".equals(action)) {
            JsonArray modules = args != null && args.has("modules") ? args.getAsJsonArray("modules") : new JsonArray();
            ArrayList<String> wanted = new ArrayList<>();
            for (int i = 0; i < modules.size(); i++) {
                String module = modules.get(i).getAsString().trim().toLowerCase();
                if (SupabaseLibraryHandler.artifactOf(module) == null) {
                    return McpProjectTools.fail("Unknown Supabase module '" + module
                            + "'. Use postgrest, auth, storage, realtime or functions.");
                }
                wanted.add(module);
            }
            if (wanted.isEmpty()) return McpProjectTools.fail("Pass at least one module");
            handler.setModules(wanted);
            return McpProjectTools.ok(statusJson(handler).toString(), "Updated Supabase modules", snaps);
        }

        return McpProjectTools.fail("Unknown action '" + action + "'. Use status, enable, disable, set_modules or set_credentials.");
    }

    private static JsonObject statusJson(SupabaseLibraryHandler handler) {
        JsonObject out = new JsonObject();
        out.addProperty("enabled", handler.isEnabled());
        out.addProperty("client", handler.getClient());
        out.addProperty("version", SupabaseLibraryHandler.CLIENT_VERSION);
        out.addProperty("url", handler.getUrl());
        out.addProperty("has_anon_key", !handler.getAnonKey().isEmpty());
        out.addProperty("credentials_valid", handler.hasCredentials());
        JsonArray modules = new JsonArray();
        for (String module : handler.getModules()) modules.add(module);
        out.add("modules", modules);
        JsonArray dependencies = new JsonArray();
        for (String dependency : handler.getDependencies()) dependencies.add(dependency);
        out.add("dependencies", dependencies);
        return out;
    }
}
