package sketchware.plus.components;

import android.content.Context;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Enumeration;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import mod.jbk.util.LogUtil;

/**
 * Downloads an Android SDK platform and keeps only its {@code android.jar}.
 *
 * <p>The platform zip is about 63 MB and most of it is samples, sources and system images the app
 * has no use for, so only the jar is kept: about 24 MB, the file javac and aapt2 actually read.
 */
public final class SdkInstaller {
    private static final String TAG = "SdkInstaller";
    private static final int BUFFER = 64 * 1024;

    private SdkInstaller() {
    }

    public static void install(Context context, SdkRepository.SdkPackage sdkPackage,
                               ComponentInstaller.Progress progress) throws IOException {
        File downloads = new File(ComponentStore.componentsDir(context), "downloads");
        File zip = new File(downloads, "android-" + sdkPackage.apiLevel + ".zip");
        HttpDownload.download(sdkPackage.url, sdkPackage.size, sdkPackage.sha1, "SHA-1", zip, progress);

        File jar = SdkRepository.jarFile(context, sdkPackage);
        File parent = jar.getParentFile();
        if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
            throw new IOException("Cannot create " + parent.getAbsolutePath());
        }
        File temp = new File(jar.getPath() + ".tmp");
        boolean extracted = false;
        try (ZipFile archive = new ZipFile(zip)) {
            Enumeration<? extends ZipEntry> entries = archive.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                if (entry.isDirectory()) {
                    continue;
                }
                String name = entry.getName().replace('\\', '/');
                if (!name.equals("android.jar") && !name.endsWith("/android.jar")) {
                    continue;
                }
                if (name.contains("..")) {
                    throw new IOException("Refusing suspicious entry '" + name + "'");
                }
                try (InputStream in = archive.getInputStream(entry);
                     OutputStream out = new FileOutputStream(temp)) {
                    byte[] buffer = new byte[BUFFER];
                    int read;
                    while ((read = in.read(buffer)) != -1) {
                        out.write(buffer, 0, read);
                    }
                }
                extracted = true;
                break;
            }
        }
        if (!extracted) {
            throw new IOException("The platform archive had no android.jar inside it");
        }
        if (!temp.renameTo(jar)) {
            throw new IOException("Cannot move the extracted android.jar into " + jar.getAbsolutePath());
        }
        if (!zip.delete()) {
            LogUtil.w(TAG, "Could not delete " + zip.getName() + " after installing it");
        }
        if (!jar.isFile() || jar.length() == 0L) {
            throw new IOException("android.jar for API " + sdkPackage.apiLevel + " is missing after installing");
        }
        LogUtil.d(TAG, "Installed platform API " + sdkPackage.apiLevel + " at " + jar.getAbsolutePath());
    }

    /** Removes an installed platform's jar. */
    public static void remove(Context context, SdkRepository.SdkPackage sdkPackage) {
        File jar = SdkRepository.jarFile(context, sdkPackage);
        File dir = jar.getParentFile();
        if (jar.isFile() && !jar.delete()) {
            LogUtil.w(TAG, "Could not delete " + jar.getAbsolutePath());
        }
        if (dir != null && dir.isDirectory() && !dir.delete()) {
            LogUtil.w(TAG, "Could not delete " + dir.getAbsolutePath());
        }
    }
}
