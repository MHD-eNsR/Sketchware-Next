package sketchware.plus.ai.mcp;

import com.besome.sketch.beans.BlockBean;
import com.besome.sketch.beans.ProjectFileBean;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import a.a.a.hC;
import a.a.a.jC;
import a.a.a.yq;
import mod.hey.studios.project.custom_blocks.CustomBlocksManager;
import sketchware.plus.SketchApplication;
import sketchware.plus.logcat.LogcatCollector;
import sketchware.plus.utility.FileResConfig;
import sketchware.plus.utility.FileUtil;

/**
 * Remaining manager tools: View Manager, Show Source Code, See Custom Blocks and the
 * Logcat Reader's exported logs.
 */
final class McpMiscTools {

    private McpMiscTools() {
    }

    static List<JsonObject> definitions() {
        List<JsonObject> out = new ArrayList<>();

        JsonObject view = McpProjectTools.def("view_manager",
                "View Manager: list the project's activities and custom views, create a custom view, or delete one. "
                        + "Saves through the same file manager the View Manager screen uses.");
        McpProjectTools.prop(view, "action", "string", "list | create | delete");
        McpProjectTools.prop(view, "name", "string", "custom view name, e.g. MyCard");
        McpProjectTools.require(view, "action");
        out.add(view);

        JsonObject source = McpProjectTools.def("show_source_code",
                "Show Source Code: generate the full Java or XML source of one project file, exactly as the source viewer does.");
        McpProjectTools.prop(source, "name", "string", "file name, e.g. MainActivity.java or main.xml");
        McpProjectTools.require(source, "name");
        out.add(source);

        JsonObject blocks = McpProjectTools.def("custom_blocks",
                "See Custom Blocks: list the custom blocks used in this project and read one block's Java code or spec.");
        McpProjectTools.prop(blocks, "action", "string", "list | get");
        McpProjectTools.prop(blocks, "name", "string", "block opCode, for get");
        McpProjectTools.require(blocks, "action");
        out.add(blocks);

        JsonObject logcat = McpProjectTools.def("logcat_reader",
                "Logcat Reader: read the debug logs a running project broadcasts to the app. live_fetch returns "
                        + "only the lines newer than a cursor, so an agent can watch a run without opening the "
                        + "Logcat Reader screen; list and read cover the log files the screen exported.");
        McpProjectTools.prop(logcat, "action", "string", "live_status | live_fetch | live_clear | list | read");
        McpProjectTools.prop(logcat, "since", "integer", "live_fetch: return only entries with a sequence number greater than this (0 for everything buffered)");
        McpProjectTools.prop(logcat, "limit", "integer", "live_fetch: maximum entries to return, newest kept (default 200)");
        McpProjectTools.prop(logcat, "level", "string", "live_fetch: minimum level, V | D | I | W | E | A");
        McpProjectTools.prop(logcat, "tag", "string", "live_fetch: only entries whose tag contains this text");
        McpProjectTools.prop(logcat, "package", "string", "live_fetch: only entries from this package name");
        McpProjectTools.prop(logcat, "grep", "string", "live_fetch: only entries whose message contains this text");
        McpProjectTools.prop(logcat, "file", "string", "exported log file name, for read");
        McpProjectTools.require(logcat, "action");
        out.add(logcat);

        return out;
    }

    static boolean handles(String name) {
        switch (name) {
            case "view_manager":
            case "show_source_code":
            case "custom_blocks":
            case "logcat_reader":
                return true;
            default:
                return false;
        }
    }

    static McpProjectTools.Result execute(String scId, String name, JsonObject args) {
        try {
            switch (name) {
                case "view_manager":
                    return viewManager(scId, args);
                case "show_source_code":
                    return showSourceCode(scId, args);
                case "custom_blocks":
                    return customBlocks(scId, args);
                case "logcat_reader":
                    return logcat(scId, args);
                default:
                    return McpProjectTools.fail("Unknown tool: " + name);
            }
        } catch (Throwable t) {
            return McpProjectTools.fail(name + " failed: " + (t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName()));
        }
    }

    // ------------------------------------------------------------------ view manager

    private static McpProjectTools.Result viewManager(String scId, JsonObject args) {
        String action = McpProjectTools.str(args, "action", "list");
        McpProjectTools.ensureProject(scId);
        hC fileManager = jC.b(scId);

        if ("list".equals(action)) {
            JsonArray activities = new JsonArray();
            JsonArray customViews = new JsonArray();
            if (fileManager.b() != null) {
                for (ProjectFileBean bean : fileManager.b()) {
                    JsonObject o = new JsonObject();
                    o.addProperty("java", bean.getJavaName());
                    o.addProperty("xml", bean.getXmlName());
                    activities.add(o);
                }
            }
            if (fileManager.c() != null) {
                for (ProjectFileBean bean : fileManager.c()) {
                    JsonObject o = new JsonObject();
                    o.addProperty("xml", bean.getXmlName());
                    o.addProperty("java", bean.getJavaName());
                    customViews.add(o);
                }
            }
            JsonObject out = new JsonObject();
            out.add("activities", activities);
            out.add("custom_views", customViews);
            return McpProjectTools.ok(out.toString(), "Listed project files");
        }

        String name = McpProjectTools.str(args, "name", "");
        if (name.isEmpty()) return McpProjectTools.fail("Missing 'name'");
        if (name.endsWith(".xml")) name = name.substring(0, name.length() - 4);
        if (!name.matches("^[a-zA-Z][a-zA-Z0-9_]*$")) {
            return McpProjectTools.fail("Invalid name '" + name + "'. Use letters, digits and underscores, starting with a letter.");
        }

        if ("create".equals(action)) {
            if (fileManager.c() != null) {
                for (ProjectFileBean bean : fileManager.c()) {
                    if (bean.getXmlName().equalsIgnoreCase(name + ".xml") || bean.getJavaName().equalsIgnoreCase(name + ".java")) {
                        return McpProjectTools.fail("A file named '" + name + "' already exists");
                    }
                }
            }
            List<McpLog.FileSnapshot> snaps = new ArrayList<>();
            snaps.add(McpLog.captureSnapshot(new File(McpProjectTools.dataDir(scId) + "/project_file")));
            ProjectFileBean bean = new ProjectFileBean(ProjectFileBean.PROJECT_FILE_TYPE_CUSTOM_VIEW, name);
            if (fileManager.d == null) fileManager.d = new ArrayList<>();
            fileManager.d.add(bean);
            fileManager.j();
            fileManager.l();
            jC.a(scId).a(fileManager);
            jC.a(scId).k();
            JsonObject out = new JsonObject();
            out.addProperty("xml", bean.getXmlName());
            out.addProperty("java", bean.getJavaName());
            return McpProjectTools.ok(out.toString(), "Created custom view " + name, snaps);
        }

        if ("delete".equals(action)) {
            ProjectFileBean target = null;
            if (fileManager.d != null) {
                for (ProjectFileBean bean : fileManager.d) {
                    if (bean.getXmlName().equalsIgnoreCase(name + ".xml")) {
                        target = bean;
                        break;
                    }
                }
            }
            if (target == null) return McpProjectTools.fail("No custom view named '" + name + "'");
            List<McpLog.FileSnapshot> snaps = new ArrayList<>();
            snaps.add(McpLog.captureSnapshot(new File(McpProjectTools.dataDir(scId) + "/project_file")));
            fileManager.d.remove(target);
            fileManager.j();
            fileManager.l();
            jC.a(scId).a(fileManager);
            jC.a(scId).k();
            return McpProjectTools.ok("{\"deleted\":\"" + name + "\"}", "Deleted custom view " + name, snaps);
        }

        return McpProjectTools.fail("Unknown action '" + action + "'");
    }

    // ------------------------------------------------------------------ show source code

    private static McpProjectTools.Result showSourceCode(String scId, JsonObject args) {
        String name = McpProjectTools.str(args, "name", "");
        if (name.isEmpty()) return McpProjectTools.fail("Missing 'name'");
        McpProjectTools.ensureProject(scId);
        String source = new yq(SketchApplication.getContext(), scId)
                .getFileSrc(name, jC.b(scId), jC.a(scId), jC.c(scId));
        if (source == null) return McpProjectTools.fail("Could not generate source for " + name);
        JsonObject out = new JsonObject();
        out.addProperty("name", name);
        out.addProperty("content", source);
        return McpProjectTools.ok(out.toString(), "Generated source for " + name);
    }

    // ------------------------------------------------------------------ custom blocks

    private static McpProjectTools.Result customBlocks(String scId, JsonObject args) {
        String action = McpProjectTools.str(args, "action", "list");
        McpProjectTools.ensureProject(scId);
        CustomBlocksManager manager = new CustomBlocksManager(SketchApplication.getContext(), scId);
        ArrayList<BlockBean> used = manager.getUsedBlocks();

        if ("list".equals(action)) {
            JsonArray arr = new JsonArray();
            for (BlockBean bean : used) {
                JsonObject o = new JsonObject();
                o.addProperty("opCode", bean.opCode);
                o.addProperty("type", bean.type);
                o.addProperty("defined", manager.contains(bean.opCode));
                arr.add(o);
            }
            JsonObject out = new JsonObject();
            out.add("blocks", arr);
            return McpProjectTools.ok(out.toString(), "Listed " + used.size() + " custom blocks");
        }

        if ("get".equals(action)) {
            String name = McpProjectTools.str(args, "name", "");
            if (name.isEmpty()) return McpProjectTools.fail("Missing 'name'");
            JsonObject out = new JsonObject();
            out.addProperty("opCode", name);
            out.addProperty("defined", manager.contains(name));
            out.addProperty("code", manager.getCustomBlockCode(name));
            out.addProperty("spec", manager.getCustomBlockSpec2(name));
            return McpProjectTools.ok(out.toString(), "Read custom block " + name);
        }

        return McpProjectTools.fail("Unknown action '" + action + "'");
    }

    // ------------------------------------------------------------------ logcat reader

    private static McpProjectTools.Result logcat(String scId, JsonObject args) {
        String action = McpProjectTools.str(args, "action", "list");

        if ("live_status".equals(action) || "live_fetch".equals(action) || "live_clear".equals(action)) {
            return liveLogcat(action, args);
        }

        String packageName = new FileResConfig(scId).getPackageNameProject();
        if (packageName == null || packageName.isEmpty()) {
            return McpProjectTools.fail("This project has no package name yet");
        }
        String dir = FileUtil.getExternalStorageDir() + "/.sketchware/logcat/" + packageName;

        if ("list".equals(action)) {
            JsonArray arr = new JsonArray();
            if (FileUtil.isExistFile(dir)) {
                ArrayList<String> entries = new ArrayList<>();
                FileUtil.listDir(dir, entries);
                for (String path : entries) {
                    if (new File(path).isFile()) arr.add(new File(path).getName());
                }
            }
            JsonObject out = new JsonObject();
            out.addProperty("package", packageName);
            out.add("files", arr);
            return McpProjectTools.ok(out.toString(), "Listed exported logs");
        }

        if ("read".equals(action)) {
            String file = McpProjectTools.str(args, "file", "");
            if (file.isEmpty()) return McpProjectTools.fail("Missing 'file'");
            String path = McpFileTools.inside(dir, file);
            if (!FileUtil.isExistFile(path)) return McpProjectTools.fail("Log file not found: " + file);
            JsonObject out = new JsonObject();
            out.addProperty("file", file);
            out.addProperty("content", FileUtil.readFile(path));
            return McpProjectTools.ok(out.toString(), "Read log " + file);
        }

        return McpProjectTools.fail("Unknown action '" + action + "'");
    }

    // ------------------------------------------------------------------ live logcat (collector)

    private static McpProjectTools.Result liveLogcat(String action, JsonObject args) {
        LogcatCollector collector = LogcatCollector.get();

        if ("live_clear".equals(action)) {
            collector.clear();
            JsonObject out = new JsonObject();
            out.addProperty("success", true);
            out.addProperty("cleared", true);
            out.addProperty("next_cursor", collector.newestSeq());
            return McpProjectTools.ok(out.toString(), "Cleared the live log buffer");
        }

        if ("live_status".equals(action)) {
            JsonObject out = new JsonObject();
            out.addProperty("success", true);
            out.addProperty("collecting", collector.isCollecting());
            out.addProperty("buffered_entries", collector.size());
            out.addProperty("buffer_limit", LogcatCollector.MAX_ENTRIES);
            out.addProperty("oldest_seq", collector.oldestSeq());
            out.addProperty("next_cursor", collector.newestSeq());
            out.addProperty("dropped_entries", collector.droppedCount());
            return McpProjectTools.ok(out.toString(), "Read the live log status");
        }

        long since = (long) McpProjectTools.num(args, "since", 0);
        int limit = McpProjectTools.num(args, "limit", 200);
        if (limit <= 0) limit = 200;
        String level = McpProjectTools.str(args, "level", "");
        String tag = McpProjectTools.str(args, "tag", "");
        String pkg = McpProjectTools.str(args, "package", "");
        String grep = McpProjectTools.str(args, "grep", "");

        LogcatCollector.Snapshot snapshot = collector.fetch(since, limit, level, tag, pkg, grep);
        JsonArray entries = new JsonArray();
        for (LogcatCollector.Entry entry : snapshot.entries) {
            JsonObject item = new JsonObject();
            item.addProperty("seq", entry.seq);
            item.addProperty("time_ms", entry.timeMs);
            if (entry.packageName != null) item.addProperty("package", entry.packageName);
            item.addProperty("level", entry.level);
            item.addProperty("tag", entry.tag);
            item.addProperty("message", entry.message);
            item.addProperty("date", entry.date);
            entries.add(item);
        }

        JsonObject out = new JsonObject();
        out.addProperty("success", true);
        out.addProperty("collecting", collector.isCollecting());
        out.addProperty("count", entries.size());
        out.addProperty("next_cursor", snapshot.nextSeq);
        out.addProperty("dropped_entries", snapshot.dropped);
        out.add("entries", entries);
        return McpProjectTools.ok(out.toString(), "Read " + entries.size() + " live log entries");
    }
}
