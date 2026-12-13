package sketchware.plus.components;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import mod.jbk.util.LogUtil;

/**
 * The Gradle distributions the app can download, read from Gradle's own version index.
 *
 * <p>Same shape as {@link SdkRepository}: real URLs and real SHA-256 sums from
 * {@code https://services.gradle.org/versions/all}, cached so the list survives going offline.
 * A distribution is only useful here for exporting a project that pins that exact Gradle version,
 * or for handing it to a PC build; the app does not run Gradle itself.
 */
public final class GradleRepository {
    private static final String TAG = "GradleRepository";
    public static final String INDEX_URL = "https://services.gradle.org/versions/all";
    private static final String CACHE_FILE = "gradle-index.json";
    private static final int MIN_MAJOR = 7;

    /** One downloadable distribution. */
    public static final class Distribution {
        public final String version;
        public final String url;
        public final String sha256;
        public final long size;

        Distribution(String version, String url, String sha256, long size) {
            this.version = version;
            this.url = url;
            this.sha256 = sha256;
            this.size = size;
        }

        @Override
        public String toString() {
            return "Gradle " + version;
        }
    }

    private GradleRepository() {
    }

    private static File cacheFile(Context context) {
        return new File(ComponentStore.componentsDir(context), CACHE_FILE);
    }

    public static List<Distribution> load(Context context) {
        File file = cacheFile(context);
        if (!file.isFile()) {
            return Collections.emptyList();
        }
        try (InputStream in = new FileInputStream(file)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[64 * 1024];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            return parse(out.toString("UTF-8"));
        } catch (Exception e) {
            LogUtil.w(TAG, "Cached Gradle index is unreadable", e);
            return Collections.emptyList();
        }
    }

    /** Downloads the index and caches it. Never call this on the main thread. */
    public static List<Distribution> fetch(Context context) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(INDEX_URL).openConnection();
        connection.setConnectTimeout(20000);
        connection.setReadTimeout(30000);
        try {
            int code = connection.getResponseCode();
            if (code < 200 || code >= 300) {
                throw new IOException("Gradle index request failed with HTTP " + code);
            }
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            try (InputStream in = connection.getInputStream()) {
                byte[] chunk = new byte[64 * 1024];
                int read;
                while ((read = in.read(chunk)) != -1) {
                    buffer.write(chunk, 0, read);
                }
            }
            String json = buffer.toString("UTF-8");
            List<Distribution> distributions = parse(json);

            File file = cacheFile(context);
            File parent = file.getParentFile();
            if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
                throw new IOException("Cannot create " + parent.getAbsolutePath());
            }
            try (FileOutputStream out = new FileOutputStream(file)) {
                out.write(json.getBytes(StandardCharsets.UTF_8));
            }
            return distributions;
        } finally {
            connection.disconnect();
        }
    }

    static List<Distribution> parse(String json) throws IOException {
        List<Distribution> distributions = new ArrayList<>();
        JSONArray array;
        try {
            array = new JSONArray(json);
        } catch (JSONException e) {
            throw new IOException("The Gradle index is not readable: " + e.getMessage(), e);
        }
        for (int i = 0; i < array.length(); i++) {
            JSONObject item = array.optJSONObject(i);
            if (item == null) {
                continue;
            }
            if (item.optBoolean("snapshot", false)
                    || item.optBoolean("nightly", false)
                    || item.optBoolean("broken", false)
                    || !item.optString("rcFor", "").isEmpty()
                    || !item.optString("milestoneFor", "").isEmpty()) {
                continue;
            }
            String version = item.optString("version", "");
            String url = item.optString("downloadUrl", "");
            String checksum = item.optString("checksum", "");
            if (version.isEmpty() || url.isEmpty() || checksum.isEmpty()) {
                continue;
            }
            if (major(version) < MIN_MAJOR) {
                continue;
            }
            distributions.add(new Distribution(version, url, checksum, item.optLong("size", 0L)));
        }
        Collections.sort(distributions, (left, right) -> compareVersions(right.version, left.version));
        return distributions;
    }

    /** Where a downloaded distribution is kept. */
    public static File zipFile(Context context, Distribution distribution) {
        return new File(new File(ComponentStore.componentsDir(context), "gradle"),
                "gradle-" + distribution.version + "-bin.zip");
    }

    public static boolean isInstalled(Context context, Distribution distribution) {
        File zip = zipFile(context, distribution);
        return zip.isFile() && zip.length() > 0L;
    }

    private static int major(String version) {
        int dot = version.indexOf('.');
        try {
            return Integer.parseInt(dot < 0 ? version : version.substring(0, dot));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    static int compareVersions(String left, String right) {
        String[] a = left.split("[.\\-]");
        String[] b = right.split("[.\\-]");
        for (int i = 0; i < Math.max(a.length, b.length); i++) {
            int x = i < a.length ? number(a[i]) : 0;
            int y = i < b.length ? number(b[i]) : 0;
            if (x != y) {
                return Integer.compare(x, y);
            }
        }
        return 0;
    }

    private static int number(String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
