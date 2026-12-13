package sketchware.plus.components;

import android.content.Context;
import android.util.Xml;

import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;

import java.io.ByteArrayInputStream;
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
 * The Android SDK platforms the app can download, read from Google's own SDK repository.
 *
 * <p>Platforms come from {@code https://dl.google.com/android/repository/repository2-3.xml}, the
 * same index Android Studio reads: real URLs, real sizes, real checksums, and nothing redistributed
 * by this app. The parsed index is cached so the screen still lists what is available offline.
 */
public final class SdkRepository {
    private static final String TAG = "SdkRepository";
    public static final String INDEX_URL = "https://dl.google.com/android/repository/repository2-3.xml";
    private static final String CACHE_FILE = "sdk-index.xml";
    private static final int MIN_API = 30;

    /** One downloadable platform. */
    public static final class SdkPackage {
        public final String path;
        public final int apiLevel;
        public final String displayName;
        public final String url;
        public final long size;
        public final String sha1;

        SdkPackage(String path, int apiLevel, String displayName, String url, long size, String sha1) {
            this.path = path;
            this.apiLevel = apiLevel;
            this.displayName = displayName;
            this.url = url;
            this.size = size;
            this.sha1 = sha1;
        }

        @Override
        public String toString() {
            return displayName;
        }
    }

    private SdkRepository() {
    }

    private static File cacheFile(Context context) {
        return new File(ComponentStore.componentsDir(context), CACHE_FILE);
    }

    public static List<SdkPackage> load(Context context) {
        File file = cacheFile(context);
        if (!file.isFile()) {
            return Collections.emptyList();
        }
        try (InputStream in = new FileInputStream(file)) {
            return parse(in);
        } catch (Exception e) {
            LogUtil.w(TAG, "Cached SDK index is unreadable", e);
            return Collections.emptyList();
        }
    }

    /** Downloads the index and caches it. Never call this on the main thread. */
    public static List<SdkPackage> fetch(Context context) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(INDEX_URL).openConnection();
        connection.setConnectTimeout(20000);
        connection.setReadTimeout(30000);
        try {
            int code = connection.getResponseCode();
            if (code < 200 || code >= 300) {
                throw new IOException("SDK index request failed with HTTP " + code);
            }
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            try (InputStream in = connection.getInputStream()) {
                byte[] chunk = new byte[64 * 1024];
                int read;
                while ((read = in.read(chunk)) != -1) {
                    buffer.write(chunk, 0, read);
                }
            }
            byte[] bytes = buffer.toByteArray();
            List<SdkPackage> packages = parse(new ByteArrayInputStream(bytes));

            File file = cacheFile(context);
            File parent = file.getParentFile();
            if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
                throw new IOException("Cannot create " + parent.getAbsolutePath());
            }
            try (FileOutputStream out = new FileOutputStream(file)) {
                out.write(bytes);
            }
            return packages;
        } finally {
            connection.disconnect();
        }
    }

    static List<SdkPackage> parse(InputStream in) throws IOException {
        List<SdkPackage> packages = new ArrayList<>();
        try {
            XmlPullParser parser = Xml.newPullParser();
            parser.setInput(in, StandardCharsets.UTF_8.name());

            String path = null;
            String displayName = null;
            String apiLevel = null;
            String url = null;
            String checksum = null;
            long size = 0L;

            int event = parser.getEventType();
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG) {
                    String name = parser.getName();
                    if ("remotePackage".equals(name)) {
                        path = parser.getAttributeValue(null, "path");
                        displayName = null;
                        apiLevel = null;
                        url = null;
                        checksum = null;
                        size = 0L;
                    } else if ("api-level".equals(name)) {
                        apiLevel = text(parser);
                    } else if ("display-name".equals(name)) {
                        displayName = text(parser);
                    } else if ("size".equals(name)) {
                        size = parseLong(text(parser));
                    } else if ("checksum".equals(name)) {
                        checksum = text(parser);
                    } else if ("url".equals(name)) {
                        url = text(parser);
                    }
                } else if (event == XmlPullParser.END_TAG && "remotePackage".equals(parser.getName())) {
                    if (path != null && path.startsWith("platforms;android-") && url != null && !url.isEmpty()) {
                        int api = (int) parseLong(apiLevel);
                        if (api < MIN_API) {
                            api = (int) parseLong(path.substring("platforms;android-".length()));
                        }
                        if (api >= MIN_API) {
                            packages.add(new SdkPackage(path, api,
                                    displayName == null || displayName.isEmpty() ? "Android " + api : displayName,
                                    absoluteUrl(url), size, checksum == null ? "" : checksum));
                        }
                    }
                    path = null;
                }
                event = parser.next();
            }
        } catch (XmlPullParserException e) {
            throw new IOException("The SDK index is not readable: " + e.getMessage(), e);
        }
        Collections.sort(packages, (left, right) -> Integer.compare(right.apiLevel, left.apiLevel));
        return packages;
    }

    /** Where the platform's android.jar is kept once installed. */
    public static File jarFile(Context context, SdkPackage sdkPackage) {
        return new File(new File(ComponentStore.componentsDir(context), "platforms/android-" + sdkPackage.apiLevel),
                "android.jar");
    }

    public static boolean isInstalled(Context context, SdkPackage sdkPackage) {
        File jar = jarFile(context, sdkPackage);
        return jar.isFile() && jar.length() > 0L;
    }

    /** Every installed platform, newest first. */
    public static List<SdkPackage> installed(Context context) {
        List<SdkPackage> installed = new ArrayList<>();
        for (SdkPackage sdkPackage : load(context)) {
            if (isInstalled(context, sdkPackage)) {
                installed.add(sdkPackage);
            }
        }
        return installed;
    }

    private static String absoluteUrl(String url) {
        if (url.startsWith("http://") || url.startsWith("https://")) {
            return url;
        }
        return "https://dl.google.com/android/repository/" + url;
    }

    private static String text(XmlPullParser parser) throws XmlPullParserException, IOException {
        String text = parser.nextText();
        return text == null ? "" : text.trim();
    }

    private static long parseLong(String value) {
        if (value == null) {
            return 0L;
        }
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException e) {
            return 0L;
        }
    }
}
