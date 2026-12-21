package sketchware.plus.ai.mcp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import org.cosmic.ide.dependency.resolver.api.Artifact;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import dev.aldi.sayuti.editor.manage.LocalLibrariesUtil;
import mod.hey.studios.build.BuildSettings;
import mod.jbk.build.BuiltInLibraries;
import mod.pranav.dependency.resolver.DependencyResolver;

/**
 * Runs the same dependency download the Library Manager's "Download a dependency" dialog runs, as a
 * job the tool can poll.
 *
 * A single coordinate is not a single download: play-services-auth:21.2.0 resolves to around ninety
 * artifacts, each with its own POM, jar or aar and dexing pass. Doing that inside one tool call is
 * what made the bridge look dead for two minutes and then return nothing, so the call now starts
 * the job and returns, and {@code action=status} or {@code action=wait} reports it.
 *
 * The callbacks the resolver fires are mapped by {@link LibraryDownloadOutcome}: the third-party
 * resolver reports {@code onDependenciesNotFound} for every artifact that simply has no
 * dependencies of its own, and treating that as a failure is what rejected gson with
 * "Dependencies of 'com.google.errorprone:error_prone_annotations:2.27.0' were not found."
 */
final class McpDependencyDownloader {

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "mcp-library-download");
        thread.setDaemon(true);
        return thread;
    });

    private static final Object LOCK = new Object();

    private static volatile boolean running;
    private static volatile String runningScId;
    private static volatile String runningDependency;
    private static volatile String phase = "";
    private static volatile String currentArtifact = "";
    private static volatile int dependenciesResolved;
    private static volatile int downloadsCompleted;
    private static volatile int dexedClasses;
    private static volatile int dexTotalClasses;
    private static volatile long startedAt;
    private static volatile long finishedAt;
    private static volatile List<String> lastDownloaded = new ArrayList<>();
    private static volatile List<String> warnings = new ArrayList<>();
    private static volatile String lastError;
    private static volatile DependencyResolver activeResolver;
    private static volatile List<McpLog.FileSnapshot> snapshots = new ArrayList<>();

    private McpDependencyDownloader() {
    }

    /** True while a download job is in flight, so other tools can say so instead of starting one. */
    static boolean isRunning() {
        return running;
    }

    static String runningProject() {
        return running ? runningScId : null;
    }

    /**
     * Starts a download and waits up to {@code graceSeconds} for it. Short downloads therefore still
     * return their result inline, and long ones come back as a job the caller polls.
     */
    static McpProjectTools.Result start(String scId, String dependency,
                                        String group, String artifact, String version, boolean skipSubdependencies,
                                        int graceSeconds) {
        synchronized (LOCK) {
            if (running) {
                JsonObject out = statusJson();
                out.addProperty("started", false);
                out.addProperty("message", "A library download is already running: " + runningDependency);
                return McpProjectTools.ok(out.toString(), "A library download is already running");
            }

            List<McpLog.FileSnapshot> snaps = new ArrayList<>();
            snaps.add(McpLog.captureSnapshot(new File(LocalLibrariesUtil.getLocalLibFile(scId).getAbsolutePath())));
            snapshots = snaps;

            running = true;
            runningScId = scId;
            runningDependency = dependency;
            phase = "starting";
            currentArtifact = "";
            dependenciesResolved = 0;
            downloadsCompleted = 0;
            dexedClasses = 0;
            dexTotalClasses = 0;
            startedAt = System.currentTimeMillis();
            finishedAt = 0;
            lastDownloaded = new ArrayList<>();
            warnings = new ArrayList<>();
            lastError = null;

            EXECUTOR.submit(() -> runJob(scId, dependency, group, artifact, version, skipSubdependencies));
        }

        if (graceSeconds > 0) waitForFinish(graceSeconds);
        if (!running) return finishedResult(scId, dependency);

        JsonObject out = statusJson();
        out.addProperty("started", true);
        out.addProperty("message", "Download started. Poll with action=status or call action=wait.");
        return McpProjectTools.ok(out.toString(), "Started downloading " + dependency);
    }

    static McpProjectTools.Result status() {
        JsonObject out = statusJson();
        if (!running && runningDependency != null) out.addProperty("finished", true);
        return McpProjectTools.ok(out.toString(), running ? "A library download is running" : "Library download status read");
    }

    static McpProjectTools.Result waitFor(int timeoutSeconds) {
        if (running) waitForFinish(timeoutSeconds);
        if (!running && runningDependency != null) return finishedResult(runningScId, runningDependency);
        JsonObject out = statusJson();
        out.addProperty("finished", false);
        out.addProperty("message", "Still downloading. Call action=wait again or poll action=status.");
        return McpProjectTools.ok(out.toString(), "Library download still running");
    }

    static McpProjectTools.Result cancel() {
        DependencyResolver resolver = activeResolver;
        JsonObject out = statusJson();
        if (!running) {
            out.addProperty("canceled", false);
            out.addProperty("message", "No library download is running");
            return McpProjectTools.ok(out.toString(), "No library download is running");
        }
        if (resolver != null) resolver.cancel();
        out.addProperty("canceled", true);
        out.addProperty("message", "Cancel requested; the download stops at the next artifact boundary.");
        return McpProjectTools.ok(out.toString(), "Requested library download cancel");
    }

    // ------------------------------------------------------------------ job

    private static void runJob(String scId, String dependency, String group, String artifact,
                               String version, boolean skipSubdependencies) {
        String mainCoord = group + ":" + artifact + ":" + version;
        try {
            BuiltInLibraries.maybeExtractAndroidJar();

            BuildSettings buildSettings = new BuildSettings(scId);
            DependencyResolver resolver = new DependencyResolver(group, artifact, version, skipSubdependencies, buildSettings);
            activeResolver = resolver;

            resolver.resolveDependency(new DependencyResolver.DependencyResolverCallback() {
                @Override
                public void onResolving(Artifact dep, Artifact target) {
                    phase = "resolving";
                    dependenciesResolved++;
                }

                @Override
                public void onSearchingRepository(String repoName) {
                    if ("".equals(phase)) phase = "resolving";
                }

                @Override
                public void onDownloadStart(Artifact dep) {
                    phase = "downloading";
                    currentArtifact = String.valueOf(dep);
                }

                @Override
                public void onDownloadEnd(Artifact dep) {
                    downloadsCompleted++;
                }

                @Override
                public void onDexingProgress(Artifact dep, int processed, int total) {
                    phase = "dexing";
                    currentArtifact = String.valueOf(dep);
                    dexedClasses = processed;
                    dexTotalClasses = total;
                }

                @Override
                public void onTaskCompleted(List<String> artifacts) {
                    phase = "done";
                    lastDownloaded = artifacts != null ? new ArrayList<>(artifacts) : new ArrayList<>();
                }

                @Override
                public void onDependenciesNotFound(Artifact dep) {
                    note(LibraryDownloadOutcome.DEPENDENCIES_NOT_FOUND, dep, mainCoord);
                }

                @Override
                public void onInvalidScope(Artifact dep, String scope) {
                    note(LibraryDownloadOutcome.INVALID_SCOPE, dep, mainCoord);
                }

                @Override
                public void onArtifactNotFound(Artifact dep) {
                    note(LibraryDownloadOutcome.ARTIFACT_NOT_FOUND, dep, mainCoord);
                }

                @Override
                public void onVersionNotFound(Artifact dep) {
                    note(LibraryDownloadOutcome.VERSION_NOT_FOUND, dep, mainCoord);
                }

                @Override
                public void onInvalidPOM(Artifact dep) {
                    note(LibraryDownloadOutcome.INVALID_POM, dep, mainCoord);
                }

                @Override
                public void invalidPackaging(Artifact dep) {
                    note(LibraryDownloadOutcome.INVALID_PACKAGING, dep, mainCoord);
                }

                @Override
                public void onResourceOnly(Artifact dep) {
                    addWarning(String.valueOf(dep) + " carries resources only; it is registered without classes.");
                }

                @Override
                public void onDownloadError(Artifact dep, Throwable throwable) {
                    String detail = throwable != null && throwable.getMessage() != null
                            ? throwable.getMessage() : String.valueOf(throwable);
                    if (lastError == null) {
                        lastError = "Download failed for '" + dep + "': " + detail;
                    }
                }

                @Override
                public void dexingFailed(Artifact dep, Exception e) {
                    if (lastError == null) {
                        lastError = "Dexing failed for '" + dep + "': " + (e != null ? e.getMessage() : "unknown error");
                    }
                }
            });

            if (lastError == null && lastDownloaded.isEmpty()) {
                lastError = resolver.isCancelled()
                        ? "Download of '" + dependency + "' was cancelled before any library was registered."
                        : "Download of '" + dependency + "' stopped before any library was registered.";
            }
        } catch (Throwable t) {
            if (lastError == null) {
                String message = t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName();
                lastError = "Download of '" + dependency + "' failed: " + message;
            }
        } finally {
            if (lastError == null) {
                try {
                    McpLibraryTools.addDownloadedLibraries(scId, dependency, lastDownloaded);
                } catch (Throwable t) {
                    lastError = "The libraries downloaded, but enabling them in the project failed: "
                            + (t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName());
                }
            }
            finishedAt = System.currentTimeMillis();
            if (lastError == null) phase = "done";
            else phase = "failed";
            activeResolver = null;
            running = false;
        }
    }

    private static void note(String kind, Artifact dep, String mainCoord) {
        boolean main = dep != null && mainCoord.equals(String.valueOf(dep));
        if (LibraryDownloadOutcome.isFatal(kind, main)) {
            if (lastError == null) lastError = LibraryDownloadOutcome.message(kind, dep);
        } else {
            addWarning(LibraryDownloadOutcome.message(kind, dep));
        }
    }

    private static void addWarning(String text) {
        List<String> next = new ArrayList<>(warnings);
        if (!next.contains(text)) next.add(text);
        warnings = next;
    }

    private static void waitForFinish(int timeoutSeconds) {
        long deadline = System.currentTimeMillis() + timeoutSeconds * 1000L;
        while (running && System.currentTimeMillis() < deadline) {
            try {
                Thread.sleep(250);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    // ------------------------------------------------------------------ results

    private static McpProjectTools.Result finishedResult(String scId, String dependency) {
        if (lastError != null) return McpProjectTools.fail(lastError);

        JsonObject out = statusJson();
        out.addProperty("success", true);
        out.addProperty("finished", true);
        out.addProperty("enabled_in_project", !lastDownloaded.isEmpty());
        return McpProjectTools.ok(out.toString(),
                "Downloaded " + dependency + " (" + lastDownloaded.size() + " libraries)", snapshots);
    }

    private static JsonObject statusJson() {
        JsonObject out = new JsonObject();
        out.addProperty("success", true);
        out.addProperty("running", running);
        out.addProperty("dependency", runningDependency);
        out.addProperty("sc_id", runningScId);
        out.addProperty("phase", phase);
        out.addProperty("current_artifact", currentArtifact);
        out.addProperty("dependencies_resolved", dependenciesResolved);
        out.addProperty("downloads_completed", downloadsCompleted);
        out.addProperty("dexed_classes", dexedClasses);
        out.addProperty("dex_total_classes", dexTotalClasses);
        if (startedAt > 0) {
            out.addProperty("elapsed_ms", (finishedAt > 0 ? finishedAt : System.currentTimeMillis()) - startedAt);
        }
        JsonArray downloaded = new JsonArray();
        for (String name : lastDownloaded) downloaded.add(name);
        out.add("downloaded", downloaded);
        JsonArray warn = new JsonArray();
        for (String w : warnings) warn.add(w);
        out.add("warnings", warn);
        if (lastError != null) out.addProperty("error", lastError);
        return out;
    }
}
