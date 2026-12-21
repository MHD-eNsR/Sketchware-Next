package sketchware.plus.ai.mcp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;

import a.a.a.jC;

/**
 * MCP tools that reach the project managers the AssistantToolRegistry never exposed:
 * the Library Manager today, the remaining editor managers as they are added here.
 *
 * Every tool calls the same helpers the matching manager screen calls, and returns file
 * snapshots so {@link McpLog} can undo the action the same way it undoes the older tools.
 */
public final class McpProjectTools {

    private McpProjectTools() {
    }

    /** Outcome of one tool call: text for the MCP client, error flag, undo snapshots. */
    public static final class Result {
        public final String text;
        public final boolean isError;
        public final List<McpLog.FileSnapshot> snapshots;
        public final String summary;

        Result(String text, boolean isError, List<McpLog.FileSnapshot> snapshots, String summary) {
            this.text = text;
            this.isError = isError;
            this.snapshots = snapshots != null ? snapshots : new ArrayList<McpLog.FileSnapshot>();
            this.summary = summary;
        }
    }

    // ------------------------------------------------------------------ tool surface

    public static List<JsonObject> listTools() {
        List<JsonObject> out = new ArrayList<>();
        out.addAll(McpLibraryTools.definitions());
        out.addAll(McpFileTools.definitions());
        out.addAll(McpMediaTools.definitions());
        out.addAll(McpMiscTools.definitions());
        out.addAll(McpManifestTools.definitions());
        out.addAll(McpResourceEditorTools.definitions());
        out.addAll(McpDirectXmlTools.definitions());
        out.addAll(McpBuildTools.definitions());
        out.addAll(McpProjectStatusTools.definitions());
        out.addAll(McpProjectAdminTools.definitions());
        out.addAll(McpKeystoreTools.definitions());
        out.addAll(McpServiceTools.definitions());
        return out;
    }

    public static boolean handles(String toolName) {
        return McpLibraryTools.handles(toolName) || McpFileTools.handles(toolName)
                || McpMediaTools.handles(toolName) || McpMiscTools.handles(toolName) || McpManifestTools.handles(toolName) || McpResourceEditorTools.handles(toolName) || McpDirectXmlTools.handles(toolName)
                || McpBuildTools.handles(toolName) || McpProjectStatusTools.handles(toolName)
                || McpProjectAdminTools.handles(toolName) || McpKeystoreTools.handles(toolName)
                || McpServiceTools.handles(toolName);
    }

    public static Result execute(String scId, String toolName, JsonObject args) {
        if (McpLibraryTools.handles(toolName)) {
            return McpLibraryTools.execute(scId, toolName, args);
        }
        if (McpFileTools.handles(toolName)) {
            return McpFileTools.execute(scId, toolName, args);
        }
        if (McpMediaTools.handles(toolName)) {
            return McpMediaTools.execute(scId, toolName, args);
        }
        if (McpMiscTools.handles(toolName)) {
            return McpMiscTools.execute(scId, toolName, args);
        }
        if (McpManifestTools.handles(toolName)) {
            return McpManifestTools.execute(scId, toolName, args);
        }
        if (McpResourceEditorTools.handles(toolName)) {
            return McpResourceEditorTools.execute(scId, toolName, args);
        }
        if (McpDirectXmlTools.handles(toolName)) {
            return McpDirectXmlTools.execute(scId, toolName, args);
        }
        if (McpBuildTools.handles(toolName)) {
            return McpBuildTools.execute(scId, toolName, args);
        }
        if (McpProjectStatusTools.handles(toolName)) {
            return McpProjectStatusTools.execute(scId, toolName, args);
        }
        if (McpProjectAdminTools.handles(toolName)) {
            return McpProjectAdminTools.execute(scId, toolName, args);
        }
        if (McpKeystoreTools.handles(toolName)) {
            return McpKeystoreTools.execute(scId, toolName, args);
        }
        if (McpServiceTools.handles(toolName)) {
            return McpServiceTools.execute(scId, toolName, args);
        }
        return fail("Unknown tool: " + toolName);
    }

    // ------------------------------------------------------------------ shared helpers

    static Result ok(String text, String summary) {
        return new Result(text, false, null, summary);
    }

    static Result ok(String text, String summary, List<McpLog.FileSnapshot> snapshots) {
        return new Result(text, false, snapshots, summary);
    }

    static Result fail(String message) {
        JsonObject err = new JsonObject();
        err.addProperty("success", false);
        err.addProperty("error", message);
        return new Result(err.toString(), true, null, message);
    }

    /** Initialises the project managers the way McpToolExecutor.resolveProjectFile does. */
    static void ensureProject(String scId) {
        if (jC.b(scId) == null || jC.b(scId).b() == null || jC.b(scId).b().isEmpty()) {
            jC.b(scId, false);
            jC.a(scId, false);
            jC.c(scId, false);
        }
    }

    static String dataDir(String scId) {
        return sketchware.plus.utility.FileUtil.getExternalStorageDir() + "/.sketchware/data/" + scId;
    }

    // ------------------------------------------------------------------ JSON helpers

    static JsonObject def(String name, String description) {
        JsonObject tool = new JsonObject();
        tool.addProperty("name", name);
        tool.addProperty("description", description);
        JsonObject schema = new JsonObject();
        schema.addProperty("type", "object");
        schema.add("properties", new JsonObject());
        tool.add("inputSchema", schema);
        return tool;
    }

    static void prop(JsonObject tool, String key, String type, String description) {
        JsonObject schema = tool.getAsJsonObject("inputSchema");
        JsonObject props = schema.getAsJsonObject("properties");
        JsonObject p = new JsonObject();
        p.addProperty("type", type);
        p.addProperty("description", description);
        props.add(key, p);
    }

    static void require(JsonObject tool, String... keys) {
        JsonObject schema = tool.getAsJsonObject("inputSchema");
        JsonArray required = new JsonArray();
        for (String k : keys) required.add(k);
        schema.add("required", required);
    }

    static String str(JsonObject args, String key, String fallback) {
        if (args == null || !args.has(key) || args.get(key).isJsonNull()) return fallback;
        try {
            return args.get(key).getAsString();
        } catch (Exception e) {
            return fallback;
        }
    }

    static boolean bool(JsonObject args, String key, boolean fallback) {
        if (args == null || !args.has(key) || args.get(key).isJsonNull()) return fallback;
        try {
            return args.get(key).getAsBoolean();
        } catch (Exception e) {
            return fallback;
        }
    }

    static int num(JsonObject args, String key, int fallback) {
        if (args == null || !args.has(key) || args.get(key).isJsonNull()) return fallback;
        try {
            return args.get(key).getAsInt();
        } catch (Exception e) {
            return fallback;
        }
    }
}
