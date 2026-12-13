package sketchware.plus.components;

import android.content.Context;

import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

import mod.jbk.build.BuiltInLibraries;
import mod.jbk.util.LogUtil;

/**
 * Where installed component packs and their state live.
 *
 * <p>The pack zip is kept after installation so the libraries can be put back when the app is
 * updated: the bundled archives are re-extracted on every update and that wipes the directories
 * the packs unpacked into.
 */
public final class ComponentStore {
    private static final String TAG = "ComponentStore";
    private static final String DIR = "components";
    private static final String PACK_DIR = "packs";
    private static final String STATE_FILE = "installed.json";
    private static final String KEY_INSTALLED = "installed";
    private static final Object LOCK = new Object();

    private ComponentStore() {
    }

    public static File componentsDir(Context context) {
        return new File(context.getFilesDir(), DIR);
    }

    public static File packDir(Context context) {
        return new File(componentsDir(context), PACK_DIR);
    }

    public static File packFile(Context context, ComponentManifest.Component component) {
        return new File(packDir(context), component.id + ".zip");
    }

    private static File stateFile(Context context) {
        return new File(componentsDir(context), STATE_FILE);
    }

    /** Whether a library's classes are on disk, whichever way they got there. */
    public static boolean isLibraryExtracted(String libraryName) {
        File classesJar = BuiltInLibraries.getLibraryClassesJarPath(libraryName);
        return classesJar.isFile() && classesJar.length() > 0L;
    }

    public static boolean isInstalled(Context context, String componentId) {
        synchronized (LOCK) {
            return readState(context).optJSONObject(componentId) != null;
        }
    }

    public static Set<String> installedIds(Context context) {
        synchronized (LOCK) {
            JSONObject installed = readState(context);
            Set<String> ids = new LinkedHashSet<>();
            for (java.util.Iterator<String> keys = installed.keys(); keys.hasNext(); ) {
                ids.add(keys.next());
            }
            return Collections.unmodifiableSet(ids);
        }
    }

    static void markInstalled(Context context, ComponentManifest.Component component) {
        synchronized (LOCK) {
            JSONObject installed = readState(context);
            try {
                JSONObject entry = new JSONObject();
                entry.put("sha256", component.sha256);
                entry.put("installedAt", System.currentTimeMillis());
                installed.put(component.id, entry);
                writeState(context, installed);
            } catch (Exception e) {
                LogUtil.w(TAG, "Could not record " + component.id + " as installed", e);
            }
        }
    }

    static void markRemoved(Context context, String componentId) {
        synchronized (LOCK) {
            JSONObject installed = readState(context);
            installed.remove(componentId);
            writeState(context, installed);
        }
    }

    private static JSONObject readState(Context context) {
        File file = stateFile(context);
        if (!file.isFile()) {
            return new JSONObject();
        }
        try (InputStream in = new FileInputStream(file)) {
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            JSONObject root = new JSONObject(out.toString("UTF-8"));
            JSONObject installed = root.optJSONObject(KEY_INSTALLED);
            return installed == null ? new JSONObject() : installed;
        } catch (Exception e) {
            LogUtil.w(TAG, "Installed-component state is unreadable, starting from empty", e);
            return new JSONObject();
        }
    }

    private static void writeState(Context context, JSONObject installed) {
        try {
            File dir = componentsDir(context);
            if (!dir.isDirectory() && !dir.mkdirs()) {
                throw new IOException("Cannot create " + dir.getAbsolutePath());
            }
            JSONObject root = new JSONObject();
            root.put(KEY_INSTALLED, installed);
            File file = stateFile(context);
            File temp = new File(file.getPath() + ".tmp");
            try (OutputStream out = new FileOutputStream(temp)) {
                out.write(root.toString().getBytes("UTF-8"));
            }
            if (!temp.renameTo(file)) {
                throw new IOException("Cannot replace " + file.getAbsolutePath());
            }
        } catch (Exception e) {
            LogUtil.w(TAG, "Could not save the installed-component state", e);
        }
    }
}
