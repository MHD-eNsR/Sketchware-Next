package sketchware.plus.ai.mcp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import a.a.a.yq;
import mod.jbk.diagnostic.CompileErrorSaver;
import sketchware.plus.SketchApplication;
import sketchware.plus.build.ProjectBuildPipeline;
import sketchware.plus.utility.BuildStatsManager;
import sketchware.plus.utility.FilePathUtil;
import sketchware.plus.utility.FileUtil;

/**
 * Compile log and build tools.
 *
 * {@code compile_log} reads the same file the Design screen's "Show last compile error" opens
 * ({@code .sketchware/data/<sc_id>/compile_log}, through {@link CompileErrorSaver}) and the same
 * build result the build stats screen shows ({@link BuildStatsManager}).
 *
 * {@code build} runs {@link ProjectBuildPipeline}, the pipeline the Design screen's Run button
 * runs inside {@code BuildService}, so a headless build produces exactly the same steps, stats and
 * compile log.
 */
final class McpBuildTools {

    private static final int DEFAULT_MAX_CHARS = 20000;
    private static final Pattern ERROR_LINE =
            Pattern.compile("^(.*?):(\\d+):\\s*(error|warning|note):\\s*(.*)$");
    private static final Pattern BARE_ERROR =
            Pattern.compile("^(?:.*?error:\\s*)?(error:.*)$");

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "mcp-build");
        thread.setDaemon(true);
        return thread;
    });

    private static final Object LOCK = new Object();
    private static volatile boolean running;
    private static volatile boolean cancelRequested;
    private static volatile String runningScId;
    private static volatile String currentStep = "";
    private static volatile int currentStepNumber;
    private static volatile long startedAt;
    private static volatile long finishedAt;
    private static volatile ProjectBuildPipeline.Outcome lastOutcome;
    private static volatile String lastError;

    private McpBuildTools() {
    }

    /** The project whose build is running, or null when no build is. */
    static String runningProject() {
        return running ? runningScId : null;
    }

    static List<JsonObject> definitions() {
        List<JsonObject> out = new ArrayList<>();

        JsonObject log = McpProjectTools.def("compile_log",
                "Compile log: read the last compile/build result and the full compiler output the Design screen's "
                        + "'Show last compile error' shows, including exit status, the failing phase, parsed "
                        + "errors/warnings and the build timings. Actions: read | errors | stats | clear.");
        McpProjectTools.prop(log, "action", "string", "read | errors | stats | clear");
        McpProjectTools.prop(log, "full", "boolean", "read: return the whole log instead of the last 20000 characters");
        McpProjectTools.prop(log, "max_chars", "integer", "read: how many characters to return when full is false (default 20000)");
        McpProjectTools.require(log, "action");
        out.add(log);

        JsonObject build = McpProjectTools.def("build",
                "Build: run the same build the Design screen's Run button runs (compile, dex, sign) without opening "
                        + "the screen, then read its status, its compile log and any errors. Actions: start | status | wait | cancel.");
        McpProjectTools.prop(build, "action", "string", "start | status | wait | cancel");
        McpProjectTools.prop(build, "timeout_seconds", "integer", "wait: how long to wait for the build to finish (default 120, max 600)");
        McpProjectTools.require(build, "action");
        out.add(build);

        return out;
    }

    static boolean handles(String name) {
        return "compile_log".equals(name) || "build".equals(name);
    }

    static McpProjectTools.Result execute(String scId, String name, JsonObject args) {
        try {
            if ("compile_log".equals(name)) return compileLog(scId, args);
            if ("build".equals(name)) return build(scId, args);
            return McpProjectTools.fail("Unknown tool: " + name);
        } catch (Throwable t) {
            return McpProjectTools.fail(name + " failed: " + (t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName()));
        }
    }

    // ------------------------------------------------------------------ compile log

    private static McpProjectTools.Result compileLog(String scId, JsonObject args) {
        McpProjectTools.ensureProject(scId);
        String action = McpProjectTools.str(args, "action", "read");
        CompileErrorSaver saver = new CompileErrorSaver(scId);

        switch (action) {
            case "clear": {
                boolean existed = saver.logFileExists();
                saver.deleteSavedLogs();
                JsonObject out = new JsonObject();
                out.addProperty("success", true);
                out.addProperty("cleared", existed);
                out.addProperty("message", existed ? "Compile log cleared" : "There was no compile log to clear");
                return McpProjectTools.ok(out.toString(), existed ? "Cleared the compile log" : "No compile log to clear");
            }
            case "stats":
                return McpProjectTools.ok(buildStatsJson(scId).toString(), "Read build stats");
            case "errors": {
                String text = saver.getLogsFromFile();
                JsonObject out = baseLogJson(scId, saver, text);
                out.add("errors", parseErrors(text));
                return McpProjectTools.ok(out.toString(), "Read compile errors");
            }
            case "read":
            default: {
                String text = saver.getLogsFromFile();
                boolean full = McpProjectTools.bool(args, "full", false);
                int maxChars = McpProjectTools.num(args, "max_chars", DEFAULT_MAX_CHARS);
                if (maxChars <= 0) maxChars = DEFAULT_MAX_CHARS;

                JsonObject out = baseLogJson(scId, saver, text);
                if (text == null || text.isEmpty()) {
                    out.addProperty("log", "");
                    out.addProperty("truncated", false);
                    out.add("errors", new JsonArray());
                    return McpProjectTools.ok(out.toString(), "No compile log saved for this project");
                }

                if (!full && text.length() > maxChars) {
                    out.addProperty("log", text.substring(text.length() - maxChars));
                    out.addProperty("truncated", true);
                    out.addProperty("returned_chars", maxChars);
                    out.addProperty("note", "Showing the last " + maxChars + " characters. Pass full=true for the whole log.");
                } else {
                    out.addProperty("log", text);
                    out.addProperty("truncated", false);
                    out.addProperty("returned_chars", text.length());
                }
                out.add("errors", parseErrors(text));
                return McpProjectTools.ok(out.toString(), "Read the compile log");
            }
        }
    }

    private static JsonObject baseLogJson(String scId, CompileErrorSaver saver, String text) {
        JsonObject out = new JsonObject();
        out.addProperty("success", true);
        out.addProperty("has_log", saver.logFileExists());

        String path = FilePathUtil.getLastCompileLogPath(scId);
        File file = new File(path);
        out.addProperty("path", path);
        out.addProperty("size_bytes", file.exists() ? file.length() : 0);
        out.addProperty("modified_at", file.exists() ? file.lastModified() : 0);
        out.addProperty("total_chars", text != null ? text.length() : 0);
        out.addProperty("total_lines", text != null && !text.isEmpty() ? text.split("\n", -1).length : 0);

        out.addProperty("result", BuildStatsManager.getLastBuildResult());
        out.addProperty("last_build_running", running);
        if (running) {
            out.addProperty("running_sc_id", runningScId);
            out.addProperty("current_step", currentStep);
            out.addProperty("current_step_number", currentStepNumber);
        }
        return out;
    }

    private static JsonObject buildStatsJson(String scId) {
        JsonObject out = new JsonObject();
        out.addProperty("success", true);
        out.addProperty("result", BuildStatsManager.getLastBuildResult());
        out.addProperty("total_time_ms", BuildStatsManager.getLastBuildTotalTime());
        out.addProperty("peak_memory_mb", BuildStatsManager.getPeakMemoryMB());
        JsonObject stats = new JsonObject();
        Map<String, Long> recorded = BuildStatsManager.getLastBuildStats();
        if (recorded != null) {
            for (Map.Entry<String, Long> entry : recorded.entrySet()) {
                stats.addProperty(entry.getKey(), entry.getValue());
            }
        }
        out.add("phases_ms", stats);
        out.addProperty("compile_log_path", FilePathUtil.getLastCompileLogPath(scId));
        out.addProperty("running", running);
        if (running) {
            out.addProperty("current_step", currentStep);
            out.addProperty("current_step_number", currentStepNumber);
            out.addProperty("elapsed_ms", System.currentTimeMillis() - startedAt);
        }
        return out;
    }

    private static JsonArray parseErrors(String text) {
        JsonArray errors = new JsonArray();
        if (text == null || text.isEmpty()) return errors;
        int count = 0;
        for (String line : text.split("\n")) {
            String trimmed = line.trim();
            if (trimmed.isEmpty()) continue;
            Matcher matcher = ERROR_LINE.matcher(trimmed);
            if (matcher.matches()) {
                JsonObject item = new JsonObject();
                item.addProperty("file", matcher.group(1));
                item.addProperty("line", parseInt(matcher.group(2)));
                item.addProperty("level", matcher.group(3));
                item.addProperty("message", matcher.group(4));
                errors.add(item);
                if (++count >= 500) break;
                continue;
            }
            if (trimmed.contains("error:") || trimmed.startsWith("error") || trimmed.contains("FAILURE:")) {
                JsonObject item = new JsonObject();
                item.addProperty("level", trimmed.contains("warning") ? "warning" : "error");
                item.addProperty("message", trimmed);
                errors.add(item);
                if (++count >= 500) break;
            }
        }
        return errors;
    }

    private static int parseInt(String value) {
        try {
            return Integer.parseInt(value);
        } catch (Exception ignored) {
            return 0;
        }
    }

    // ------------------------------------------------------------------ build

    private static McpProjectTools.Result build(String scId, JsonObject args) {
        McpProjectTools.ensureProject(scId);
        String action = McpProjectTools.str(args, "action", "status");

        switch (action) {
            case "start":
                return startBuild(scId);
            case "cancel":
                return cancelBuild();
            case "wait": {
                int timeout = McpProjectTools.num(args, "timeout_seconds", 120);
                if (timeout <= 0) timeout = 120;
                if (timeout > 600) timeout = 600;
                return waitForBuild(scId, timeout);
            }
            case "status":
            default:
                return McpProjectTools.ok(statusJson(scId).toString(), running ? "Build is running" : "Build status read");
        }
    }

    private static McpProjectTools.Result startBuild(String scId) {
        synchronized (LOCK) {
            if (running) {
                JsonObject out = statusJson(scId);
                out.addProperty("started", false);
                out.addProperty("message", "A build is already running");
                return McpProjectTools.ok(out.toString(), "A build is already running");
            }
            running = true;
            cancelRequested = false;
            runningScId = scId;
            currentStep = "Starting build...";
            currentStepNumber = 0;
            startedAt = System.currentTimeMillis();
            finishedAt = 0;
            lastOutcome = null;
            lastError = null;

            EXECUTOR.submit(() -> {
                ProjectBuildPipeline.Outcome outcome;
                try {
                    yq q = new yq(SketchApplication.getContext(), scId);
                    outcome = ProjectBuildPipeline.run(
                            SketchApplication.getContext(),
                            scId,
                            q,
                            new ProjectBuildPipeline.Callbacks() {
                                @Override
                                public void onProgress(String progress, int step) {
                                    currentStep = progress;
                                    currentStepNumber = step;
                                }

                                @Override
                                public boolean isCanceled() {
                                    return cancelRequested || Thread.currentThread().isInterrupted();
                                }
                            });
                } catch (Throwable t) {
                    String message = t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName();
                    BuildStatsManager.setResult("Failed (Internal Error)");
                    outcome = new ProjectBuildPipeline.Outcome(ProjectBuildPipeline.INTERNAL, message, null, 0);
                }

                lastOutcome = outcome;
                if (outcome.kind == ProjectBuildPipeline.COMPILER || outcome.kind == ProjectBuildPipeline.INTERNAL) {
                    lastError = outcome.error;
                    // Same file the Design screen's "Show last compile error" opens.
                    try {
                        String text = outcome.error;
                        if (text == null || text.isEmpty()) {
                            text = outcome.kind == ProjectBuildPipeline.COMPILER
                                    ? "Compilation failed without a message."
                                    : "Internal build error without a message.";
                        }
                        new CompileErrorSaver(scId).writeLogsToFile(text);
                    } catch (Throwable ignored) {
                    }
                } else if (outcome.kind == ProjectBuildPipeline.MISSING_FILE) {
                    lastError = outcome.error;
                    try {
                        new CompileErrorSaver(scId).writeLogsToFile(
                                outcome.error != null ? outcome.error : "Build failed: a project file is missing.");
                    } catch (Throwable ignored) {
                    }
                } else if (outcome.kind == ProjectBuildPipeline.SUCCESS) {
                    lastError = null;
                }

                finishedAt = System.currentTimeMillis();
                currentStep = outcome.resultLabel();
                currentStepNumber = 20;
                running = false;
            });
        }

        JsonObject out = statusJson(scId);
        out.addProperty("started", true);
        out.addProperty("message", "Build started. Poll with action=status or call action=wait.");
        return McpProjectTools.ok(out.toString(), "Started a build of project " + scId);
    }

    private static McpProjectTools.Result cancelBuild() {
        synchronized (LOCK) {
            if (!running) {
                JsonObject out = statusJson(runningScId);
                out.addProperty("canceled", false);
                out.addProperty("message", "No build is running");
                return McpProjectTools.ok(out.toString(), "No build is running");
            }
            cancelRequested = true;
            BuildStatsManager.setResult("Canceled");
            JsonObject out = statusJson(runningScId);
            out.addProperty("canceled", true);
            out.addProperty("message", "Cancel requested; the build stops at the next step boundary.");
            return McpProjectTools.ok(out.toString(), "Requested build cancel");
        }
    }

    private static McpProjectTools.Result waitForBuild(String scId, int timeoutSeconds) {
        long deadline = System.currentTimeMillis() + timeoutSeconds * 1000L;
        while (running && System.currentTimeMillis() < deadline) {
            try {
                Thread.sleep(500);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        JsonObject out = statusJson(scId);
        out.addProperty("finished", !running);
        out.addProperty("waited_ms", timeoutSeconds * 1000L - Math.max(0, deadline - System.currentTimeMillis()));
        if (!running && lastOutcome != null && !lastOutcome.isSuccess()) {
            String text = new CompileErrorSaver(scId).getLogsFromFile();
            out.add("errors", parseErrors(text));
        }
        return McpProjectTools.ok(out.toString(), running ? "Build still running" : "Build finished");
    }

    private static JsonObject statusJson(String scId) {
        JsonObject out = new JsonObject();
        out.addProperty("success", true);
        out.addProperty("running", running);
        out.addProperty("sc_id", scId);
        out.addProperty("running_sc_id", running ? runningScId : null);
        out.addProperty("this_project_is_building", running && scId != null && scId.equals(runningScId));
        out.addProperty("current_step", currentStep);
        out.addProperty("current_step_number", currentStepNumber);
        out.addProperty("total_steps", 20);
        out.addProperty("result", BuildStatsManager.getLastBuildResult());
        if (startedAt > 0) {
            out.addProperty("elapsed_ms", (finishedAt > 0 ? finishedAt : System.currentTimeMillis()) - startedAt);
        }
        if (finishedAt > 0) {
            out.addProperty("finished_at", finishedAt);
        }
        if (lastOutcome != null) {
            out.addProperty("last_build_kind", lastOutcome.resultLabel());
            out.addProperty("last_build_duration_ms", lastOutcome.durationMs);
        }
        if (lastError != null) {
            out.addProperty("last_error", lastError.length() > 4000 ? lastError.substring(0, 4000) : lastError);
        }
        out.addProperty("compile_log_path", FilePathUtil.getLastCompileLogPath(scId));
        out.addProperty("compile_log_exists", FileUtil.isExistFile(FilePathUtil.getLastCompileLogPath(scId)));
        return out;
    }
}
