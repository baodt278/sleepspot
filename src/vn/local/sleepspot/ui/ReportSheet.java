package vn.local.sleepspot.ui;

import static vn.local.sleepspot.core.Lang.tr;
import static vn.local.sleepspot.ui.widget.Ui.*;

import android.app.Dialog;
import android.content.*;
import android.content.pm.*;
import android.graphics.Typeface;
import android.media.AudioManager;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.widget.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import vn.local.sleepspot.R;
import vn.local.sleepspot.alarm.Alarms;
import vn.local.sleepspot.data.*;
import vn.local.sleepspot.spotify.*;
import vn.local.sleepspot.update.Updater;

/** What the app did lately and what phone it runs on, to look at and to send. Nothing leaves the phone from here by itself. */
final class ReportSheet {
    private static final int LINES = 40_000;        // letters of the journal: weeks of normal use

    static void show(Screen a) {
        LinearLayout c = box(a, true);
        Dialog d = a.sheet(c);
        Tiles.header(a, c, R.drawable.ic_bug, tr("report.title"), tr("report.note"));
        EditText what = a.field(tr("report.what"), "");
        what.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        what.setSingleLine(false);
        what.setMinLines(2);
        what.setMaxLines(4);
        what.setGravity(Gravity.TOP);
        c.addView(what, wide(a, 14));

        String facts = facts(a);
        TextView t = text(a, facts, 11, DIM, Typeface.MONOSPACE);
        t.setPadding(dp(a, 14), dp(a, 12), dp(a, 14), dp(a, 12));
        ScrollView all = new ScrollView(a);
        all.setBackground(round(a, 14, BG));
        all.addView(t);
        LinearLayout.LayoutParams p = wide(a, 10);
        p.height = dp(a, 200);
        p.weight = 1;                    // gives way to the keyboard
        c.addView(all, p);
        Tiles.tip(a, c, tr("report.inside"), DIM);

        LinearLayout r = box(a, false);
        r.addView(a.small(tr("report.copy"), v -> { copy(a, what, facts); toast(a, tr("report.copied")); }), new LinearLayout.LayoutParams(0, -2, 2));
        LinearLayout.LayoutParams right = new LinearLayout.LayoutParams(0, -2, 3);
        right.leftMargin = dp(a, 10);
        r.addView(a.small(tr("report.github"), v -> {
            copy(a, what, facts);
            toast(a, tr("report.github_note"));
            open(a, new Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/" + Updater.REPO + "/issues/new")));
        }), right);
        c.addView(r, wide(a, 12));
        a.buttons(c, d, tr("report.share"), false, () -> share(a, what, facts));
        d.show();
    }

    private static String whole(EditText what, String facts) {
        String s = what.getText().toString().trim();
        return s.isEmpty() ? facts : s + "\n\n" + facts;
    }
    private static void copy(Screen a, EditText what, String facts) {
        a.getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("SleepSpot", whole(what, facts)));
    }

    /** As a file: too long for a message. */
    private static void share(Screen a, EditText what, String facts) {
        try { Files.write(Journal.report(a).toPath(), whole(what, facts).getBytes(StandardCharsets.UTF_8)); }
        catch (IOException e) { Journal.warn("report", e); return; }
        Uri u = Uri.parse("content://" + a.getPackageName() + ".report/SleepSpot-report.txt");
        Intent i = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_STREAM, u)
                .putExtra(Intent.EXTRA_SUBJECT, "SleepSpot " + Updater.installed(a).versionName).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        i.setClipData(ClipData.newRawUri("", u));
        open(a, Intent.createChooser(i, null));
    }

    private static void open(Screen a, Intent i) {
        try { a.startActivity(i); } catch (ActivityNotFoundException e) { toast(a, tr("report.no_app")); }
    }
    private static void toast(Screen a, String s) { Toast.makeText(a, s, Toast.LENGTH_LONG).show(); }

    /** For whoever looks for the fault, so always in English. */
    private static String facts(Screen a) {
        PackageInfo me = Updater.installed(a);
        AudioManager am = a.getSystemService(AudioManager.class);
        String spotify = "not installed";
        try { spotify = a.getPackageManager().getPackageInfo("com.spotify.music", 0).versionName; } catch (PackageManager.NameNotFoundException e) { /* said above */ }
        long at = Alarms.next(a);
        return "SleepSpot " + me.versionName + " (" + me.getLongVersionCode() + "), " + Journal.time(System.currentTimeMillis())
                + "\nPhone: " + Build.MANUFACTURER + " " + Build.MODEL + ", Android " + Build.VERSION.RELEASE + ", " + Build.DISPLAY
                + "\nSpotify: " + spotify + ", state " + Spotify.state(a)
                + "\nAllowed: notifications " + SettingsTab.notifications(a) + ", over other apps " + Settings.canDrawOverlays(a)
                + ", battery " + a.getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(a.getPackageName())
                + (Xiaomi.is() ? "\nXiaomi: autostart " + Xiaomi.allows(a, Xiaomi.AUTOSTART) + ", on lock screen " + Xiaomi.allows(a, Xiaomi.ON_LOCK) + ", pop-ups " + Xiaomi.allows(a, Xiaomi.POP_UP) : "")
                + "\nSecure lock: " + Preload.secure(a) + ", network: " + Net.kind(a)
                + "\nVolume: music " + volume(am, AudioManager.STREAM_MUSIC) + ", alarm " + volume(am, AudioManager.STREAM_ALARM)
                + "\nPlaylists: " + Playlists.enabled(a).size() + " on of " + Playlists.all(a).size()
                + "\nAlarm: " + (at == 0 ? "none" : Journal.time(at))
                + "\n\n--- settings\n" + Journal.settings(a) + "\n--- journal\n" + Journal.read(LINES);
    }
    private static String volume(AudioManager am, int stream) { return am.getStreamVolume(stream) + "/" + am.getStreamMaxVolume(stream); }
}
