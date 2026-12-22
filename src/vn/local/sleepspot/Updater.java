package vn.local.sleepspot;

import static vn.local.sleepspot.Ui.*;

import android.app.*;
import android.app.job.*;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.util.Log;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.json.*;

/** Looks for a newer release on GitHub, downloads and checks it, then hands it to the system installer. */
final class Updater {
    static final String REPO = "baodt278/sleepspot";
    private static final long EVERY = 6 * 3600_000L, MAX_BYTES = 50_000_000;
    private static final int JOB = 1, NOTE = 2;
    private static boolean busy;
    private static int result;          // 0 none yet, 1 up to date, 2 update ready, 3 failed; result of the last check, for the Settings tab
    private static String offered;      // do not ask twice about one version while the app stays open

    static boolean auto(Context c) { return Alarms.prefs(c).getBoolean("autoUpdate", true); }

    static String state(Context c) {
        return tr("Phiên bản ", "Version ") + installed(c).versionName + (busy ? tr(" · Đang kiểm tra…", " · Checking…") : result == 0 ? "" : " · " + (result == 1 ? tr("Đây là bản mới nhất", "Up to date")
                : result == 2 ? tr("Có bản mới", "Update ready") : tr("Không kiểm tra được, thử lại sau", "Could not check, try again later")));
    }

    /** Once a day in the background, while automatic updates are on. */
    static void schedule(Context c) {
        JobScheduler s = c.getSystemService(JobScheduler.class);
        if (!auto(c)) s.cancel(JOB);
        else if (s.getPendingJob(JOB) == null) s.schedule(new JobInfo.Builder(JOB, new ComponentName(c, UpdateJob.class))
                .setPeriodic(24 * 3600_000L).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPersisted(true).build());
    }

    /** Called whenever the app comes to the front. */
    static void onOpen(MainActivity a) {
        if (!auto(a) || AlarmService.ringing) return;
        long at = Alarms.next(a), now = System.currentTimeMillis();
        if (at > now && at - now < 10 * 60_000L) return;        // not right before the alarm
        if (ready(a) != null) offer(a, false);
        else if (Math.abs(now - Alarms.prefs(a).getLong("updAt", 0)) > EVERY) check(a, false);
    }

    static void check(MainActivity a, boolean asked) {
        if (busy) return;
        busy = true;
        if (asked) a.render();
        Context app = a.getApplicationContext();
        new Thread(() -> {
            int m;
            try { m = fetch(app) ? 2 : 1; }
            catch (Exception e) { Log.w(AlarmService.TAG, "update", e); m = 3; }
            int done = m;
            a.runOnUiThread(() -> {
                busy = false;
                result = done;
                if (a.isDestroyed()) return;
                if (a.tab == 3) a.render();
                if (a.hasWindowFocus() && ready(app) != null) offer(a, asked);
            });
        }).start();
    }

    /** True when a newer release is downloaded and has passed every check. Blocking. */
    static synchronized boolean fetch(Context c) throws IOException, JSONException {
        SharedPreferences p = Alarms.prefs(c);
        JSONObject r;
        try (InputStream in = open("https://api.github.com/repos/" + REPO + "/releases/latest")) { r = new JSONObject(new String(read(in, 2_000_000), StandardCharsets.UTF_8)); }
        p.edit().putLong("updAt", System.currentTimeMillis()).apply();
        String version = r.getString("tag_name").replaceFirst("^v", "");
        if (!newer(version, installed(c).versionName)) { file(c).delete(); return false; }
        if (ready(c) != null && version.equals(p.getString("updName", ""))) return true;

        JSONArray assets = r.getJSONArray("assets");
        JSONObject apk = null;
        for (int i = 0; i < assets.length(); i++) if (assets.getJSONObject(i).getString("name").endsWith(".apk")) apk = assets.getJSONObject(i);
        if (apk == null) return false;           // release still being prepared
        String url = apk.getString("browser_download_url");
        if (!url.startsWith("https://github.com/" + REPO + "/")) throw new IOException("unexpected address");
        byte[] b;
        try (InputStream in = open(url)) { b = read(in, MAX_BYTES); }
        String want = apk.optString("digest");
        if (want.startsWith("sha256:") && !want.equalsIgnoreCase("sha256:" + sha256(b))) throw new IOException("checksum does not match");
        File part = new File(c.getFilesDir(), "update.part");
        try (OutputStream out = new FileOutputStream(part)) { out.write(b); }
        if (check(c, part) == null) { part.delete(); throw new IOException("not a newer build signed with the same key"); }
        if (!part.renameTo(file(c))) throw new IOException("cannot save");
        p.edit().putString("updName", version).putString("updNotes", r.optString("body")).apply();
        Log.i(AlarmService.TAG, "update " + version + " downloaded and checked");
        return true;
    }

    static File file(Context c) { return new File(c.getFilesDir(), "update.apk"); }

    private static PackageInfo ready(Context c) {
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
    private static PackageInfo installed(Context c) {
        try { return c.getPackageManager().getPackageInfo(c.getPackageName(), PackageManager.GET_SIGNATURES); }
        catch (PackageManager.NameNotFoundException e) { throw new IllegalStateException(e); }
    }

    static boolean newer(String a, String b) {
        String[] x = a.split("\\."), y = b.split("\\.");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int d = part(x, i) - part(y, i);
            if (d != 0) return d > 0;
        }
        return false;
    }
    private static int part(String[] v, int i) {
        String s = i < v.length ? v[i].replaceAll("\\D.*", "") : "";
        return s.isEmpty() || s.length() > 8 ? 0 : Integer.parseInt(s);
    }

    private static InputStream open(String url) throws IOException {
        HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
        h.setConnectTimeout(10_000); h.setReadTimeout(20_000);
        h.setRequestProperty("User-Agent", "SleepSpot");
        if (h.getResponseCode() != 200) throw new IOException("HTTP " + h.getResponseCode());
        return h.getInputStream();
    }
    private static byte[] read(InputStream in, long max) throws IOException {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        byte[] b = new byte[16384];
        for (int n; (n = in.read(b)) > 0; ) { o.write(b, 0, n); if (o.size() > max) throw new IOException("too large"); }
        return o.toByteArray();
    }
    private static String sha256(byte[] b) {
        try {
            StringBuilder s = new StringBuilder();
            for (byte x : MessageDigest.getInstance("SHA-256").digest(b)) s.append(String.format("%02x", x));
            return s.toString();
        } catch (java.security.NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }

    /** Release notes hold Vietnamese, then a line with ---, then English. */
    private static String notes(Context c) {
        String[] s = Alarms.prefs(c).getString("updNotes", "").replace("\r", "").split("\n---+\n");
        return s[EN && s.length > 1 ? 1 : 0].replaceAll("(?m)^#+ *", "").replaceAll("(?m)^[-*] ", "• ").replaceAll("\\*\\*|`", "").trim();
    }

    private static void offer(MainActivity a, boolean asked) {
        String version = Alarms.prefs(a).getString("updName", "");
        if (!asked && version.equals(offered)) return;
        offered = version;
        a.getSystemService(NotificationManager.class).cancel(NOTE);
        LinearLayout c = box(a, true);
        Dialog d = a.sheet(c);
        c.addView(text(a, tr("Có bản mới ", "New version ") + version, 20, TEXT, BOLD));
        c.addView(text(a, tr("Đã tải xong. Cài đè lên, giữ nguyên cài đặt của bạn.", "Downloaded. It installs over this one and keeps your settings."), 14, DIM, BOLD), wide(a, 6));
        ScrollView s = new ScrollView(a);
        s.addView(text(a, notes(a), 14, TEXT, android.graphics.Typeface.DEFAULT));
        c.addView(s, new LinearLayout.LayoutParams(-1, dp(a, 200)));
        ((LinearLayout.LayoutParams) s.getLayoutParams()).topMargin = dp(a, 14);
        a.buttons(c, d, tr("Cài bản mới", "Install"), true, () -> install(a));
        d.show();
    }

    static void install(Context c) {
        if (ready(c) == null) return;
        c.startActivity(new Intent(Intent.ACTION_VIEW)
                .setDataAndType(Uri.parse("content://" + c.getPackageName() + ".update/update.apk"), "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK));
    }

    /** From the daily job: a quiet notification that opens the app. */
    static void announce(Context c) {
        lang(c);
        NotificationManager n = c.getSystemService(NotificationManager.class);
        n.createNotificationChannel(new NotificationChannel("update", tr("Bản cập nhật", "Updates"), NotificationManager.IMPORTANCE_LOW));
        n.notify(NOTE, new Notification.Builder(c, "update").setSmallIcon(R.drawable.ic_moon).setAutoCancel(true)
                .setContentTitle(tr("SleepSpot có bản mới ", "SleepSpot update ") + Alarms.prefs(c).getString("updName", ""))
                .setContentText(tr("Đã tải xong, chạm để cài", "Downloaded, tap to install"))
                .setContentIntent(PendingIntent.getActivity(c, 7, new Intent(c, MainActivity.class), 0)).build());
    }
}
