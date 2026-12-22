package vn.local.sleepspot.update;

import static vn.local.sleepspot.core.Lang.tr;

import android.app.*;
import android.app.job.*;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.util.Log;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;
import org.json.*;
import vn.local.sleepspot.R;
import vn.local.sleepspot.core.Release;
import vn.local.sleepspot.data.*;

/** Looks for a newer release on GitHub, downloads and checks it, then hands it to the system installer. */
public final class Updater {
    static final String REPO = "baodt278/sleepspot";
    private static final long MAX_BYTES = 50_000_000;
    private static final int JOB = 1, NOTE = 2;
    private static final long EVERY = 6 * 3600_000L;

    /** A few times a day in the background, while automatic updates are on. */
    public static void schedule(Context c) {
        JobScheduler s = c.getSystemService(JobScheduler.class);
        if (!Prefs.AUTO_UPDATE.get(c)) s.cancel(JOB);
        else if (s.getPendingJob(JOB) == null || s.getPendingJob(JOB).getIntervalMillis() != EVERY) s.schedule(new JobInfo.Builder(JOB, Parts.updateJob(c))
                .setPeriodic(EVERY).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPersisted(true).build());
    }

    /** The newest version there is. Asks the web page, because the API answers only 60 times an hour for a whole home network. */
    private static String latest() throws IOException {
        HttpURLConnection h = connect("https://github.com/" + REPO + "/releases/latest");
        h.setInstanceFollowRedirects(false);
        h.setRequestMethod("HEAD");
        String v = Release.tag(h.getHeaderField("Location"));
        h.disconnect();
        if (v.isEmpty()) throw new IOException("no latest release");
        return v;
    }

    /** True when a newer release is downloaded and has passed every check. found hears its version before the download. Blocking. */
    public static synchronized boolean fetch(Context c, Consumer<String> found) throws IOException, JSONException {
        String newest = latest();
        Prefs.UPDATE_AT.set(c, System.currentTimeMillis());
        if (!Release.newer(newest, installed(c).versionName)) { file(c).delete(); return false; }
        if (ready(c) != null && newest.equals(Prefs.UPDATE_NAME.get(c))) return true;
        found.accept(newest);
        JSONObject r;
        try (InputStream in = open("https://api.github.com/repos/" + REPO + "/releases/latest")) { r = new JSONObject(new String(read(in, 2_000_000), StandardCharsets.UTF_8)); }
        String version = r.getString("tag_name").replaceFirst("^v", "");
        if (!Release.newer(version, installed(c).versionName)) return false;

        JSONArray assets = r.getJSONArray("assets");
        JSONObject apk = null;
        for (int i = 0; i < assets.length(); i++) if (assets.getJSONObject(i).getString("name").endsWith(".apk")) apk = assets.getJSONObject(i);
        if (apk == null) return false;           // release still being prepared
        String url = apk.getString("browser_download_url");
        if (!url.startsWith("https://github.com/" + REPO + "/")) throw new IOException("unexpected address");
        byte[] b;
        try (InputStream in = open(url)) { b = read(in, MAX_BYTES); }
        if (!Release.intact(apk.optString("digest"), b)) throw new IOException("checksum does not match");
        File part = new File(c.getFilesDir(), "update.part");
        try (OutputStream out = new FileOutputStream(part)) { out.write(b); }
        if (check(c, part) == null) { part.delete(); throw new IOException("not a newer build signed with the same key"); }
        if (!part.renameTo(file(c))) throw new IOException("cannot save");
        Prefs.UPDATE_NOTES.put(Prefs.UPDATE_NAME.put(Prefs.of(c).edit(), version), r.optString("body")).apply();
        Log.i(Parts.TAG, "update " + version + " downloaded and checked");
        return true;
    }

    public static File file(Context c) { return new File(c.getFilesDir(), "update.apk"); }

    /** The downloaded update, checked again, or null. */
    public static PackageInfo ready(Context c) {
        File f = file(c);
        if (!f.exists()) return null;
        PackageInfo i = check(c, f);
        if (i == null) f.delete();               // already installed, or damaged
        return i;
    }

    /** Same app, same signing key, higher version. Android checks the key again when installing. */
    @SuppressWarnings("deprecation")
    private static PackageInfo check(Context c, File f) {
        PackageInfo n = c.getPackageManager().getPackageArchiveInfo(f.getPath(), PackageManager.GET_SIGNATURES), me = installed(c);
        return n != null && c.getPackageName().equals(n.packageName) && n.getLongVersionCode() > me.getLongVersionCode()
                && n.signatures != null && n.signatures.length > 0 && java.util.Arrays.equals(n.signatures, me.signatures) ? n : null;
    }

    @SuppressWarnings("deprecation")
    public static PackageInfo installed(Context c) {
        try { return c.getPackageManager().getPackageInfo(c.getPackageName(), PackageManager.GET_SIGNATURES); }
        catch (PackageManager.NameNotFoundException e) { throw new IllegalStateException(e); }
    }

    private static HttpURLConnection connect(String url) throws IOException {
        HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
        h.setConnectTimeout(10_000); h.setReadTimeout(20_000);
        h.setRequestProperty("User-Agent", "SleepSpot");
        return h;
    }
    private static InputStream open(String url) throws IOException {
        HttpURLConnection h = connect(url);
        if (h.getResponseCode() != 200) throw new IOException("HTTP " + h.getResponseCode());
        return h.getInputStream();
    }
    private static byte[] read(InputStream in, long max) throws IOException {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        byte[] b = new byte[16384];
        for (int n; (n = in.read(b)) > 0; ) { o.write(b, 0, n); if (o.size() > max) throw new IOException("too large"); }
        return o.toByteArray();
    }
    public static void install(Context c) {
        if (ready(c) == null) return;
        c.startActivity(new Intent(Intent.ACTION_VIEW)
                .setDataAndType(Uri.parse("content://" + c.getPackageName() + ".update/update.apk"), "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK));
    }

    /** Takes the notification below away. */
    public static void quiet(Context c) { c.getSystemService(NotificationManager.class).cancel(NOTE); }

    /** From the daily job: a quiet notification that opens the app. */
    public static void announce(Context c) {
        Languages.use(c);
        NotificationManager n = c.getSystemService(NotificationManager.class);
        n.createNotificationChannel(new NotificationChannel("update", tr("update.channel"), NotificationManager.IMPORTANCE_LOW));
        n.notify(NOTE, new Notification.Builder(c, "update").setSmallIcon(R.drawable.ic_moon).setAutoCancel(true)
                .setContentTitle(tr("update.notice", Prefs.UPDATE_NAME.get(c)))
                .setContentText(tr("update.notice_note"))
                .setContentIntent(PendingIntent.getActivity(c, 7, Parts.main(c), 0)).build());
    }
}
