package sketchware.plus.build;

import android.content.Context;
import android.util.Log;

import java.io.File;
import java.util.HashMap;

import a.a.a.ProjectBuilder;
import a.a.a.jC;
import a.a.a.kC;
import a.a.a.lC;
import a.a.a.wq;
import a.a.a.yB;
import a.a.a.yq;
import a.a.a.zy;
import mod.hey.studios.compiler.kotlin.KotlinCompilerBridge;
import mod.hey.studios.project.proguard.ProguardHandler;
import mod.hey.studios.project.stringfog.StringfogHandler;
import mod.jbk.build.BuildProgressReceiver;
import mod.jbk.build.BuiltInLibraries;
import mod.jbk.diagnostic.MissingFileException;
import mod.jbk.util.LogUtil;
import sketchware.plus.security.SecurityGuardHandler;
import sketchware.plus.utility.BuildStatsManager;
import sketchware.plus.utility.FileUtil;

/**
 * The project build pipeline, extracted from {@code BuildService} so that the Design screen's
 * Run button and the MCP {@code build} tool run exactly the same steps in the same order.
 *
 * The caller owns everything around it: the foreground notification, the progress overlay and the
 * result listeners. This class only runs the steps, reports progress, records the build stats and
 * returns what happened.
 */
public final class ProjectBuildPipeline {

    public static final int SUCCESS = 0;
    public static final int CANCELED = 1;
    public static final int MISSING_FILE = 2;
    public static final int COMPILER = 3;
    public static final int INTERNAL = 4;

    /** What the pipeline needs back from its caller while it runs. */
    public interface Callbacks {
        /** Same progress strings and step numbers the Design screen shows. */
        void onProgress(String progress, int step);

        /** Checked between steps, exactly where the build used to check its canceled flag. */
        boolean isCanceled();
    }

    /** How a build ended. */
    public static final class Outcome {
        public final int kind;
        /** Full compiler / internal error text, or null when the build did not fail. */
        public final String error;
        public final MissingFileException missingFile;
        public final long durationMs;

        public Outcome(int kind, String error, MissingFileException missingFile, long durationMs) {
            this.kind = kind;
            this.error = error;
            this.missingFile = missingFile;
            this.durationMs = durationMs;
        }

        public boolean isSuccess() {
            return kind == SUCCESS;
        }

        public boolean isCanceled() {
            return kind == CANCELED;
        }

        /** The result string the build stats screen and the MCP tools report. */
        public String resultLabel() {
            switch (kind) {
                case SUCCESS:
                    return "Success";
                case CANCELED:
                    return "Canceled";
                case MISSING_FILE:
                    return "Failed (Missing File)";
                case COMPILER:
                    return "Failed (Compiler)";
                default:
                    return "Failed (Internal Error)";
            }
        }
    }

    private ProjectBuildPipeline() {
    }

    public static Outcome run(Context context, String sc_id, yq q, Callbacks callbacks) {
        long buildStartTime = System.currentTimeMillis();
        BuildProgressReceiver receiver = (progress, step) -> callbacks.onProgress(progress, step);
        BuildStatsManager.clear();
        BuildStatsManager.setResult("Running");

        try {
            // a project built once by 7.0.7 carries a generated SketchwareUtil.java that calls our
            // own Helper and R.string, which cannot compile inside it; fix it before compiling
            int repaired = GeneratedClassRepair.repair(sc_id);
            if (repaired > 0) {
                callbacks.onProgress(GeneratedClassRepair.describe(repaired), 1);
            }
            callbacks.onProgress("Deleting temporary files...", 1);
            FileUtil.deleteFile(q.projectMyscPath);

            q.c(context);
            q.a();
            q.a(context, wq.e("600"));

            HashMap<String, Object> projectInfo = lC.b(sc_id);
            if (yB.a(projectInfo, "custom_icon")) {
                q.aa(wq.e() + File.separator + sc_id + File.separator + "mipmaps");
                if (yB.a(projectInfo, "isIconAdaptive", false)) {
                    q.createLauncherIconXml("""
                            <?xml version="1.0" encoding="utf-8"?>
                            <adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android" >
                            <background android:drawable="@mipmap/ic_launcher_background"/>
                            <foreground android:drawable="@mipmap/ic_launcher_foreground"/>
                            </adaptive-icon>""");
                } else {
                    q.a(wq.e() + File.separator + sc_id + File.separator + "icon.png");
                }
            }

            callbacks.onProgress("Generating source code...", 2);
            long start = System.currentTimeMillis();
            kC kC = jC.d(sc_id);
            kC.b(q.resDirectoryPath + File.separator + "drawable-xhdpi");
            kC = jC.d(sc_id);
            kC.c(q.resDirectoryPath + File.separator + "raw");
            kC = jC.d(sc_id);
            kC.a(q.assetsPath + File.separator + "fonts");

            ProjectBuilder builder = new ProjectBuilder(receiver, context, q);

            var fileManager = jC.b(sc_id);
            var dataManager = jC.a(sc_id);
            var libraryManager = jC.c(sc_id);
            q.a(libraryManager, fileManager, dataManager);
            builder.buildBuiltInLibraryInformation();
            q.b(fileManager, dataManager, libraryManager, builder.getBuiltInLibraryManager());
            q.f();
            q.e();
            BuildStatsManager.recordStat("Source Generation", System.currentTimeMillis() - start);

            if (callbacks.isCanceled()) return canceled(buildStartTime);

            builder.maybeExtractAapt2();
            if (callbacks.isCanceled()) return canceled(buildStartTime);

            callbacks.onProgress("Extracting built-in libraries...", 3);
            start = System.currentTimeMillis();
            BuiltInLibraries.extractCompileAssets(receiver);
            BuildStatsManager.recordStat("Lib Extraction", System.currentTimeMillis() - start);

            if (callbacks.isCanceled()) return canceled(buildStartTime);
            builder.compileResources();
            BuildStatsManager.recordStat("AAPT2", System.currentTimeMillis() - start);

            if (callbacks.isCanceled()) return canceled(buildStartTime);

            callbacks.onProgress("Generating view binding...", 6);
            start = System.currentTimeMillis();
            if (callbacks.isCanceled()) return canceled(buildStartTime);
            builder.generateViewBinding();
            BuildStatsManager.recordStat("View Binding", System.currentTimeMillis() - start);

            if (callbacks.isCanceled()) return canceled(buildStartTime);

            start = System.currentTimeMillis();
            KotlinCompilerBridge.compileKotlinCodeIfPossible(receiver, builder);
            BuildStatsManager.recordStat("Kotlin Compilation", System.currentTimeMillis() - start);

            if (callbacks.isCanceled()) return canceled(buildStartTime);

            callbacks.onProgress("Java is compiling...", 8);
            start = System.currentTimeMillis();
            if (callbacks.isCanceled()) return canceled(buildStartTime);
            builder.compileJavaCode();
            BuildStatsManager.recordStat("Java Compilation", System.currentTimeMillis() - start);

            if (callbacks.isCanceled()) return canceled(buildStartTime);
            new SecurityGuardHandler(sc_id).reportProgress(receiver, 11);

            start = System.currentTimeMillis();
            new StringfogHandler(sc_id).start(receiver, builder);
            BuildStatsManager.recordStat("Stringfog", System.currentTimeMillis() - start);

            if (callbacks.isCanceled()) return canceled(buildStartTime);

            start = System.currentTimeMillis();
            new ProguardHandler(sc_id).start(receiver, builder);
            BuildStatsManager.recordStat("Proguard/R8", System.currentTimeMillis() - start);

            if (callbacks.isCanceled()) return canceled(buildStartTime);

            callbacks.onProgress(builder.getDxRunningText(), 15);
            start = System.currentTimeMillis();
            builder.createDexFilesFromClasses();
            BuildStatsManager.recordStat("Dexing", System.currentTimeMillis() - start);

            if (callbacks.isCanceled()) return canceled(buildStartTime);

            callbacks.onProgress("Merging DEX files...", 16);
            start = System.currentTimeMillis();
            builder.getDexFilesReady();
            BuildStatsManager.recordStat("Dex Merging", System.currentTimeMillis() - start);

            if (callbacks.isCanceled()) return canceled(buildStartTime);

            callbacks.onProgress("Building APK...", 18);
            start = System.currentTimeMillis();
            builder.buildApk();
            BuildStatsManager.recordStat("APK Building", System.currentTimeMillis() - start);

            if (callbacks.isCanceled()) return canceled(buildStartTime);

            callbacks.onProgress("Signing APK...", 20);
            start = System.currentTimeMillis();
            builder.signDebugApk();
            BuildStatsManager.recordStat("APK Signing", System.currentTimeMillis() - start);

            if (callbacks.isCanceled()) return canceled(buildStartTime);

            BuildStatsManager.setResult("Success");
            BuildStatsManager.setTotalTime(System.currentTimeMillis() - buildStartTime);
            return new Outcome(SUCCESS, null, null, System.currentTimeMillis() - buildStartTime);

        } catch (MissingFileException e) {
            BuildStatsManager.updateMemoryStats();
            BuildStatsManager.setResult("Failed (Missing File)");
            BuildStatsManager.setTotalTime(System.currentTimeMillis() - buildStartTime);
            return new Outcome(MISSING_FILE, e.getMessage(), e, System.currentTimeMillis() - buildStartTime);
        } catch (zy zy) {
            BuildStatsManager.updateMemoryStats();
            BuildStatsManager.setResult("Failed (Compiler)");
            BuildStatsManager.setTotalTime(System.currentTimeMillis() - buildStartTime);
            return new Outcome(COMPILER, zy.getMessage(), null, System.currentTimeMillis() - buildStartTime);
        } catch (Throwable tr) {
            BuildStatsManager.updateMemoryStats();
            BuildStatsManager.setResult("Failed (Internal Error)");
            BuildStatsManager.setTotalTime(System.currentTimeMillis() - buildStartTime);
            LogUtil.e("BuildService", "Failed to build project", tr);
            return new Outcome(INTERNAL, Log.getStackTraceString(tr), null, System.currentTimeMillis() - buildStartTime);
        }
    }

    private static Outcome canceled(long buildStartTime) {
        BuildStatsManager.setTotalTime(System.currentTimeMillis() - buildStartTime);
        BuildStatsManager.setResult("Canceled");
        return new Outcome(CANCELED, null, null, System.currentTimeMillis() - buildStartTime);
    }
}
