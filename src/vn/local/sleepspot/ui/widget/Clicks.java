package vn.local.sleepspot.ui.widget;

import static vn.local.sleepspot.core.Lang.tr;

import android.content.*;
import android.media.*;
import android.net.Uri;
import java.io.*;
import java.util.*;
import org.json.JSONObject;
import vn.local.sleepspot.data.*;

/** Click sounds for the time wheels and sliders: built-in sets plus files the user adds. They follow the system volume. */
public final class Clicks {
    public static final String KEY = "sounds";
    private static final int MAX_MS = 3000;
    private static final String[] BUILT_IN = {"gear", "clock", "wood", "drop", "safe", "type"};
    private static SoundPool pool;
    private static int tick, lock;
    private static String loaded;
    private static long last;
    public static int played;               // read by TestHands only

    public static List<JSONObject> all(Context c) {
        if (!Store.exists(c, KEY)) restore(c);
        return Store.load(c, KEY);
    }
    public static void restore(Context c) {
        List<JSONObject> l = Store.load(c, KEY);
        for (String b : BUILT_IN) if (Store.find(l, b) == null) l.add(Store.item("id", b, "name", ""));
        Store.save(c, KEY, l);
    }
    public static boolean complete(Context c) {
        List<JSONObject> l = all(c);
        for (String b : BUILT_IN) if (Store.find(l, b) == null) return false;
        return true;
    }

    public static String name(JSONObject o) {
        String n = o.optString("name");
        for (String b : BUILT_IN) if (n.isEmpty() && b.equals(o.optString("id"))) return tr("sound." + b);
        return n;
    }

    /** The chosen sound, or the first one left; "" when the list is empty. */
    public static String chosen(Context c) {
        List<JSONObject> l = all(c);
        String id = Prefs.SOUND.get(c);
        return Store.find(l, id) != null ? id : l.isEmpty() ? "" : l.get(0).optString("id");
    }

    public static void load(Context c) { load(c, null); }

    private static void load(Context c, Runnable ready) {
        String id = chosen(c);
        if (id.equals(loaded)) { if (ready != null) ready.run(); return; }
        if (pool != null) pool.release();
        pool = new SoundPool.Builder().setMaxStreams(8).setAudioAttributes(new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build();
        loaded = id; tick = lock = 0;
        if (id.isEmpty()) return;
        int[] left = {id.startsWith("file_") ? 1 : 2};
        pool.setOnLoadCompleteListener((p, s, status) -> { if (--left[0] == 0 && ready != null) ready.run(); });
        if (id.startsWith("file_")) tick = lock = pool.load(file(c, id).getPath(), 1);
        else {
            tick = pool.load(c, c.getResources().getIdentifier(id + "_tick", "raw", c.getPackageName()), 1);
            lock = pool.load(c, c.getResources().getIdentifier(id + "_lock", "raw", c.getPackageName()), 1);
        }
    }

    public static void choose(Context c, String id) {
        Prefs.SOUND.set(c, id);
        preview(c);
    }

    /** Four teeth and the lock, so the set can be judged. */
    public static void preview(Context c) {
        android.os.Handler h = new android.os.Handler();
        load(c, () -> {
            for (int i = 0; i < 4; i++) h.postDelayed(() -> tick(c, 1), i * 110);
            h.postDelayed(() -> lock(c), 520);
        });
    }

    /** One tooth. rate shifts the pitch: heavier wheels sound lower. */
    public static void tick(Context c, float rate) { tick(c, rate, .8f); }
    public static void tick(Context c, float rate, float volume) {
        long now = System.nanoTime();
        if (now - last < 22_000_000L) return;       // a fast spin would otherwise turn into a buzz
        last = now;
        if (tick != 0 && Prefs.CLICKS.get(c) && pool.play(tick, volume, volume, 1, 0, rate * (0.97f + (now % 7) * 0.01f)) != 0) played++;
    }
    public static void lock(Context c) { if (lock != 0 && Prefs.CLICKS.get(c)) pool.play(lock, .9f, .9f, 2, 0, lock == tick ? 0.8f : 1); }

    private static File file(Context c, String id) { return new File(c.getFilesDir(), id); }

    /** Copies a picked file in. Returns an error to show, or null. */
    public static String add(Context c, Uri from) {
        String id = "file_" + System.currentTimeMillis(), name = tr("sounds.new_sound");
        File f = file(c, id);
        try (android.database.Cursor q = c.getContentResolver().query(from, new String[]{android.provider.OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (q != null && q.moveToFirst() && q.getString(0) != null) name = q.getString(0).replaceFirst("\\.[A-Za-z0-9]{2,4}$", "");
        } catch (Exception keepDefault) { /* the name is only a suggestion */ }
        MediaMetadataRetriever m = new MediaMetadataRetriever();
        try {
            m.setDataSource(c, from);                 // check before copying, so a long song is not copied for nothing
            String ms = m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
            if (ms == null) return tr("sounds.not_audio");
            if (Long.parseLong(ms) > MAX_MS) return tr("sounds.too_long");
            try (InputStream in = c.getContentResolver().openInputStream(from); OutputStream out = new FileOutputStream(f)) {
                byte[] b = new byte[8192];
                for (int n; (n = in.read(b)) > 0; ) out.write(b, 0, n);
            }
        } catch (Exception e) {
            android.util.Log.w(Parts.TAG, "add sound", e);
            f.delete();
            return tr("sounds.unreadable");
        } finally { try { m.release(); } catch (IOException ignored) { /* nothing left to free */ } }
        List<JSONObject> l = all(c);
        l.add(0, Store.item("id", id, "name", name));
        Store.save(c, KEY, l);
        choose(c, id);
        return null;
    }

    public static void remove(Context c, String id) {
        Store.remove(c, KEY, id);
        if (id.startsWith("file_")) file(c, id).delete();
        load(c);
    }
}
