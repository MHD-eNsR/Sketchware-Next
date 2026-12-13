package sketchware.plus.components;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import mod.jbk.util.LogUtil;
import sketchware.next.BuildConfig;

/**
 * The list of downloadable component packs, published beside the updater's manifest.
 *
 * <p>The APK only carries the libraries a plain project needs. Everything else is a pack listed
 * here: its size, its SHA-256, the library names it provides and the packs it needs. Nothing in
 * this class touches the network except {@link #fetch(Context)}.
 */
public final class ComponentManifest {
    private static final String TAG = "ComponentManifest";
    public static final int SCHEMA = 1;
    private static final String CACHE_DIR = "components";
    private static final String CACHE_FILE = "manifest.json";
    private static final String BUNDLED_FILE = "components.json";

    /** One downloadable pack. */
    public static final class Component {
        public final String id;
        public final String title;
        public final String kind;
        public final String file;
        public final String url;
        public final String sha256;
        public final long size;
        public final List<String> provides;
        public final List<String> requires;

        Component(JSONObject json) {
            id = json.optString("id", "");
            title = json.optString("title", id);
            kind = json.optString("kind", "libraries");
            file = json.optString("file", id + ".zip");
            url = json.optString("url", "");
            sha256 = json.optString("sha256", "");
            size = json.optLong("size", 0L);
            provides = readStrings(json.optJSONArray("provides"));
            requires = readStrings(json.optJSONArray("requires"));
        }

        @Override
        public String toString() {
            return id;
        }
    }

    private final List<Component> components;

    private ComponentManifest(List<Component> components) {
        this.components = components;
    }

    public List<Component> getComponents() {
        return Collections.unmodifiableList(components);
    }

    public static File cacheFile(Context context) {
        return new File(new File(context.getFilesDir(), CACHE_DIR), CACHE_FILE);
    }

    /** Reads the cached manifest, or null when the app has never fetched one. */
    public static ComponentManifest load(Context context) {
        File file = cacheFile(context);
        if (file.isFile()) {
            try {
                return parse(readFile(file));
            } catch (Exception e) {
                LogUtil.w(TAG, "Cached component manifest is unreadable, ignoring it", e);
            }
        }
        // The release ships a copy of the manifest, so the first build on a fresh install can
        // still say which packs it needs instead of failing with missing packages.
        try (InputStream in = context.getAssets().open(BUNDLED_FILE)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            copy(in, out);
            return parse(out.toString("UTF-8"));
        } catch (Exception e) {
            LogUtil.w(TAG, "No bundled component manifest either", e);
            return null;
        }
    }

    /** Downloads the manifest and caches it. Never call this on the main thread. */
    public static ComponentManifest fetch(Context context) throws IOException {
        String url = manifestUrl();
        HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
        connection.setConnectTimeout(20000);
        connection.setReadTimeout(30000);
        connection.setRequestProperty("Accept", "application/json");
        try {
            int code = connection.getResponseCode();
            if (code < 200 || code >= 300) {
                throw new IOException("Component manifest request failed with HTTP " + code);
            }
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            try (InputStream in = connection.getInputStream()) {
                copy(in, buffer);
            }
            String json = buffer.toString("UTF-8");
            ComponentManifest manifest;
            try {
                manifest = parse(json);
            } catch (JSONException e) {
                throw new IOException("The component manifest could not be read: " + e.getMessage(), e);
            }

            File file = cacheFile(context);
            File parent = file.getParentFile();
            if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
                throw new IOException("Cannot create " + parent.getAbsolutePath());
            }
            try (FileOutputStream out = new FileOutputStream(file)) {
                out.write(json.getBytes(StandardCharsets.UTF_8));
            }
            return manifest;
        } finally {
            connection.disconnect();
        }
    }

    public static ComponentManifest parse(String json) throws JSONException {
        JSONObject root = new JSONObject(json);
        int schema = root.optInt("schema", 0);
        if (schema != SCHEMA) {
            throw new JSONException("Unsupported component manifest schema " + schema);
        }
        List<Component> parsed = new ArrayList<>();
        JSONArray array = root.optJSONArray("components");
        if (array != null) {
            for (int i = 0; i < array.length(); i++) {
                JSONObject item = array.optJSONObject(i);
                if (item != null && !item.optString("id", "").isEmpty()) {
                    parsed.add(new Component(item));
                }
            }
        }
        return new ComponentManifest(parsed);
    }

    /** The pack that provides a library, or null when no pack does. */
    public Component forLibrary(String libraryName) {
        for (Component component : components) {
            if (component.provides.contains(libraryName)) {
                return component;
            }
        }
        return null;
    }

    public Component byId(String id) {
        for (Component component : components) {
            if (component.id.equals(id)) {
                return component;
            }
        }
        return null;
    }

    /**
     * Expands the given pack ids with the packs they require, in install order, so one tap gets
     * everything a project needs.
     */
    public List<Component> resolve(Collection<String> ids) {
        Set<String> wanted = new LinkedHashSet<>(ids);
        boolean changed = true;
        while (changed) {
            changed = false;
            for (String id : new ArrayList<>(wanted)) {
                Component component = byId(id);
                if (component == null) {
                    continue;
                }
                for (String required : component.requires) {
                    if (wanted.add(required)) {
                        changed = true;
                    }
                }
            }
        }
        List<Component> resolved = new ArrayList<>();
        for (String id : wanted) {
            Component component = byId(id);
            if (component != null) {
                resolved.add(component);
            }
        }
        return resolved;
    }

    /** Where the manifest is fetched from, unless a system property overrides it for testing. */
    public static String manifestUrl() {
        String override = System.getProperty("sketchware.components.manifest");
        if (override != null && !override.isEmpty()) {
            return override;
        }
        return BuildConfig.COMPONENT_MANIFEST_URL;
    }

    /** Human-readable pack size, e.g. "14.0 MB". */
    public static String formatSize(long bytes) {
        if (bytes <= 0) {
            return "size unknown";
        }
        if (bytes < 1024L * 1024L) {
            return String.format(Locale.US, "%.0f KB", bytes / 1024.0);
        }
        return String.format(Locale.US, "%.1f MB", bytes / 1000000.0);
    }

    private static List<String> readStrings(JSONArray array) {
        if (array == null) {
            return Collections.emptyList();
        }
        List<String> values = new ArrayList<>();
        for (int i = 0; i < array.length(); i++) {
            String value = array.optString(i, "");
            if (!value.isEmpty()) {
                values.add(value);
            }
        }
        return Collections.unmodifiableList(values);
    }

    private static String readFile(File file) throws IOException {
        try (InputStream in = new java.io.FileInputStream(file)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            copy(in, out);
            return out.toString("UTF-8");
        }
    }

    private static void copy(InputStream in, OutputStream out) throws IOException {
        byte[] buffer = new byte[64 * 1024];
        int read;
        while ((read = in.read(buffer)) != -1) {
            out.write(buffer, 0, read);
        }
    }
}
