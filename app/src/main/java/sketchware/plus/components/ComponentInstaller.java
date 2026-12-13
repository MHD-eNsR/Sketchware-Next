package sketchware.plus.components;

import android.content.Context;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import mod.jbk.build.BuiltInLibraries;
import mod.jbk.util.LogUtil;

/**
 * Downloads, verifies and installs component packs.
 *
 * <p>A pack is a zip holding {@code libs/<library>/...} and {@code dexs/<library>.dex}. Installing
 * it unpacks those into the same directories the bundled archives use, so the build pipeline keeps
 * working without knowing packs exist.
 *
 * <p>Downloads resume, the SHA-256 from the manifest is checked before anything is unpacked, and a
 * pack is unpacked into a staging directory before its libraries are moved into place. A pack that
 * fails verification is deleted and never installed.
 */
public final class ComponentInstaller {
    private static final String TAG = "ComponentInstaller";
    private static final int BUFFER = 64 * 1024;
    private static final String LIBS_PREFIX = "libs/";
    private static final String DEXS_PREFIX = "dexs/";

    /** Progress of one install, always called off the main thread. */
    public interface Progress {
        void onProgress(String message, int percent);
    }

    private ComponentInstaller() {
    }

    /** Installs every component in order, stopping at the first failure. */
    public static void installAll(Context context, List<ComponentManifest.Component> components, Progress progress)
            throws IOException {
        for (int i = 0; i < components.size(); i++) {
            ComponentManifest.Component component = components.get(i);
            int base = components.isEmpty() ? 0 : (i * 100) / components.size();
            report(progress, "Downloading " + component.title + "...", base);
            install(context, component, progress);
        }
        report(progress, "Components installed", 100);
    }

    /** Downloads and installs one component. Never call this on the main thread. */
    public static void install(Context context, ComponentManifest.Component component, Progress progress)
            throws IOException {
        File pack = ComponentStore.packFile(context, component);
        if (!pack.isFile() || !component.sha256.isEmpty() && !component.sha256.equalsIgnoreCase(sha256(pack))) {
            download(context, component, progress);
        }
        report(progress, "Unpacking " + component.title + "...", 90);
        extract(context, component, pack, progress);
        ComponentStore.markInstalled(context, component);
        report(progress, component.title + " installed", 100);
        LogUtil.d(TAG, "Installed component " + component.id);
    }

    /**
     * Puts installed packs back after the app's own extraction wiped the library directories.
     * Silently does nothing for a pack whose zip is no longer cached.
     */
    public static void restoreInstalled(Context context) {
        if (context == null) {
            return;
        }
        for (String id : ComponentStore.installedIds(context)) {
            ComponentManifest.Component component = null;
            ComponentManifest manifest = ComponentManifest.load(context);
            if (manifest != null) {
                component = manifest.byId(id);
            }
            if (component == null) {
                continue;
            }
            File pack = ComponentStore.packFile(context, component);
            if (!pack.isFile()) {
                LogUtil.w(TAG, "Pack " + id + " is recorded as installed but its zip is gone");
                continue;
            }
            boolean missing = false;
            for (String library : component.provides) {
                if (!ComponentStore.isLibraryExtracted(library)) {
                    missing = true;
                    break;
                }
            }
            if (!missing) {
                continue;
            }
            try {
                LogUtil.d(TAG, "Restoring component " + id + " after the library directories were rebuilt");
                extract(context, component, pack, null);
            } catch (Exception e) {
                LogUtil.w(TAG, "Could not restore component " + id, e);
            }
        }
    }

    /** Removes a pack's libraries from disk and forgets it was installed. */
    public static void remove(Context context, ComponentManifest.Component component) {
        for (String library : component.provides) {
            deleteRecursively(BuiltInLibraries.getLibraryPath(library));
            File dex = BuiltInLibraries.getLibraryDexFile(library);
            if (dex.isFile()) {
                //noinspection ResultOfMethodCallIgnored
                dex.delete();
            }
        }
        File pack = ComponentStore.packFile(context, component);
        if (pack.isFile()) {
            //noinspection ResultOfMethodCallIgnored
            pack.delete();
        }
        ComponentStore.markRemoved(context, component.id);
    }

    private static void download(Context context, ComponentManifest.Component component, Progress progress)
            throws IOException {
        if (component.url == null || component.url.isEmpty()) {
            throw new IOException("The manifest has no download URL for " + component.id);
        }
        File target = ComponentStore.packFile(context, component);
        File parent = target.getParentFile();
        if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
            throw new IOException("Cannot create " + parent.getAbsolutePath());
        }
        File part = new File(target.getPath() + ".part");
        if (target.isFile()) {
            //noinspection ResultOfMethodCallIgnored
            target.delete();
        }

        boolean resumed = false;
        for (int attempt = 1; attempt <= 2; attempt++) {
            long alreadyHave = part.isFile() ? part.length() : 0L;
            if (alreadyHave > 0L && component.size > 0L && alreadyHave == component.size) {
                break;
            }
            HttpURLConnection connection = (HttpURLConnection) new URL(component.url).openConnection();
            connection.setConnectTimeout(20000);
            connection.setReadTimeout(60000);
            connection.setRequestProperty("Accept-Encoding", "identity");
            if (alreadyHave > 0L) {
                connection.setRequestProperty("Range", "bytes=" + alreadyHave + "-");
            }
            try {
                int code = connection.getResponseCode();
                if (code == 416) {
                    // Our partial file does not match what the server has; start over.
                    //noinspection ResultOfMethodCallIgnored
                    part.delete();
                    resumed = true;
                    continue;
                }
                if (code != HttpURLConnection.HTTP_OK && code != HttpURLConnection.HTTP_PARTIAL) {
                    throw new IOException("Download of " + component.id + " failed with HTTP " + code);
                }
                boolean append = code == HttpURLConnection.HTTP_PARTIAL && alreadyHave > 0L;
                long total = component.size > 0L ? component.size : connection.getContentLengthLong();
                try (InputStream in = connection.getInputStream();
                     OutputStream out = new FileOutputStream(part, append)) {
                    byte[] buffer = new byte[BUFFER];
                    long written = append ? alreadyHave : 0L;
                    int read;
                    int lastPercent = -1;
                    while ((read = in.read(buffer)) != -1) {
                        out.write(buffer, 0, read);
                        written += read;
                        if (total > 0L) {
                            int percent = (int) Math.min(89L, (written * 89L) / total);
                            if (percent != lastPercent) {
                                lastPercent = percent;
                                report(progress, "Downloading " + component.title + "...", percent);
                            }
                        }
                    }
                }
                break;
            } finally {
                connection.disconnect();
            }
        }
        if (!part.isFile() || part.length() == 0L) {
            throw new IOException("Download of " + component.id + " produced no data");
        }
        if (!component.sha256.isEmpty()) {
            String digest = sha256(part);
            if (!component.sha256.equalsIgnoreCase(digest)) {
                //noinspection ResultOfMethodCallIgnored
                part.delete();
                throw new IOException("Downloaded pack " + component.id + " failed its SHA-256 check"
                        + (resumed ? " after resuming" : ""));
            }
        }
        if (!part.renameTo(target)) {
            copyFile(part, target);
            //noinspection ResultOfMethodCallIgnored
            part.delete();
        }
    }

    private static void extract(Context context, ComponentManifest.Component component, File pack, Progress progress)
            throws IOException {
        File staging = new File(new File(ComponentStore.componentsDir(context), "staging"), component.id);
        deleteRecursively(staging);
        if (!staging.isDirectory() && !staging.mkdirs()) {
            throw new IOException("Cannot create " + staging.getAbsolutePath());
        }
        try {
            try (ZipFile archive = new ZipFile(pack)) {
                Enumeration<? extends ZipEntry> entries = archive.entries();
                int unpacked = 0;
                while (entries.hasMoreElements()) {
                    ZipEntry entry = entries.nextElement();
                    if (entry.isDirectory()) {
                        continue;
                    }
                    String name = entry.getName().replace('\\', '/');
                    if (!name.startsWith(LIBS_PREFIX) && !name.startsWith(DEXS_PREFIX)) {
                        continue;
                    }
                    if (name.contains("..") || name.startsWith("/")) {
                        throw new IOException("Refusing suspicious entry '" + name + "' in " + component.id);
                    }
                    File destination = new File(staging, name);
                    File parent = destination.getParentFile();
                    if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
                        throw new IOException("Cannot create " + parent.getAbsolutePath());
                    }
                    try (InputStream in = archive.getInputStream(entry);
                         OutputStream out = new FileOutputStream(destination)) {
                        byte[] buffer = new byte[BUFFER];
                        int read;
                        while ((read = in.read(buffer)) != -1) {
                            out.write(buffer, 0, read);
                        }
                    }
                    unpacked++;
                }
                if (unpacked == 0) {
                    throw new IOException("Pack " + component.id + " contained no libraries");
                }
            }
            report(progress, "Installing " + component.title + "...", 95);
            moveInto(new File(staging, "libs"), BuiltInLibraries.EXTRACTED_BUILT_IN_LIBRARIES_PATH);
            moveInto(new File(staging, "dexs"), BuiltInLibraries.EXTRACTED_BUILT_IN_LIBRARY_DEX_FILES_PATH);
        } finally {
            deleteRecursively(staging);
        }
    }

    /** Moves every child of {@code source} into {@code targetDir}, replacing what is already there. */
    private static void moveInto(File source, File targetDir) throws IOException {
        if (!source.isDirectory()) {
            return;
        }
        if (!targetDir.isDirectory() && !targetDir.mkdirs()) {
            throw new IOException("Cannot create " + targetDir.getAbsolutePath());
        }
        File[] children = source.listFiles();
        if (children == null) {
            return;
        }
        for (File child : children) {
            File target = new File(targetDir, child.getName());
            deleteRecursively(target);
            if (!child.renameTo(target)) {
                if (child.isDirectory()) {
                    copyDirectory(child, target);
                } else {
                    copyFile(child, target);
                }
            }
        }
    }

    public static String sha256(File file) throws IOException {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try (InputStream in = new FileInputStream(file)) {
                byte[] buffer = new byte[BUFFER];
                int read;
                while ((read = in.read(buffer)) != -1) {
                    digest.update(buffer, 0, read);
                }
            }
            StringBuilder hex = new StringBuilder();
            for (byte value : digest.digest()) {
                hex.append(String.format(Locale.US, "%02x", value));
            }
            return hex.toString();
        } catch (IOException e) {
            throw e;
        } catch (Exception e) {
            throw new IOException("Cannot hash " + file.getName() + ": " + e.getMessage(), e);
        }
    }

    private static void copyFile(File source, File target) throws IOException {
        File parent = target.getParentFile();
        if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
            throw new IOException("Cannot create " + parent.getAbsolutePath());
        }
        try (InputStream in = new FileInputStream(source); OutputStream out = new FileOutputStream(target)) {
            byte[] buffer = new byte[BUFFER];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
        }
    }

    private static void copyDirectory(File source, File target) throws IOException {
        if (!target.isDirectory() && !target.mkdirs()) {
            throw new IOException("Cannot create " + target.getAbsolutePath());
        }
        File[] children = source.listFiles();
        if (children == null) {
            return;
        }
        for (File child : children) {
            File destination = new File(target, child.getName());
            if (child.isDirectory()) {
                copyDirectory(child, destination);
            } else {
                copyFile(child, destination);
            }
        }
    }

    static void deleteRecursively(File file) {
        if (file == null || !file.exists()) {
            return;
        }
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children != null) {
                for (File child : children) {
                    deleteRecursively(child);
                }
            }
        }
        //noinspection ResultOfMethodCallIgnored
        file.delete();
    }

    private static void report(Progress progress, String message, int percent) {
        if (progress != null) {
            progress.onProgress(message, Math.max(0, Math.min(100, percent)));
        }
    }

    /** The packs a project needs, expanded with the packs they require. */
    public static List<ComponentManifest.Component> resolveMissing(Context context, List<String> libraryNames) {
        ComponentManifest manifest = ComponentManifest.load(context);
        if (manifest == null) {
            return Collections.emptyList();
        }
        List<String> ids = new ArrayList<>();
        for (String library : libraryNames) {
            if (library == null || library.isEmpty() || ComponentStore.isLibraryExtracted(library)) {
                continue;
            }
            ComponentManifest.Component component = manifest.forLibrary(library);
            if (component != null && !ids.contains(component.id)) {
                ids.add(component.id);
            }
        }
        if (ids.isEmpty()) {
            return Collections.emptyList();
        }
        return manifest.resolve(ids);
    }
}
