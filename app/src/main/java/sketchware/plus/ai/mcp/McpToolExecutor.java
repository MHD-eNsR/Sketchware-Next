package sketchware.plus.ai.mcp;

import sketchware.next.R;
import mod.hey.studios.util.Helper;
import com.besome.sketch.beans.ProjectFileBean;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.List;
import java.util.concurrent.locks.ReentrantLock;

import a.a.a.jC;
import com.besome.sketch.design.DesignActivity;
import sketchware.plus.ai.AssistantToolRegistry;
import sketchware.plus.ai.SkAssistantFragment;
import sketchware.plus.ai.ToolOrchestrator;

/**
 * MCP Tool Executor for Sketchware-Next:
 * Dispatches MCP tools natively through Sketchware-Next's AssistantToolRegistry
 * and ToolOrchestrator engine, adding action logging and 1-tap undo support.
 * Converted to standard MCP schema (name, description, inputSchema).
 */
public final class McpToolExecutor {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private McpToolExecutor() {
    }

    public static JsonArray listTools() {
        JsonArray result = new JsonArray();
        try {
            JSONArray nativeTools = AssistantToolRegistry.getAllTools();
            if (nativeTools != null) {
                for (int i = 0; i < nativeTools.length(); i++) {
                    JSONObject rawObj = nativeTools.optJSONObject(i);
                    if (rawObj == null) continue;

                    JsonObject mcpTool = new JsonObject();
                    if (rawObj.has("function")) {
                        JSONObject fn = rawObj.getJSONObject("function");
                        String toolName = fn.optString("name", "");
                        if (toolName.isEmpty()) continue;
                        mcpTool.addProperty("name", toolName);
                        mcpTool.addProperty("description", fn.optString("description", toolName));

                        JsonObject schema;
                        if (fn.has("parameters")) {
                            JsonElement paramsElement = JsonParser.parseString(fn.getJSONObject("parameters").toString());
                            schema = paramsElement.isJsonObject() ? paramsElement.getAsJsonObject() : createEmptyObjectSchema();
                        } else {
                            schema = createEmptyObjectSchema();
                        }
                        mcpTool.add("inputSchema", sanitizeToolSchema(toolName, schema));
                    } else {
                        String toolName = rawObj.optString("name", "");
                        if (toolName.isEmpty()) continue;
                        mcpTool.addProperty("name", toolName);
                        mcpTool.addProperty("description", rawObj.optString("description", toolName));
                        JsonObject schema;
                        if (rawObj.has("inputSchema")) {
                            JsonElement el = JsonParser.parseString(rawObj.getJSONObject("inputSchema").toString());
                            schema = el.isJsonObject() ? el.getAsJsonObject() : createEmptyObjectSchema();
                        } else if (rawObj.has("parameters")) {
                            JsonElement el = JsonParser.parseString(rawObj.getJSONObject("parameters").toString());
                            schema = el.isJsonObject() ? el.getAsJsonObject() : createEmptyObjectSchema();
                        } else {
                            schema = createEmptyObjectSchema();
                        }
                        mcpTool.add("inputSchema", sanitizeToolSchema(toolName, schema));
                    }
                    result.add(mcpTool);
                }
            }
        } catch (Exception ignored) {
        }

        // Append MCP safety & logging tools in standard MCP format
        result.add(createMcpToolDef("get_action_log", "Get the list of all logged MCP actions for this project with undo availability.", new JsonObject()));

        JsonObject undoProps = new JsonObject();
        JsonObject idProp = new JsonObject();
        idProp.addProperty("type", "string");
        idProp.addProperty("description", "Action ID to undo (omit to undo the latest action)");
        undoProps.add("action_id", idProp);
        result.add(createMcpToolDef("undo_action", "Undo a previous MCP action by action_id (or omit action_id to undo the latest action).", undoProps));

        // Manager tools: the editor managers the assistant registry never exposed.
        for (JsonObject managerTool : McpProjectTools.listTools()) {
            result.add(managerTool);
        }

        return result;
    }

    private static JsonObject createEmptyObjectSchema() {
        JsonObject emptySchema = new JsonObject();
        emptySchema.addProperty("type", "object");
        emptySchema.add("properties", new JsonObject());
        return emptySchema;
    }

    /**
     * Normalizes JSON Schema definitions for strict MCP clients such as Google Gemini:
     *  - Ensures root schema is {"type": "object", "properties": {...}}
     *  - Ensures every "array" property defines an "items" schema
     *  - Ensures nested "object" properties define concrete "properties" where known
     *  - Omits empty "required": [] arrays
     */
    private static JsonObject sanitizeToolSchema(String toolName, JsonObject schema) {
        if (schema == null) return createEmptyObjectSchema();
        if (!schema.has("type")) {
            schema.addProperty("type", "object");
        }
        if (!schema.has("properties") || !schema.get("properties").isJsonObject()) {
            schema.add("properties", new JsonObject());
        }
        if (schema.has("required") && schema.get("required").isJsonArray()
                && schema.getAsJsonArray("required").size() == 0) {
            schema.remove("required");
        }

        JsonObject props = schema.getAsJsonObject("properties");
        for (String key : props.keySet()) {
            JsonElement el = props.get(key);
            if (el == null || !el.isJsonObject()) continue;
            JsonObject prop = el.getAsJsonObject();
            String type = prop.has("type") && prop.get("type").isJsonPrimitive()
                    ? prop.get("type").getAsString()
                    : "";

            if ("array".equals(type) && !prop.has("items")) {
                if (("add_variables".equals(toolName) || "add_lists".equals(toolName)) && "items".equals(key)) {
                    JsonObject itemSchema = new JsonObject();
                    itemSchema.addProperty("type", "object");
                    JsonObject itemProps = new JsonObject();
                    JsonObject nameProp = new JsonObject();
                    nameProp.addProperty("type", "string");
                    nameProp.addProperty("description", "Optional variable/list name");
                    itemProps.add("name", nameProp);
                    JsonObject typeProp = new JsonObject();
                    typeProp.addProperty("type", "string");
                    typeProp.addProperty("description", "Type (e.g. string, number, boolean, map)");
                    itemProps.add("type", typeProp);
                    itemSchema.add("properties", itemProps);
                    prop.add("items", itemSchema);
                } else if ("add_more_block".equals(toolName) && "params".equals(key)) {
                    JsonObject itemSchema = new JsonObject();
                    itemSchema.addProperty("type", "object");
                    JsonObject itemProps = new JsonObject();
                    JsonObject nameProp = new JsonObject();
                    nameProp.addProperty("type", "string");
                    nameProp.addProperty("description", "Parameter name");
                    itemProps.add("name", nameProp);
                    JsonObject typeProp = new JsonObject();
                    typeProp.addProperty("type", "string");
                    typeProp.addProperty("description", "Parameter type (string, number, boolean, map, list string, list map, view)");
                    itemProps.add("type", typeProp);
                    itemSchema.add("properties", itemProps);
                    prop.add("items", itemSchema);
                } else {
                    JsonObject fallbackItem = new JsonObject();
                    fallbackItem.addProperty("type", "string");
                    prop.add("items", fallbackItem);
                }
            } else if ("object".equals(type) && !prop.has("properties")) {
                JsonObject nestedProps = new JsonObject();
                if ("create_activity".equals(toolName) && "options".equals(key)) {
                    String[] flags = {"toolbar", "fullscreen", "drawer", "fab"};
                    for (String flag : flags) {
                        JsonObject bProp = new JsonObject();
                        bProp.addProperty("type", "boolean");
                        nestedProps.add(flag, bProp);
                    }
                }
                prop.add("properties", nestedProps);
            }
        }
        return schema;
    }

    /**
     * The editor managers are one set for the whole app: a call for another project loads that
     * project's managers and saves and closes the previous ones. Calls therefore run one at a
     * time, so two projects can be worked on through the same bridge without the two sets of
     * managers being swapped out from under each other.
     */
    private static final ReentrantLock PROJECT_LOCK = new ReentrantLock(true);

    public static JsonObject execute(String scId, String toolName, JsonObject args) {
        if (args == null) args = new JsonObject();
        if (skipsProjectLock(toolName, args)) {
            return executeForProject(scId, toolName, args);
        }
        PROJECT_LOCK.lock();
        try {
            return executeForProject(scId, toolName, args);
        } finally {
            PROJECT_LOCK.unlock();
        }
    }

    /** Polling a build must not wait behind the lock a running build holds. */
    private static boolean skipsProjectLock(String toolName, JsonObject args) {
        if (!"build".equals(toolName)) return false;
        String action = "status";
        try {
            if (args.has("action") && !args.get("action").isJsonNull()) action = args.get("action").getAsString();
        } catch (Exception ignored) {
        }
        return !"start".equals(action);
    }

    private static JsonObject executeForProject(String scId, String toolName, JsonObject args) {
        String building = McpBuildTools.runningProject();
        if (building != null && scId != null && !scId.isEmpty() && !scId.equals(building)) {
            // A build owns the managers of its project; touching another one mid-build would pull
            // them out from under it.
            JsonObject busy = new JsonObject();
            busy.addProperty("success", false);
            busy.addProperty("error", "A build of project " + building + " is running. Wait for it to finish "
                    + "(build action=status or action=wait) before working on project " + scId + ".");
            busy.addProperty("running_sc_id", building);
            return toolTextResult(GSON.toJson(busy), true);
        }
        try {
            if ("get_action_log".equals(toolName)) {
                List<McpLog.Entry> entries = McpLog.getEntries(scId);
                McpLog.record(scId, toolName, "Read action log", null, true, null);
                return toolTextResult(GSON.toJson(entries), false);
            }

            if ("undo_action".equals(toolName)) {
                String actionId = args.has("action_id") ? args.get("action_id").getAsString() : null;
                String err = McpLog.undo(scId, actionId);
                boolean ok = err == null;
                String msg = ok ? Helper.getResString(R.string.code_action_undone) : err;
                McpLog.record(scId, toolName, msg, null, ok, err);
                DesignActivity.refreshCurrentCanvas(scId);
                return toolTextResult(GSON.toJson(mapOf("success", ok, "result", msg)), !ok);
            }

            if (McpProjectTools.handles(toolName)) {
                McpProjectTools.Result managerResult = McpProjectTools.execute(scId, toolName, args);
                McpLog.record(scId, toolName, managerResult.summary, managerResult.snapshots,
                        !managerResult.isError, managerResult.isError ? managerResult.text : null);
                DesignActivity.refreshCurrentCanvas(scId);
                return toolTextResult(managerResult.text, managerResult.isError);
            }

            // Create orchestrator context for scId
            SkAssistantFragment dummyFrag = new SkAssistantFragment();
            dummyFrag.scId = scId;
            dummyFrag.projectFile = resolveProjectFile(scId, args);
            dummyFrag.initializeSpecialists();

            ToolOrchestrator orchestrator = new ToolOrchestrator(dummyFrag);
            JSONObject jsonArgs = new JSONObject(args.toString());
            String output = orchestrator.dispatchTool(toolName, jsonArgs);

            McpLog.record(scId, toolName, "Executed tool: " + toolName, null, true, null);
            DesignActivity.refreshCurrentCanvas(scId);
            return toolTextResult(output, false);
        } catch (Throwable t) {
            String msg = t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName();
            McpLog.record(scId, toolName, "Error: " + msg, null, false, msg);
            JsonObject errJson = new JsonObject();
            errJson.addProperty("success", false);
            errJson.addProperty("error", msg);
            return toolTextResult(GSON.toJson(errJson), true);
        }
    }

    private static ProjectFileBean resolveProjectFile(String scId, JsonObject args) {
        try {
            if (jC.b(scId) == null || jC.b(scId).b() == null || jC.b(scId).b().isEmpty()) {
                jC.b(scId, false);
                jC.a(scId, false);
                jC.c(scId, false);
            }
            List<ProjectFileBean> activities = jC.b(scId).b();
            List<ProjectFileBean> customViews = jC.b(scId).c();

            String targetName = "";
            if (args != null) {
                if (args.has("xmlName") && !args.get("xmlName").isJsonNull()) targetName = args.get("xmlName").getAsString();
                else if (args.has("javaName") && !args.get("javaName").isJsonNull()) targetName = args.get("javaName").getAsString();
                else if (args.has("name") && !args.get("name").isJsonNull()) targetName = args.get("name").getAsString();
                else if (args.has("xml") && !args.get("xml").isJsonNull()) targetName = args.get("xml").getAsString();
                else if (args.has("file") && !args.get("file").isJsonNull()) targetName = args.get("file").getAsString();
            }

            if (targetName != null && !targetName.trim().isEmpty()) {
                String lower = targetName.trim().toLowerCase();
                if (activities != null) {
                    for (ProjectFileBean pfb : activities) {
                        if (pfb.getXmlName().toLowerCase().contains(lower) || pfb.getJavaName().toLowerCase().contains(lower)) {
                            return pfb;
                        }
                    }
                }
                if (customViews != null) {
                    for (ProjectFileBean pfb : customViews) {
                        if (pfb.getXmlName().toLowerCase().contains(lower) || pfb.getJavaName().toLowerCase().contains(lower)) {
                            return pfb;
                        }
                    }
                }
            }

            if (activities != null && !activities.isEmpty()) {
                return activities.get(0);
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private static JsonObject createMcpToolDef(String name, String description, JsonObject properties) {
        JsonObject tool = new JsonObject();
        tool.addProperty("name", name);
        tool.addProperty("description", description);

        JsonObject schema = new JsonObject();
        schema.addProperty("type", "object");
        schema.add("properties", properties);
        tool.add("inputSchema", schema);
        return tool;
    }

    private static JsonObject toolTextResult(String text, boolean isError) {
        JsonObject res = new JsonObject();
        JsonArray content = new JsonArray();
        JsonObject item = new JsonObject();
        item.addProperty("type", "text");
        item.addProperty("text", text);
        content.add(item);
        res.add("content", content);
        if (isError) {
            res.addProperty("isError", true);
        }
        return res;
    }

    private static JsonObject mapOf(Object... kvs) {
        JsonObject obj = new JsonObject();
        for (int i = 0; i < kvs.length - 1; i += 2) {
            String key = String.valueOf(kvs[i]);
            Object val = kvs[i + 1];
            if (val instanceof Boolean) obj.addProperty(key, (Boolean) val);
            else if (val instanceof Number) obj.addProperty(key, (Number) val);
            else obj.addProperty(key, String.valueOf(val));
        }
        return obj;
    }
}
