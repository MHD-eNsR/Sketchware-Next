package sketchware.plus.updater;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.net.Uri;
import android.os.Build;
import android.util.Log;

import androidx.core.content.FileProvider;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;

/**
 * In-app updates: reads the update manifest CI publishes with every release, downloads either the
 * binary patch or the full APK, verifies the result and hands it to the system installer.
 *
 * Android always shows its own install confirmation; nothing here can install silently.
 */
public final class UpdateManager {

    /** Published next to the APK by the release workflow. */
    public static final String MANIFEST_URL =
            "https://github.com/MHD-eNsR/Sketchware-Next/releases/latest/download/update.json";

    private static final String RELEASE_DOWNLOAD_BASE =
            "https://github.com/MHD-eNsR/Sketchware-Next/releases/latest/download/";

    private static final String TAG = "UpdateManager";

    /** One published build. */
    public static final class UpdateInfo {
        public int versionCode;
        public String versionName = "";
        public long size;
        public String sha256 = "";
        public String patchName = "";
        public long patchSize;
        public String patchSha256 = "";
        public String patchBaseSha256 = "";
        public int patchFromVersionCode;
        // the per-entry patch (DeltaPatcherV2): offered beside the old one so a phone that already
        // runs a build with the new applier gets the small download, and older installs keep working
        public String patch2Name = "";
        public long patch2Size;
        public String patch2Sha256 = "";
        public String patch2BaseSha256 = "";
        public int patch2FromVersionCode;
        public String patch2Url = "";
        public String fullUrl = MANIFEST_URL.replace("update.json", "app-release.apk");
        public String patchUrl = "";
        public String arabicTitle = "";
        public String englishTitle = "";
        public final List<String> arabicItems = new ArrayList<>();
        public final List<String> englishItems = new ArrayList<>();

        public boolean canPatch(int installedVersionCode) {
            return !patchName.isEmpty() && patchFromVersionCode == installedVersionCode;
        }

        public boolean canPatchV2(int installedVersionCode) {
            return !patch2Name.isEmpty() && patch2FromVersionCode == installedVersionCode;
        }

        public List<String> itemsFor(String language) {
            return "ar".equals(language) ? arabicItems : englishItems;
        }

        public String titleFor(String language) {
            return "ar".equals(language) ? arabicTitle : englishTitle;
        }
    }

    /** Why a check ended without a build to offer. Nothing here is shown to the user as-is. */
    public enum Failure {
        /** No failure. */
        NONE,
        /** No update manifest published yet: that is a normal state, not an error. */
        NO_MANIFEST,
        /** The phone could not reach the server at all. */
        NETWORK,
        /** The server answered with an error. */
        SERVER,
        /** The server answered with something that is not a manifest we understand. */
        BAD_DATA
    }

    public interface Callback {
        void onResult(UpdateInfo info, Failure failure);
    }

    public interface Progress {
        void onProgress(String stage, int percent);

        /** Called when the small patch could not be used, with the reason, before the full file. */
        default void onFallback(String reason) {
        }
    }

    private UpdateManager() {
    }

    public static int installedVersionCode(Context context) {
        try {
            return context.getPackageManager().getPackageInfo(context.getPackageName(), 0).versionCode;
        } catch (Exception e) {
            return 0;
        }
    }

    /**
     * Fetches the manifest and returns it only when it is newer than what is installed.
     *
     * Failures come back as a {@link Failure} so the screen can say something a person understands;
     * the technical detail (HTTP code, exception) goes to the log, never on screen.
     */
    public static void check(final Context context, final Callback callback) {
        new Thread(() -> {
            try {
                JSONObject json = new JSONObject(readUrl(MANIFEST_URL));
                UpdateInfo info = parse(json);
                if (info.versionCode <= installedVersionCode(context)) {
                    callback.onResult(null, Failure.NONE);
                } else {
                    callback.onResult(info, Failure.NONE);
                }
            } catch (NoManifestException e) {
                Log.i(TAG, "No update manifest published yet (" + e.getMessage() + ")");
                callback.onResult(null, Failure.NO_MANIFEST);
            } catch (java.net.UnknownHostException | java.net.ConnectException
                     | java.net.SocketTimeoutException e) {
                Log.w(TAG, "Update check could not reach the server", e);
                callback.onResult(null, Failure.NETWORK);
            } catch (java.io.IOException e) {
                Log.w(TAG, "Update check failed: " + e.getMessage(), e);
                callback.onResult(null, Failure.SERVER);
            } catch (org.json.JSONException e) {
                Log.w(TAG, "Update manifest is not readable", e);
                callback.onResult(null, Failure.BAD_DATA);
            } catch (Exception e) {
                Log.w(TAG, "Update check failed unexpectedly", e);
                callback.onResult(null, Failure.SERVER);
            }
        }, "update-check").start();
    }

    /** The release has no update manifest yet (a preview build publishes none). */
    private static final class NoManifestException extends IOException {
        NoManifestException(String message) {
            super(message);
        }
    }

    private static UpdateInfo parse(JSONObject json) throws Exception {
        UpdateInfo info = new UpdateInfo();
        info.versionCode = json.optInt("versionCode", 0);
        info.versionName = json.optString("versionName", "");
        info.size = json.optLong("size", 0);
        info.sha256 = json.optString("sha256", "");
        JSONObject patch = json.optJSONObject("patch");
        if (patch != null) {
            info.patchName = patch.optString("name", "");
            info.patchSize = patch.optLong("size", 0);
            info.patchSha256 = patch.optString("sha256", "");
            info.patchFromVersionCode = patch.optInt("fromVersionCode", 0);
            info.patchBaseSha256 = patch.optString("baseSha256", "");
            if (!info.patchName.isEmpty()) info.patchUrl = RELEASE_DOWNLOAD_BASE + info.patchName;
        }
        JSONObject patch2 = json.optJSONObject("patch2");
        if (patch2 != null) {
            info.patch2Name = patch2.optString("name", "");
            info.patch2Size = patch2.optLong("size", 0);
            info.patch2Sha256 = patch2.optString("sha256", "");
            info.patch2FromVersionCode = patch2.optInt("fromVersionCode", 0);
            info.patch2BaseSha256 = patch2.optString("baseSha256", "");
            if (!info.patch2Name.isEmpty()) info.patch2Url = RELEASE_DOWNLOAD_BASE + info.patch2Name;
        }
        JSONObject changelog = json.optJSONObject("changelog");
        if (changelog != null) {
            JSONObject ar = changelog.optJSONObject("ar");
            if (ar != null) {
                info.arabicTitle = ar.optString("title", "");
                JSONArray items = ar.optJSONArray("items");
                if (items != null) for (int i = 0; i < items.length(); i++) info.arabicItems.add(items.optString(i));
            }
            JSONObject en = changelog.optJSONObject("en");
            if (en != null) {
                info.englishTitle = en.optString("title", "");
                JSONArray items = en.optJSONArray("items");
                if (items != null) for (int i = 0; i < items.length(); i++) info.englishItems.add(items.optString(i));
            }
        }
        return info;
    }

    /**
     * Downloads one patch and rebuilds the APK with it. Returns false when it could not be used, and
     * says why through the progress callback, so the caller can try the other format or the full file.
     */
    private static boolean applyPatch(Context context, UpdateInfo info, File base, File dir, File apk,
                                      Progress progress, boolean perEntry) {
        String sha = perEntry ? info.patch2Sha256 : info.patchSha256;
        String baseSha = perEntry ? info.patch2BaseSha256 : info.patchBaseSha256;
        String url = perEntry ? info.patch2Url : info.patchUrl;
        try {
            if (!baseSha.isEmpty() && !baseSha.equalsIgnoreCase(sha256(base))) {
                // the phone holds a build of the same version that this patch was not made against,
                // so the patch cannot reproduce the new APK from it
                throw new IOException(context.getString(sketchware.next.R.string.update_patch_base_mismatch));
            }
            progress.onProgress("patch", 5);
            File patch = new File(dir, "patch-" + info.versionCode + ".bin");
            download(url, patch, percent -> progress.onProgress("patch", 5 + percent * 35 / 100));
            if (!sha.isEmpty() && !sha.equalsIgnoreCase(sha256(patch))) {
                throw new IOException("Patch checksum mismatch");
            }
            progress.onProgress("apply", 45);
            if (perEntry) {
                // the two appliers declare their own progress interfaces, so each gets its own lambda
                DeltaPatcherV2.patch(base, patch, apk, (written, total) ->
                        progress.onProgress("apply", total > 0 ? 45 + (int) (written * 40 / total) : 45));
            } else {
                DeltaPatcher.patch(base, patch, apk, (written, total) ->
                        progress.onProgress("apply", total > 0 ? 45 + (int) (written * 40 / total) : 45));
            }
            patch.delete();
            return true;
        } catch (Exception e) {
            if (apk.exists()) apk.delete();
            Log.w(TAG, "Patch could not be applied, trying the next option", e);
            String reason = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            progress.onFallback(reason);
            return false;
        }
    }

    /** Downloads the patch when it applies to the installed build, otherwise the full APK, verifies
     * the result and opens the system installer. Returns the APK file that was handed over.
     */
    public static File downloadAndInstall(Context context, UpdateInfo info, Progress progress) throws Exception {
        File dir = new File(context.getCacheDir(), "updates");
        if (!dir.exists() && !dir.mkdirs()) throw new IOException("Cannot create the updates folder");
        File apk = new File(dir, "update-" + info.versionCode + ".apk");
        if (apk.exists() && !apk.delete()) throw new IOException("Cannot replace the previous download");

        int installed = installedVersionCode(context);
        boolean patched = false;

        File base = new File(context.getApplicationInfo().sourceDir);
        if (info.canPatchV2(installed)) {
            patched = applyPatch(context, info, base, dir, apk, progress, true);
        }
        if (!patched && info.canPatch(installed)) {
            patched = applyPatch(context, info, base, dir, apk, progress, false);
        }

        if (!patched) {
            progress.onProgress("full", 5);
            download(info.fullUrl, apk, percent -> progress.onProgress("full", 5 + percent * 80 / 100));
        }

        progress.onProgress("verify", 90);
        String actual = sha256(apk);
        if (!info.sha256.isEmpty() && !info.sha256.equalsIgnoreCase(actual)) {
            apk.delete();
            throw new IOException("The downloaded update does not match the published checksum");
        }
        if (!signatureMatches(context, apk)) {
            apk.delete();
            throw new IOException("The update is not signed with the same key as this app");
        }

        progress.onProgress("install", 100);
        install(context, apk);
        return apk;
    }

    /** True when the new APK carries the same signing certificate as the installed app. */
    private static boolean signatureMatches(Context context, File apk) {
        try {
            PackageManager pm = context.getPackageManager();
            PackageInfo installed = pm.getPackageInfo(context.getPackageName(),
                    PackageManager.GET_SIGNING_CERTIFICATES);
            PackageInfo candidate = pm.getPackageArchiveInfo(apk.getAbsolutePath(),
                    PackageManager.GET_SIGNING_CERTIFICATES);
            if (candidate == null || candidate.signingInfo == null || installed.signingInfo == null) return false;
            Signature[] a = installed.signingInfo.getApkContentsSigners();
            Signature[] b = candidate.signingInfo.getApkContentsSigners();
            if (a == null || b == null || a.length == 0 || b.length == 0) return false;
            return a[0].equals(b[0]);
        } catch (Exception e) {
            return false;
        }
    }

    private static void install(Context context, File apk) {
        Uri uri = FileProvider.getUriForFile(context, context.getPackageName() + ".provider", apk);
        Intent intent = new Intent(Intent.ACTION_INSTALL_PACKAGE);
        intent.setData(uri);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            intent.putExtra(Intent.EXTRA_RETURN_RESULT, false);
        }
        context.startActivity(intent);
    }

    public interface DownloadProgress {
        void onProgress(int percent);
    }

    private static void download(String url, File target, DownloadProgress progress) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
        connection.setInstanceFollowRedirects(true);
        connection.setConnectTimeout(30000);
        connection.setReadTimeout(60000);
        connection.setRequestProperty("User-Agent", "Sketchware-Next-Updater");
        try {
            int code = connection.getResponseCode();
            if (code != HttpURLConnection.HTTP_OK) throw new IOException("Download failed: HTTP " + code);
            long total = connection.getContentLengthLong();
            try (InputStream in = new BufferedInputStream(connection.getInputStream());
                 OutputStream out = new FileOutputStream(target)) {
                byte[] buffer = new byte[64 * 1024];
                long written = 0;
                int read;
                while ((read = in.read(buffer)) > 0) {
                    out.write(buffer, 0, read);
                    written += read;
                    if (total > 0 && progress != null) progress.onProgress((int) (written * 100 / total));
                }
            }
        } finally {
            connection.disconnect();
        }
    }

    private static String readUrl(String url) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
        connection.setInstanceFollowRedirects(true);
        connection.setConnectTimeout(30000);
        connection.setReadTimeout(30000);
        connection.setRequestProperty("User-Agent", "Sketchware-Next-Updater");
        try {
            int code = connection.getResponseCode();
            if (code == HttpURLConnection.HTTP_NOT_FOUND) {
                throw new NoManifestException("HTTP " + code);
            }
            if (code != HttpURLConnection.HTTP_OK) throw new IOException("HTTP " + code);
            try (InputStream in = connection.getInputStream()) {
                java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
                byte[] buffer = new byte[8192];
                int read;
                while ((read = in.read(buffer)) > 0) out.write(buffer, 0, read);
                return out.toString("UTF-8");
            }
        } finally {
            connection.disconnect();
        }
    }

    public static String sha256(File file) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        try (InputStream in = new BufferedInputStream(new java.io.FileInputStream(file))) {
            byte[] buffer = new byte[64 * 1024];
            int read;
            while ((read = in.read(buffer)) > 0) digest.update(buffer, 0, read);
        }
        StringBuilder hex = new StringBuilder();
        for (byte b : digest.digest()) hex.append(String.format("%02x", b));
        return hex.toString();
    }
}
