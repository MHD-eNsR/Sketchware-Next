package sketchware.plus.ai.mcp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import org.json.JSONObject;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import a.a.a.lC;
import a.a.a.yB;
import sketchware.plus.SketchApplication;
import sketchware.plus.ai.SketchwareManifestAiHelper;
import sketchware.plus.utility.FilePathUtil;
import sketchware.plus.utility.FileUtil;

/**
 * Service sources for the bridge.
 *
 * A Service is not one of the editor's components: the component model holds the objects the block
 * editor can create, and a Service is not one of them. The build already knows about services -
 * {@code ProjectBuilder.compileJavaCode} compiles {@code files/service} beside {@code files/java}
 * and {@code files/broadcast} - so a service is a source file plus one {@code <service>} line in the
 * manifest. This tool writes both, and reports the class name it wrote, so an agent never has to
 * guess how the manifest should spell it: a manifest that names the file
 * ({@code android:name="SolveService.java"}) fails the DEX check after a successful compile.
 */
final class McpServiceTools {

    private static final String NAME_RULE = "[A-Za-z_][A-Za-z0-9_]*";
    private static final String FOREGROUND_TYPE_RULE = "[A-Za-z][A-Za-z0-9_|]*";

    private McpServiceTools() {
    }

    static List<JsonObject> definitions() {
        List<JsonObject> out = new ArrayList<>();

        JsonObject service = McpProjectTools.def("service_manager",
                "Service sources: list, read, create, overwrite or delete a Service class, and register it in "
                        + "AndroidManifest.xml. The build compiles the project's files/service folder, so a service "
                        + "created here and registered with its <service> entry ends up in the APK. create and write "
                        + "register the entry too unless register=false; leaving content empty writes a minimal "
                        + "Service skeleton in the project's package.");
        McpProjectTools.prop(service, "action", "string", "list | read | create | write | delete | register | unregister");
        McpProjectTools.prop(service, "name", "string", "class name, with or without .java, e.g. SolveService");
        McpProjectTools.prop(service, "content", "string", "Java source, for create/write (empty writes a skeleton)");
        McpProjectTools.prop(service, "register", "boolean", "create/write: add the <service> entry (default true)");
        McpProjectTools.prop(service, "exported", "boolean", "register: android:exported (default false)");
        McpProjectTools.prop(service, "foreground_service_type", "string", "register: android:foregroundServiceType, e.g. dataSync or dataSync|location");
        McpProjectTools.require(service, "action");
        out.add(service);

        return out;
    }

    static boolean handles(String name) {
        return "service_manager".equals(name);
    }

    static McpProjectTools.Result execute(String scId, String name, JsonObject args) {
        try {
            if (!"service_manager".equals(name)) return McpProjectTools.fail("Unknown tool: " + name);
            String action = McpProjectTools.str(args, "action", "list");
            switch (action) {
                case "list":
                    return list(scId);
                case "read":
                    return read(scId, args);
                case "create":
                case "write":
                    return write(scId, args);
                case "delete":
                    return delete(scId, args);
                case "register":
                    return register(scId, args);
                case "unregister":
                    return unregister(scId, args);
                default:
                    return McpProjectTools.fail("Unknown action '" + action
                            + "'. Use list, read, create, write, delete, register or unregister.");
            }
        } catch (Throwable t) {
            return McpProjectTools.fail("service_manager failed: "
                    + (t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName()));
        }
    }

    // ------------------------------------------------------------------ actions

    private static McpProjectTools.Result list(String scId) {
        File root = new File(serviceFolder(scId));
        JsonArray files = new JsonArray();
        if (root.isDirectory()) {
            File[] children = root.listFiles();
            if (children != null) {
                String manifest = readManifest(scId);
                for (File child : children) {
                    if (!child.isFile()) continue;
                    String fileName = child.getName();
                    if (!fileName.endsWith(".java") && !fileName.endsWith(".kt")) continue;
                    String className = stripExtension(fileName);
                    JsonObject item = new JsonObject();
                    item.addProperty("name", className);
                    item.addProperty("file", fileName);
                    item.addProperty("bytes", child.length());
                    boolean inManifest = manifest != null
                            && (manifest.contains("\"." + className + "\"") || manifest.contains("\"" + className + "\""));
                    item.addProperty("in_manifest", inManifest);
                    files.add(item);
                }
            }
        }
        JsonObject out = new JsonObject();
        out.addProperty("success", true);
        out.addProperty("count", files.size());
        out.add("services", files);
        return McpProjectTools.ok(out.toString(), "Listed " + files.size() + " service(s)");
    }

    private static McpProjectTools.Result read(String scId, JsonObject args) {
        String className = className(args);
        if (className == null) return missingName();
        File file = new File(serviceFolder(scId), className + ".java");
        if (!file.isFile()) return McpProjectTools.fail("No service " + className + " in this project");
        JsonObject out = new JsonObject();
        out.addProperty("success", true);
        out.addProperty("name", className);
        out.addProperty("content", FileUtil.readFile(file.getAbsolutePath()));
        return McpProjectTools.ok(out.toString(), "Read service " + className);
    }

    private static McpProjectTools.Result write(String scId, JsonObject args) {
        String className = className(args);
        if (className == null) return missingName();
        File root = new File(serviceFolder(scId));
        if (!root.isDirectory() && !root.mkdirs()) {
            return McpProjectTools.fail("Could not create " + root.getAbsolutePath());
        }
        File file = new File(root, className + ".java");
        List<McpLog.FileSnapshot> snaps = new ArrayList<>();
        snaps.add(McpLog.captureSnapshot(file));

        String content = McpProjectTools.str(args, "content", "");
        if (content.trim().isEmpty()) content = skeleton(scId, className);
        FileUtil.writeFile(file.getAbsolutePath(), content);

        boolean shouldRegister = McpProjectTools.bool(args, "register", true);
        JsonObject out = new JsonObject();
        out.addProperty("success", true);
        out.addProperty("name", className);
        out.addProperty("file", file.getAbsolutePath());
        out.addProperty("bytes", file.length());
        out.addProperty("class_name", "." + className);
        if (shouldRegister) {
            McpProjectTools.Result registered = register(scId, args);
            JsonObject registeredJson = com.google.gson.JsonParser.parseString(registered.text).getAsJsonObject();
            out.addProperty("registered", !registered.isError);
            if (!registered.isError) {
                out.add("manifest", registeredJson);
            } else {
                out.addProperty("register_error", registeredJson.has("error")
                        ? registeredJson.get("error").getAsString() : registered.text);
            }
        }
        return McpProjectTools.ok(out.toString(), "Wrote service " + className
                + (shouldRegister && out.get("registered").getAsBoolean() ? " and registered it" : ""), snaps);
    }

    private static McpProjectTools.Result delete(String scId, JsonObject args) {
        String className = className(args);
        if (className == null) return missingName();
        File file = new File(serviceFolder(scId), className + ".java");
        if (!file.isFile()) return McpProjectTools.fail("No service " + className + " in this project");
        List<McpLog.FileSnapshot> snaps = new ArrayList<>();
        snaps.add(McpLog.captureSnapshot(file));
        FileUtil.deleteFile(file.getAbsolutePath());
        JsonObject out = new JsonObject();
        out.addProperty("success", true);
        out.addProperty("name", className);
        out.addProperty("deleted", true);
        out.addProperty("note", "The <service> entry was left in the manifest; call action=unregister to remove it.");
        return McpProjectTools.ok(out.toString(), "Deleted service " + className, snaps);
    }

    private static McpProjectTools.Result register(String scId, JsonObject args) {
        String className = className(args);
        if (className == null) return missingName();

        boolean exported = McpProjectTools.bool(args, "exported", false);
        String foregroundType = McpProjectTools.str(args, "foreground_service_type", "").trim();
        if (!foregroundType.isEmpty() && !foregroundType.matches(FOREGROUND_TYPE_RULE)) {
            return McpProjectTools.fail("'" + foregroundType + "' is not a foreground service type. Use a value such as "
                    + "dataSync, location, camera, microphone, or several joined with |.");
        }

        String tag = "<service android:name=\"." + className + "\""
                + " android:exported=\"" + exported + "\""
                + (foregroundType.isEmpty() ? "" : " android:foregroundServiceType=\"" + foregroundType + "\"")
                + " />";

        JSONObject result = SketchwareManifestAiHelper.addComponentTag(
                SketchApplication.getContext(), scId, tag, null, null);
        String status = result.optString("status", "");
        String message = result.optString("message", "");
        if (!"success".equals(status)) {
            return McpProjectTools.fail("Manifest edit rejected: " + message);
        }

        List<McpLog.FileSnapshot> snaps = new ArrayList<>();
        snaps.add(McpLog.captureSnapshot(new File(
                FileUtil.getExternalStorageDir() + "/.sketchware/data/" + scId
                        + "/Injection/androidmanifest/direct-edits.json")));

        JsonObject out = new JsonObject();
        out.addProperty("success", true);
        out.addProperty("name", className);
        out.addProperty("class_name", "." + className);
        out.addProperty("tag", tag);
        out.addProperty("message", message);
        return McpProjectTools.ok(out.toString(), "Registered service " + className + " in AndroidManifest.xml", snaps);
    }

    private static McpProjectTools.Result unregister(String scId, JsonObject args) {
        String className = className(args);
        if (className == null) return missingName();
        String manifest = readManifest(scId);
        if (manifest == null) return McpProjectTools.fail("Could not read AndroidManifest.xml");

        Pattern tagPattern = Pattern.compile("<service\\b[^>]*android:name\\s*=\\s*\"(?:[^\"]*\\.)?" + Pattern.quote(className)
                + "\"[^>]*?(?:/>|>.*?</service>)", Pattern.DOTALL);
        Matcher matcher = tagPattern.matcher(manifest);
        if (!matcher.find()) return McpProjectTools.fail("No <service> entry for " + className + " in AndroidManifest.xml");

        String cleaned = matcher.replaceAll("");
        JSONObject result = SketchwareManifestAiHelper.applyDirectXmlEdit(
                SketchApplication.getContext(), scId, cleaned, null);
        String status = result.optString("status", "");
        if (!"success".equals(status)) {
            return McpProjectTools.fail("Manifest edit rejected: " + result.optString("message", ""));
        }

        List<McpLog.FileSnapshot> snaps = new ArrayList<>();
        snaps.add(McpLog.captureSnapshot(new File(
                FileUtil.getExternalStorageDir() + "/.sketchware/data/" + scId
                        + "/Injection/androidmanifest/direct-edits.json")));

        JsonObject out = new JsonObject();
        out.addProperty("success", true);
        out.addProperty("name", className);
        out.addProperty("unregistered", true);
        return McpProjectTools.ok(out.toString(), "Removed the <service> entry for " + className, snaps);
    }

    // ------------------------------------------------------------------ helpers

    private static String serviceFolder(String scId) {
        return new FilePathUtil().getPathService(scId);
    }

    /** The class name an agent asked for, without a file extension and without dots. */
    private static String className(JsonObject args) {
        String raw = McpProjectTools.str(args, "name", "").trim();
        if (raw.isEmpty()) return null;
        String value = stripExtension(raw);
        if (value.startsWith(".")) value = value.substring(1);
        int lastDot = value.lastIndexOf('.');
        if (lastDot >= 0) value = value.substring(lastDot + 1);
        if (!value.matches(NAME_RULE)) return null;
        return value;
    }

    private static String stripExtension(String name) {
        if (name.endsWith(".java")) return name.substring(0, name.length() - 5);
        if (name.endsWith(".kt")) return name.substring(0, name.length() - 3);
        return name;
    }

    private static McpProjectTools.Result missingName() {
        return McpProjectTools.fail("Missing 'name'. Pass the class name, for example SolveService.");
    }

    private static String readManifest(String scId) {
        try {
            return SketchwareManifestAiHelper.read(SketchApplication.getContext(), scId, null);
        } catch (Throwable t) {
            return null;
        }
    }

    /** A Service that compiles in the project's own package and starts again if the system kills it. */
    private static String skeleton(String scId, String className) {
        String packageName = "";
        try {
            HashMap<String, Object> metadata = lC.b(scId);
            if (metadata != null) packageName = yB.c(metadata, "my_sc_pkg_name");
        } catch (Throwable ignored) {
        }
        StringBuilder source = new StringBuilder();
        if (!packageName.isEmpty()) {
            source.append("package ").append(packageName).append(";\n\n");
        }
        source.append("import android.app.Service;\n")
                .append("import android.content.Intent;\n")
                .append("import android.os.IBinder;\n\n")
                .append("public class ").append(className).append(" extends Service {\n\n")
                .append("    @Override\n")
                .append("    public IBinder onBind(Intent intent) {\n")
                .append("        return null;\n")
                .append("    }\n\n")
                .append("    @Override\n")
                .append("    public int onStartCommand(Intent intent, int flags, int startId) {\n")
                .append("        return START_STICKY;\n")
                .append("    }\n")
                .append("}\n");
        return source.toString();
    }
}
