package sketchware.plus.utility;

import android.content.Context;
import android.os.StatFs;

import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import mod.jbk.util.LogUtil;

/**
 * A one-time copy of the shared workspace before this version writes anything into it.
 *
 * <p>Sketchware Next 2 reads the same {@code .sketchware} folder as the current app, so its projects
 * are there on first launch with nothing to import. That is convenient and it is also the one place
 * this version could cost someone real work, so before its first write the projects are copied, not
 * moved, into a dated folder that both apps leave alone. If anything ever goes wrong, the copy is
 * the recovery.
 *
 * <p>It runs once per install, in the background, and never blocks or breaks the app: every failure
 * is logged and the marker is written anyway so it cannot retry in a loop.
 */
public final class WorkspaceBackup {
    private static final String TAG = "WorkspaceBackup";
    private static final String MARKER = "workspace-backup.json";
    private static final String BACKUP_ROOT = ".sketchwareNext2Backup";
    private static final String[] TREES = {".sketchware/data", ".sketchware/mysc"};

    private WorkspaceBackup() {
    }

    /** Starts the backup on a background thread. Safe to call on every launch. */
    public static void ensureOnceAsync(Context context) {
        if (context == null) {
            return;
        }
        Context applicationContext = context.getApplicationContext();
        Thread thread = new Thread(() -> {
            try {
                ensureOnce(applicationContext);
            } catch (Throwable t) {
                LogUtil.e(TAG, "Workspace backup failed", t);
            }
        }, "workspace-backup");
        thread.setPriority(Thread.MIN_PRIORITY);
        thread.start();
    }

    private static void ensureOnce(Context context) {
        File marker = new File(context.getFilesDir(), MARKER);
        if (marker.isFile()) {
            return;
        }

        long needed = 0L;
        for (String tree : TREES) {
            needed += sizeOf(new File(a.a.a.wq.getAbsolutePathOf(tree)));
        }
        if (needed <= 0L) {
            // Nothing to protect: either a fresh install or no projects yet.
            writeMarker(context, marker, null, 0L);
            return;
        }
        File root = new File(a.a.a.wq.getAbsolutePathOf(BACKUP_ROOT));
        long free = freeSpace(root);
        if (free > 0L && free < needed + (8L * 1024L * 1024L)) {
            LogUtil.w(TAG, "Not enough space for a workspace backup (" + needed + " bytes needed, "
                    + free + " free); leaving the workspace untouched and trying next launch");
            return;
        }

        String stamp = new SimpleDateFormat("yyyy-MM-dd-HHmmss", Locale.US).format(new Date());
        File target = new File(root, stamp);
        if (!target.isDirectory() && !target.mkdirs()) {
            LogUtil.w(TAG, "Cannot create " + target.getAbsolutePath());
            return;
        }

        long copied = 0L;
        for (String tree : TREES) {
            File source = new File(a.a.a.wq.getAbsolutePathOf(tree));
            if (!source.isDirectory()) {
                continue;
            }
            File destination = new File(target, new File(tree).getName());
            try {
                copied += copyTree(source, destination);
            } catch (IOException e) {
                LogUtil.e(TAG, "Backup of " + tree + " stopped part way", e);
                writeMarker(context, marker, target, copied);
                return;
            }
        }
        writeMarker(context, marker, target, copied);
        LogUtil.d(TAG, "Workspace backed up to " + target.getAbsolutePath() + " (" + copied + " bytes)");
    }

    /** Where the backup lives, or null when none was made. */
    public static File lastBackup(Context context) {
        File marker = new File(context.getFilesDir(), MARKER);
        if (!marker.isFile()) {
            return null;
        }
        try {
            String json = readFile(marker);
            String path = new JSONObject(json).optString("path", "");
            return path.isEmpty() ? null : new File(path);
        } catch (Exception e) {
            LogUtil.w(TAG, "Backup marker is unreadable", e);
            return null;
        }
    }

    private static void writeMarker(Context context, File marker, File backup, long bytes) {
        try {
            JSONObject json = new JSONObject();
            json.put("path", backup == null ? "" : backup.getAbsolutePath());
            json.put("bytes", bytes);
            json.put("at", System.currentTimeMillis());
            File parent = marker.getParentFile();
            if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
                return;
            }
            try (OutputStream out = new FileOutputStream(marker)) {
                out.write(json.toString().getBytes("UTF-8"));
            }
        } catch (Exception e) {
            LogUtil.w(TAG, "Could not write the backup marker", e);
        }
    }

    private static long copyTree(File source, File destination) throws IOException {
        long copied = 0L;
        File[] children = source.listFiles();
        if (children == null) {
            return 0L;
        }
        if (!destination.isDirectory() && !destination.mkdirs()) {
            throw new IOException("Cannot create " + destination.getAbsolutePath());
        }
        byte[] buffer = new byte[64 * 1024];
        for (File child : children) {
            File target = new File(destination, child.getName());
            if (child.isDirectory()) {
                copied += copyTree(child, target);
            } else {
                try (InputStream in = new FileInputStream(child);
                     OutputStream out = new FileOutputStream(target)) {
                    int read;
                    while ((read = in.read(buffer)) != -1) {
                        out.write(buffer, 0, read);
                        copied += read;
                    }
                }
            }
        }
        return copied;
    }

    private static long sizeOf(File file) {
        if (file == null || !file.exists()) {
            return 0L;
        }
        if (file.isFile()) {
            return file.length();
        }
        long total = 0L;
        File[] children = file.listFiles();
        if (children != null) {
            for (File child : children) {
                total += sizeOf(child);
            }
        }
        return total;
    }

    private static long freeSpace(File path) {
        try {
            File probe = path;
            while (probe != null && !probe.exists()) {
                probe = probe.getParentFile();
            }
            return probe == null ? 0L : new StatFs(probe.getAbsolutePath()).getAvailableBytes();
        } catch (Throwable t) {
            return 0L;
        }
    }

    private static String readFile(File file) throws IOException {
        try (InputStream in = new FileInputStream(file)) {
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            return out.toString("UTF-8");
        }
    }
}
