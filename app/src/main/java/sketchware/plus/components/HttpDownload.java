package sketchware.plus.components;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.Locale;

import mod.jbk.util.LogUtil;

/**
 * A resumable HTTP download that checks a checksum before the file counts as downloaded.
 *
 * <p>Shared by the component packs and by the SDK and Gradle downloads, so every download in the
 * app behaves the same way: partial files end in {@code .part}, a server that ignores a range
 * request restarts cleanly instead of appending garbage, and a checksum mismatch deletes the file
 * rather than leaving something broken behind.
 */
public final class HttpDownload {
    private static final String TAG = "HttpDownload";
    private static final int BUFFER = 64 * 1024;

    private HttpDownload() {
    }

    /**
     * Downloads {@code url} into {@code target}, resuming a partial file when the server supports
     * it, and verifies the checksum when one is given.
     *
     * @param expectedSize  size in bytes from the index, or 0 when unknown
     * @param checksum      hex digest to verify, or empty to skip verification
     * @param algorithm     "SHA-256", "SHA-1" or "MD5"
     */
    public static void download(String url, long expectedSize, String checksum, String algorithm,
                                File target, ComponentInstaller.Progress progress) throws IOException {
        if (url == null || url.isEmpty()) {
            throw new IOException("No download URL");
        }
        File parent = target.getParentFile();
        if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
            throw new IOException("Cannot create " + parent.getAbsolutePath());
        }
        File part = new File(target.getPath() + ".part");
        if (target.isFile() && !target.delete()) {
            throw new IOException("Cannot replace " + target.getAbsolutePath());
        }

        boolean done = false;
        for (int attempt = 1; attempt <= 2 && !done; attempt++) {
            long alreadyHave = part.isFile() ? part.length() : 0L;
            if (alreadyHave > 0L && expectedSize > 0L && alreadyHave == expectedSize) {
                done = true;
                break;
            }
            HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
            connection.setConnectTimeout(20000);
            connection.setReadTimeout(60000);
            connection.setRequestProperty("Accept-Encoding", "identity");
            connection.setInstanceFollowRedirects(true);
            if (alreadyHave > 0L) {
                connection.setRequestProperty("Range", "bytes=" + alreadyHave + "-");
            }
            try {
                int code = connection.getResponseCode();
                if (code == 416) {
                    LogUtil.w(TAG, "Server rejected the resume range, starting the download over");
                    if (!part.delete() && part.isFile()) {
                        throw new IOException("Cannot clear " + part.getAbsolutePath());
                    }
                    continue;
                }
                if (code != HttpURLConnection.HTTP_OK && code != HttpURLConnection.HTTP_PARTIAL) {
                    throw new IOException("Download failed with HTTP " + code + " for " + url);
                }
                boolean append = code == HttpURLConnection.HTTP_PARTIAL && alreadyHave > 0L;
                long total = expectedSize > 0L ? expectedSize : connection.getContentLengthLong();
                try (InputStream in = connection.getInputStream();
                     OutputStream out = new FileOutputStream(part, append)) {
                    byte[] buffer = new byte[BUFFER];
                    long written = append ? alreadyHave : 0L;
                    int read;
                    int lastPercent = -1;
                    while ((read = in.read(buffer)) != -1) {
                        out.write(buffer, 0, read);
                        written += read;
                        if (total > 0L && progress != null) {
                            int percent = (int) Math.min(99L, (written * 100L) / total);
                            if (percent != lastPercent) {
                                lastPercent = percent;
                                progress.onProgress("Downloading...", percent);
                            }
                        }
                    }
                }
                done = true;
            } finally {
                connection.disconnect();
            }
        }
        if (!done && (!part.isFile() || part.length() == 0L)) {
            throw new IOException("Download produced no data for " + url);
        }
        if (checksum != null && !checksum.isEmpty()) {
            String digest = digest(part, algorithm == null || algorithm.isEmpty() ? "SHA-256" : algorithm);
            if (!checksum.equalsIgnoreCase(digest)) {
                if (!part.delete()) {
                    LogUtil.w(TAG, "Could not delete the file that failed its checksum");
                }
                throw new IOException("Downloaded file failed its " + algorithm + " check");
            }
        }
        if (!part.renameTo(target)) {
            copy(part, target);
            if (!part.delete()) {
                LogUtil.w(TAG, "Could not delete " + part.getName());
            }
        }
    }

    public static String digest(File file, String algorithm) throws IOException {
        try {
            MessageDigest digest = MessageDigest.getInstance(algorithm);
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

    private static void copy(File source, File target) throws IOException {
        try (InputStream in = new FileInputStream(source); OutputStream out = new FileOutputStream(target)) {
            byte[] buffer = new byte[BUFFER];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
        }
    }
}
