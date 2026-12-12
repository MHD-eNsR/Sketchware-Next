package sketchware.plus.ai.mcp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import a.a.a.jC;
import a.a.a.lC;
import mod.jbk.diagnostic.CompileErrorSaver;
import sketchware.plus.git.JGitEngine;
import sketchware.plus.git.SketchwareGitSync;
import sketchware.plus.utility.BuildStatsManager;
import sketchware.plus.utility.FilePathUtil;
import sketchware.plus.utility.FileResConfig;
import sketchware.plus.utility.FileUtil;

/**
 * Read-only tools that answer "what does the project look like right now": the metadata the
 * project screen shows, the file structure the managers list, the permission and import lists,
 * the last build and compile state, and the Git workspace state the Git screen shows.
 */
final class McpProjectStatusTools {

    private McpProjectStatusTools() {
    }

    static List<JsonObject> definitions() {
        List<JsonObject> out = new ArrayList<>();

        JsonObject overview = McpProjectTools.def("project_overview",
                "Project overview: read the whole project's state in one call - metadata (name, package, version, "
                        + "SDK levels), activities and custom views, Java/Kotlin, resource, asset and permission counts, "
                        + "the last build result with its timings, whether a compile log exists, and the Git state.");
        McpProjectTools.prop(overview, "include_files", "boolean", "also list every Java, resource and asset file path (default false)");
        out.add(overview);

        JsonObject git = McpProjectTools.def("git_info",
                "Git screen state: whether the project has a Git repository, the changed files with their status, "
                        + "and the recent commit history.");
        McpProjectTools.prop(git, "action", "string", "status | log | all (default all)");
        McpProjectTools.prop(git, "limit", "integer", "how many commits to return for log (default 20)");
        out.add(git);

        return out;
    }

    static boolean handles(String name) {
        return "project_overview".equals(name) || "git_info".equals(name);
    }

    static McpProjectTools.Result execute(String scId, String name, JsonObject args) {
        try {
            if ("project_overview".equals(name)) return overview(scId, args);
            if ("git_info".equals(name)) return gitInfo(scId, args);
            return McpProjectTools.fail("Unknown tool: " + name);
        } catch (Throwable t) {
            return McpProjectTools.fail(name + " failed: " + (t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName()));
        }
    }

    // ------------------------------------------------------------------ project overview

    private static McpProjectTools.Result overview(String scId, JsonObject args) {
        McpProjectTools.ensureProject(scId);
        boolean includeFiles = McpProjectTools.bool(args, "include_files", false);

        JsonObject out = new JsonObject();
        out.addProperty("success", true);
        out.addProperty("sc_id", scId);

        // Metadata, exactly as the project stores it.
        JsonObject metadata = new JsonObject();
        HashMap<String, Object> projectInfo = lC.b(scId);
        if (projectInfo != null) {
            for (Map.Entry<String, Object> entry : projectInfo.entrySet()) {
                Object value = entry.getValue();
                if (value == null) continue;
                metadata.addProperty(entry.getKey(), String.valueOf(value));
            }
        }
        out.add("metadata", metadata);

        // Structure the View Manager and file managers show.
        JsonArray activities = new JsonArray();
        JsonArray customViews = new JsonArray();
        try {
            if (jC.b(scId) != null && jC.b(scId).b() != null) {
                for (var bean : jC.b(scId).b()) {
                    JsonObject item = new JsonObject();
                    item.addProperty("java", bean.getJavaName());
                    item.addProperty("xml", bean.getXmlName());
                    activities.add(item);
                }
            }
            if (jC.b(scId) != null && jC.b(scId).c() != null) {
                for (var bean : jC.b(scId).c()) {
                    JsonObject item = new JsonObject();
                    item.addProperty("java", bean.getJavaName());
                    item.addProperty("xml", bean.getXmlName());
                    customViews.add(item);
                }
            }
        } catch (Throwable ignored) {
        }
        out.add("activities", activities);
        out.add("custom_views", customViews);

        FileResConfig fileResConfig = new FileResConfig(scId);
        JsonArray javaFiles = toArray(fileResConfig.getJavaFile());
        JsonArray assets = toArray(fileResConfig.getAssetsFile());
        JsonArray resources = toArray(fileResConfig.getResourceFile(new FilePathUtil().getPathResource(scId)));
        JsonArray permissions = toArray(fileResConfig.getPermissionList());
        JsonArray imports = toArray(fileResConfig.getImportList());

        JsonObject structure = new JsonObject();
        structure.addProperty("activities", activities.size());
        structure.addProperty("custom_views", customViews.size());
        structure.addProperty("java_files", javaFiles.size());
        structure.addProperty("resources", resources.size());
        structure.addProperty("assets", assets.size());
        structure.addProperty("permissions", permissions.size());
        out.add("structure", structure);

        out.add("permissions", permissions);
        out.add("imports", imports);
        if (includeFiles) {
            out.add("java_file_list", javaFiles);
            out.add("resource_file_list", resources);
            out.add("asset_file_list", assets);
        }

        // Build and compile state.
        JsonObject build = new JsonObject();
        build.addProperty("last_result", BuildStatsManager.getLastBuildResult());
        build.addProperty("last_total_time_ms", BuildStatsManager.getLastBuildTotalTime());
        build.addProperty("peak_memory_mb", BuildStatsManager.getPeakMemoryMB());
        String logPath = FilePathUtil.getLastCompileLogPath(scId);
        File logFile = new File(logPath);
        build.addProperty("compile_log_exists", logFile.exists());
        build.addProperty("compile_log_size_bytes", logFile.exists() ? logFile.length() : 0);
        build.addProperty("compile_log_modified_at", logFile.exists() ? logFile.lastModified() : 0);
        build.addProperty("compile_log_path", logPath);
        String logText = new CompileErrorSaver(scId).getLogsFromFile();
        build.addProperty("has_compile_errors", logText != null && !logText.isEmpty());
        out.add("build", build);

        // Git state, as the Git screen reports it.
        JsonObject git = new JsonObject();
        File repoDir = SketchwareGitSync.getGitRepoDir(scId);
        boolean isRepo = JGitEngine.isGitRepository(repoDir);
        git.addProperty("initialized", isRepo);
        git.addProperty("repo_dir", repoDir.getAbsolutePath());
        if (isRepo) {
            try {
                git.addProperty("changed_files", JGitEngine.getStatus(repoDir).size());
            } catch (Throwable ignored) {
            }
        }
        out.add("git", git);

        return McpProjectTools.ok(out.toString(), "Read the project overview");
    }

    private static JsonArray toArray(List<String> values) {
        JsonArray array = new JsonArray();
        if (values != null) {
            for (String value : values) {
                if (value != null) array.add(value);
            }
        }
        return array;
    }

    // ------------------------------------------------------------------ git

    private static McpProjectTools.Result gitInfo(String scId, JsonObject args) {
        McpProjectTools.ensureProject(scId);
        String action = McpProjectTools.str(args, "action", "all");
        int limit = McpProjectTools.num(args, "limit", 20);
        if (limit <= 0) limit = 20;

        File repoDir = SketchwareGitSync.getGitRepoDir(scId);
        JsonObject out = new JsonObject();
        out.addProperty("success", true);
        out.addProperty("initialized", JGitEngine.isGitRepository(repoDir));
        out.addProperty("repo_dir", repoDir.getAbsolutePath());

        if (!JGitEngine.isGitRepository(repoDir)) {
            out.addProperty("message", "Git is not initialized for this project. Open the Git screen to initialize it.");
            return McpProjectTools.ok(out.toString(), "Git is not initialized");
        }

        if ("status".equals(action) || "all".equals(action)) {
            JsonArray changed = new JsonArray();
            try {
                for (JGitEngine.GitFileStatus status : JGitEngine.getStatus(repoDir)) {
                    JsonObject item = new JsonObject();
                    item.addProperty("path", status.path);
                    item.addProperty("status", status.statusType);
                    changed.add(item);
                }
            } catch (Throwable t) {
                out.addProperty("status_error", t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName());
            }
            out.add("changed_files", changed);
            out.addProperty("changed_count", changed.size());
        }

        if ("log".equals(action) || "all".equals(action)) {
            JsonArray commits = new JsonArray();
            try {
                for (JGitEngine.CommitInfo commit : JGitEngine.getCommitHistory(repoDir, limit)) {
                    JsonObject item = new JsonObject();
                    item.addProperty("hash", commit.hash);
                    item.addProperty("short_message", commit.shortMessage);
                    item.addProperty("author", commit.authorName);
                    item.addProperty("time_seconds", commit.commitTimeSec);
                    commits.add(item);
                }
            } catch (Throwable t) {
                out.addProperty("log_error", t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName());
            }
            out.add("commits", commits);
        }

        return McpProjectTools.ok(out.toString(), "Read the Git state");
    }
}
