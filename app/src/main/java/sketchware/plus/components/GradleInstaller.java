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
     * Pins a Gradle version to a project: the exported project's wrapper properties name it, and
     * the project settings keep it so a later export uses the same one.
     */
    public static void useForProject(String scId, GradleRepository.Distribution distribution) throws IOException {
        mod.hey.studios.project.ProjectSettings settings = new mod.hey.studios.project.ProjectSettings(scId);
        settings.setValue(mod.hey.studios.project.ProjectSettings.SETTING_GRADLE_VERSION, distribution.version);

        File projectDir = new File(a.a.a.wq.getAbsolutePathOf(".sketchware/mysc/" + scId));
        File wrapperDir = new File(projectDir, "gradle/wrapper");
        if (!wrapperDir.isDirectory() && !wrapperDir.mkdirs()) {
            throw new IOException("Cannot create " + wrapperDir.getAbsolutePath());
        }
        String properties = "distributionBase=GRADLE_USER_HOME\n"
                + "distributionPath=wrapper/dists\n"
                + "distributionUrl=https\\://services.gradle.org/distributions/gradle-"
                + distribution.version + "-bin.zip\n"
                + "zipStoreBase=GRADLE_USER_HOME\n"
                + "zipStorePath=wrapper/dists\n";
        File target = new File(wrapperDir, "gradle-wrapper.properties");
        try (java.io.OutputStream out = new java.io.FileOutputStream(target)) {
            out.write(properties.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        }
        LogUtil.d(TAG, "Pinned Gradle " + distribution.version + " to project " + scId);
    }
}
