package sketchware.plus.logcat;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The one place debug logs land. The Logcat Reader screen used to receive the generated app's
 * {@code ACTION_NEW_DEBUG_LOG} broadcasts itself, so nothing was captured unless that screen was
 * open. The receiver now lives here, in a process-wide collector with a bounded buffer, and both
 * the screen and the MCP tools read from it.
 *
 * The generated app's SketchLogger broadcasts each logcat line with its own package name; this
 * collector parses them exactly like the screen always has and keeps the last {@link #MAX_ENTRIES}
 * lines, each with a monotonically increasing sequence number so a caller can ask for "only what
 * is new since seq N" even after older entries have been dropped.
 */
public final class LogcatCollector {

    public static final String ACTION_NEW_DEBUG_LOG = "sketchware.plus.ACTION_NEW_DEBUG_LOG";

    /** Bounded buffer size. Old lines fall off the front. */
    public static final int MAX_ENTRIES = 5000;
    /** A single log line is capped so one runaway stack trace cannot eat the buffer. */
    public static final int MAX_MESSAGE_CHARS = 4000;

    private static final Pattern LOG_PATTERN = Pattern.compile("^(.*\\d) ([VADEIW]) (.*): (.*)");

    /** One captured line. */
    public static final class Entry {
        public final long seq;
        public final long timeMs;
        public final String packageName;
        public final String raw;
        /** The date/pid prefix logcat prints, e.g. "12-12 08:14:31.202  1234  1234". */
        public final String date;
        /** One of V, D, I, W, E, A, or empty when the line did not match logcat's format. */
        public final String level;
        public final String tag;
        public final String message;

        Entry(long seq, long timeMs, String packageName, String raw, String date, String level, String tag, String message) {
            this.seq = seq;
            this.timeMs = timeMs;
            this.packageName = packageName;
            this.raw = raw;
            this.date = date;
            this.level = level;
            this.tag = tag;
            this.message = message;
        }
    }

    /** Live consumers, i.e. the Logcat Reader screen while it is open. */
    public interface Listener {
        void onLogEntry(Entry entry);
    }

    /** Result of a {@link #fetch} call. */
    public static final class Snapshot {
        public final List<Entry> entries;
        /** Pass this back as {@code sinceSeq} next time to get only newer lines. */
        public final long nextSeq;
        /** How many lines were evicted from the front of the buffer before this call. */
        public final long dropped;

        Snapshot(List<Entry> entries, long nextSeq, long dropped) {
            this.entries = entries;
            this.nextSeq = nextSeq;
            this.dropped = dropped;
        }
    }

    private static volatile LogcatCollector instance;

    public static LogcatCollector get() {
        LogcatCollector local = instance;
        if (local == null) {
            synchronized (LogcatCollector.class) {
                if (instance == null) {
                    instance = new LogcatCollector();
                }
                local = instance;
            }
        }
        return local;
    }

    private final ArrayDeque<Entry> buffer = new ArrayDeque<>();
    private final CopyOnWriteArrayList<Listener> listeners = new CopyOnWriteArrayList<>();
    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent == null) return;
            String raw = intent.getStringExtra("log");
            if (raw == null) return;
            String pkg = intent.getStringExtra("packageName");
            addRaw(pkg, raw);
        }
    };

    private Context appContext;
    private boolean registered;
    private long nextSeq = 1;
    private long dropped;

    private LogcatCollector() {
    }

    /** Registers the collector's receiver. Safe to call more than once. */
    public synchronized void start(Context context) {
        if (registered || context == null) return;
        appContext = context.getApplicationContext();
        IntentFilter filter = new IntentFilter(ACTION_NEW_DEBUG_LOG);
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                appContext.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED);
            } else {
                appContext.registerReceiver(receiver, filter);
            }
            registered = true;
        } catch (Exception ignored) {
            registered = false;
        }
    }

    public synchronized void stop() {
        if (!registered || appContext == null) return;
        try {
            appContext.unregisterReceiver(receiver);
        } catch (Exception ignored) {
        }
        registered = false;
    }

    public boolean isCollecting() {
        return registered;
    }

    public void addListener(Listener listener) {
        if (listener != null) listeners.addIfAbsent(listener);
    }

    public void removeListener(Listener listener) {
        if (listener != null) listeners.remove(listener);
    }

    /** Parses and stores one raw log line, then notifies live listeners. */
    public void addRaw(String packageName, String raw) {
        if (raw == null) return;
        String capped = raw.length() > MAX_MESSAGE_CHARS ? raw.substring(0, MAX_MESSAGE_CHARS) + "…[truncated]" : raw;

        String date = "";
        String level = "";
        String tag = "";
        String message = capped;
        Matcher matcher = LOG_PATTERN.matcher(capped);
        if (matcher.matches()) {
            date = matcher.group(1).trim();
            level = matcher.group(2).trim();
            tag = matcher.group(3);
            message = matcher.group(4);
        }

        Entry entry;
        synchronized (this) {
            entry = new Entry(nextSeq++, System.currentTimeMillis(), packageName, capped, date, level, tag, message);
            buffer.addLast(entry);
            while (buffer.size() > MAX_ENTRIES) {
                buffer.removeFirst();
                dropped++;
            }
        }

        for (Listener listener : listeners) {
            try {
                listener.onLogEntry(entry);
            } catch (Throwable ignored) {
            }
        }
    }

    /** All entries currently buffered, oldest first. */
    public synchronized List<Entry> all() {
        return new ArrayList<>(buffer);
    }

    public synchronized int size() {
        return buffer.size();
    }

    public synchronized long newestSeq() {
        return nextSeq - 1;
    }

    public synchronized long oldestSeq() {
        Entry first = buffer.peekFirst();
        return first != null ? first.seq : nextSeq;
    }

    public synchronized long droppedCount() {
        return dropped;
    }

    public synchronized void clear() {
        buffer.clear();
    }

    /**
     * Entries newer than {@code sinceSeq}, oldest first, optionally filtered.
     *
     * @param sinceSeq      return entries with seq greater than this; 0 or negative returns everything buffered
     * @param limit         maximum entries to return (the newest ones are kept when there are more)
     * @param minLevel      minimum level as V, D, I, W, E or A; empty or null means everything
     * @param tagFilter     substring match on the tag, case insensitive; empty or null means every tag
     * @param packageFilter substring match on the package name; empty or null means every package
     * @param grep          substring match on the message or the raw line; empty or null means everything
     */
    public synchronized Snapshot fetch(long sinceSeq, int limit, String minLevel, String tagFilter,
                                       String packageFilter, String grep) {
        int minLevelRank = levelRank(minLevel);
        String tag = tagFilter == null ? "" : tagFilter.toLowerCase(Locale.ROOT);
        String pkg = packageFilter == null ? "" : packageFilter.toLowerCase(Locale.ROOT);
        String query = grep == null ? "" : grep.toLowerCase(Locale.ROOT);

        List<Entry> matched = new ArrayList<>();
        for (Entry entry : buffer) {
            if (entry.seq <= sinceSeq) continue;
            if (minLevelRank > 0 && levelRank(entry.level) < minLevelRank) continue;
            if (!tag.isEmpty() && !entry.tag.toLowerCase(Locale.ROOT).contains(tag)) continue;
            if (!pkg.isEmpty() && (entry.packageName == null || !entry.packageName.toLowerCase(Locale.ROOT).contains(pkg)))
                continue;
            if (!query.isEmpty() && !entry.message.toLowerCase(Locale.ROOT).contains(query)
                    && !entry.raw.toLowerCase(Locale.ROOT).contains(query)) continue;
            matched.add(entry);
        }

        if (limit > 0 && matched.size() > limit) {
            matched = new ArrayList<>(matched.subList(matched.size() - limit, matched.size()));
        }
        return new Snapshot(matched, nextSeq, dropped);
    }

    /** Rank of a logcat level; higher is more severe. Unknown levels count as verbose. */
    public static int levelRank(String level) {
        if (level == null) return 0;
        switch (level.toUpperCase(Locale.ROOT)) {
            case "V":
                return 1;
            case "D":
                return 2;
            case "I":
                return 3;
            case "W":
                return 4;
            case "E":
                return 5;
            case "A":
                return 6;
            default:
                return 0;
        }
    }
}
