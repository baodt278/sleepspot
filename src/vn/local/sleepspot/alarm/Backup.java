package vn.local.sleepspot.alarm;

import static vn.local.sleepspot.core.Lang.tr;

import android.content.Context;
import android.database.Cursor;
import android.media.*;
import android.net.Uri;
import android.os.*;
import android.provider.OpenableColumns;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import vn.local.sleepspot.data.*;

/** What rings when Spotify stays silent: a song of the user's, copied in so it cannot go missing, or the phone's own alarm. */
public final class Backup {
    private static final long MOST = 60L << 20;       // bytes
    private static final int PREVIEW = 12_000;
    private static final Handler h = new Handler(Looper.getMainLooper());
    private static MediaPlayer sample;
    static boolean ownPlays;         // whether the last start() came down to the user's song

    private Backup() {}

    /** A song was picked once; it stays when the user goes back to the phone's own sound. */
    public static boolean there(Context c) { return !Prefs.BACKUP_NAME.get(c).isEmpty() && file(c).exists(); }
    public static boolean own(Context c) { return Prefs.BACKUP_OWN.get(c) && there(c); }
    private static File file(Context c) { return new File(c.getFilesDir(), "backup"); }

    /** Playing already, on the alarm's volume. A song that does not play gives way to the phone's sounds. Null when nothing plays. */
    static MediaPlayer start(Context c) {
        List<Uri> all = new ArrayList<>();
        boolean own = own(c);
        if (own) all.add(Uri.fromFile(file(c)));
        for (int type : new int[]{RingtoneManager.TYPE_ALARM, RingtoneManager.TYPE_RINGTONE}) all.add(RingtoneManager.getDefaultUri(type));
        for (Uri u : all) {
            MediaPlayer p = new MediaPlayer();
            try {
                p.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build());
                p.setDataSource(c, u);
                p.setLooping(true);
                p.prepare();
                p.start();
                ownPlays = own && u == all.get(0);
                return p;
            } catch (Exception e) { Journal.warn("backup " + all.indexOf(u), e); p.release(); }
        }
        return null;
    }

    /** Copies a picked song in. Returns an error to show, or null. Not for the main thread. */
    public static String add(Context c, Uri from) {
        File part = new File(c.getFilesDir(), "backup.part");
        String name = "";
        MediaMetadataRetriever m = new MediaMetadataRetriever();
        try {
            try (InputStream in = c.getContentResolver().openInputStream(from); OutputStream out = new FileOutputStream(part)) {
                byte[] b = new byte[1 << 16];
                long all = 0;
                for (int n; (n = in.read(b)) > 0; out.write(b, 0, n)) if ((all += n) > MOST) return tr("alarm.backup_too_big");
            }
            m.setDataSource(part.getPath());
            if (m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO) == null) return tr("sounds.not_audio");
            String title = m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE);
            name = title != null && !title.trim().isEmpty() ? title.trim().replaceAll("\\s+", " ") : called(c, from);
            MediaPlayer p = new MediaPlayer();           // the only sure way to know that this phone can play it
            try { p.setDataSource(part.getPath()); p.prepare(); } finally { p.release(); }
            Files.move(part.toPath(), file(c).toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception e) {
            Journal.note("backup song: " + e.getClass().getSimpleName());
            return tr("sounds.unreadable");
        } finally {
            part.delete();
            try { m.release(); } catch (IOException ignored) { /* nothing left to free */ }
        }
        Prefs.BACKUP_NAME.set(c, name);
        Prefs.BACKUP_OWN.set(c, true);
        return null;
    }
    private static String called(Context c, Uri from) {
        try (Cursor q = c.getContentResolver().query(from, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (q != null && q.moveToFirst() && q.getString(0) != null) return q.getString(0).replaceFirst("\\.[A-Za-z0-9]{2,4}$", "");
        } catch (Exception e) { /* any name will do */ }
        return tr("alarm.backup_song");
    }

    // ---- to hear it in the settings ----

    public static boolean previewing() { return sample != null; }
    /** Plays it for a few seconds; ended runs when that is over on its own. */
    public static void preview(Context c, Runnable ended) {
        quiet();
        if (!Ringing.on) sample = start(c);
        h.postDelayed(() -> { quiet(); ended.run(); }, PREVIEW);
    }
    public static void quiet() {
        h.removeCallbacksAndMessages(null);
        if (sample != null) sample.release();
        sample = null;
    }
}
