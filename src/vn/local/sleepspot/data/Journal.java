package vn.local.sleepspot.data;

import android.content.*;
import android.util.Log;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.*;

/**
 * What the app did lately, kept on the phone so the user can send it when something goes wrong. Nothing is ever sent by
 * itself. The user's own words and places never get in.
 */
public final class Journal {
    private static final int MOST = 96 * 1024;
    /** Settings whose words may be shown; of all other texts only that they changed. */
    private static final Set<String> OPEN = new HashSet<>(Arrays.asList("lang", "theme", "cardMotion", "ringMotion", "loadUri"));
    private static final Set<String> DULL = new HashSet<>(Arrays.asList("placeLooked", "weatherAt", "weatherData", "updAt", "updName", "updNotes", "helloLast"));
    private static final Set<String> TIMES = new HashSet<>(Arrays.asList("at", "loadAt", "missed"));
    private static final ExecutorService out = Executors.newSingleThreadExecutor();
    private static Path file;
    // Android itself holds it only weakly
    private static final SharedPreferences.OnSharedPreferenceChangeListener changes = (p, key) -> {
        if (key != null && !DULL.contains(key)) note("set " + key + " = " + shown(key, p.getAll().get(key)));
    };

    private Journal() {}

    /** Once, when the app's process starts. */
    public static void start(Context c, String version) {
        file = c.getFilesDir().toPath().resolve("journal.txt");
        out.execute(Journal::trim);
        note("--- started " + version);
        Prefs.of(c).registerOnSharedPreferenceChangeListener(changes);
        Thread.UncaughtExceptionHandler usual = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> {
            StringWriter w = new StringWriter();
            e.printStackTrace(new PrintWriter(w));
            append(line("CRASH in " + t.getName() + "\n" + w));       // at once: there is no later
            if (usual != null) usual.uncaughtException(t, e);
        });
    }

    public static void note(String what) {
        Log.i(Parts.TAG, what);
        String l = line(what);
        if (file != null) out.execute(() -> append(l));
    }
    public static void warn(String what, Throwable e) {
        note(what + ": " + e);
    }

    /** The last lines, at most this many letters. Not for a moment when time matters. */
    public static String read(int most) {
        try {
            String s = out.submit(() -> file == null || !Files.exists(file) ? "" : new String(Files.readAllBytes(file), StandardCharsets.UTF_8)).get(2, TimeUnit.SECONDS);
            return s.length() <= most ? s : s.substring(s.indexOf('\n', s.length() - most) + 1);
        } catch (Exception e) { return "journal: " + e; }
    }

    /** The one report that can be shared, see ReportProvider. */
    public static File report(Context c) { return new File(c.getCacheDir(), "report.txt"); }

    /** All settings that were ever changed, one in a line. */
    public static String settings(Context c) {
        StringBuilder s = new StringBuilder();
        for (Map.Entry<String, ?> e : new TreeMap<>(Prefs.of(c).getAll()).entrySet())
            if (!DULL.contains(e.getKey()) && !e.getKey().matches("(open|p)_.*")) s.append(e.getKey()).append('=').append(shown(e.getKey(), e.getValue())).append('\n');
        return s.toString();
    }
    private static String shown(String key, Object v) {
        if (v == null) return "(removed)";
        if (v instanceof String && !OPEN.contains(key)) return "(" + ((String) v).length() + " letters)";
        return TIMES.contains(key) && v instanceof Long && (Long) v != 0 ? time((Long) v) : v.toString();
    }

    public static String time(long at) { return new SimpleDateFormat("MM-dd HH:mm:ss", Locale.US).format(new Date(at)); }
    private static String line(String what) { return time(System.currentTimeMillis()) + "  " + what + "\n"; }
    private static synchronized void append(String l) {
        try { Files.write(file, l.getBytes(StandardCharsets.UTF_8), StandardOpenOption.CREATE, StandardOpenOption.APPEND); }
        catch (IOException e) { Log.w(Parts.TAG, "journal", e); }
    }
    private static void trim() {
        try {
            if (!Files.exists(file) || Files.size(file) < MOST) return;
            byte[] b = Files.readAllBytes(file);
            Files.write(file, Arrays.copyOfRange(b, b.length - MOST / 2, b.length));
        } catch (IOException e) { Log.w(Parts.TAG, "journal", e); }
    }
}
