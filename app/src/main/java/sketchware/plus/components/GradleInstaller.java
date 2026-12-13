package sketchware.plus.components;

import android.content.Context;

import java.io.File;
import java.io.IOException;

import mod.jbk.util.LogUtil;

/**
 * Downloads Gradle distributions from Gradle's own service, verified against its published
 * SHA-256, and pins one to a project for export.
 *
 * <p>This app compiles with its own javac/D8/AAPT2 pipeline, so a downloaded Gradle is not used to
 * build here. It is what an exported project points at: the wrapper properties name the version,
 * so the project opens in Android Studio with the Gradle the user chose, and the zip is kept for
 * anyone who wants to build on a PC without downloading it again.
 */
public final class GradleInstaller {
    private static final String TAG = "GradleInstaller";

    private GradleInstaller() {
    }

    public static void install(Context context, GradleRepository.Distribution distribution,
                               ComponentInstaller.Progress progress) throws IOException {
        File zip = GradleRepository.zipFile(context, distribution);
        HttpDownload.download(distribution.url, distribution.size, distribution.sha256, "SHA-256", zip, progress);
        LogUtil.d(TAG, "Installed Gradle " + distribution.version + " at " + zip.getAbsolutePath());
    }

    public static void remove(Context context, GradleRepository.Distribution distribution) {
        File zip = GradleRepository.zipFile(context, distribution);
        if (zip.isFile() && !zip.delete()) {
            LogUtil.w(TAG, "Could not delete " + zip.getAbsolutePath());
        }
    }

    /**
     * Pins a Gradle version to a project. The version is kept in the project's settings and written
     * into the exported project's wrapper the next time the project files are generated; the
     * generated directory itself is wiped at the start of every build, so writing the file here
     * would be lost.
     */
    public static void useForProject(String scId, GradleRepository.Distribution distribution) {
        mod.hey.studios.project.ProjectSettings settings = new mod.hey.studios.project.ProjectSettings(scId);
        settings.setValue(mod.hey.studios.project.ProjectSettings.SETTING_GRADLE_VERSION, distribution.version);
        LogUtil.d(TAG, "Pinned Gradle " + distribution.version + " to project " + scId);
    }
}
