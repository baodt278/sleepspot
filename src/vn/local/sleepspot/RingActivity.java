package vn.local.sleepspot;

import static vn.local.sleepspot.Ui.*;

import android.app.*;
import android.content.*;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.*;
import android.widget.*;

public class RingActivity extends Activity {
    static RingActivity current;
    private TextView song, artist;
    private boolean preview;

    /** Shows the screen without ringing; any button closes it. */
    static void preview(Context c) { c.startActivity(new Intent(c, RingActivity.class).putExtra("preview", true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }

    @Override protected void onCreate(Bundle b) {
        Theme t = apply(this);
        super.onCreate(b);
        preview = getIntent().getBooleanExtra("preview", false) && !AlarmService.ringing;
        if (!preview && !AlarmService.ringing) { finishAndRemoveTask(); return; }
        if (!preview) current = this;
        SharedPreferences p = Alarms.prefs(this);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        // With no PIN set, clear the swipe lock so Spotify can really come to the front and start.
        KeyguardManager k = getSystemService(KeyguardManager.class);
        if (!preview && !k.isKeyguardSecure()) k.requestDismissKeyguard(this, null);

        LinearLayout l = box(this, true);
        l.setGravity(Gravity.CENTER_HORIZONTAL);
        l.setPadding(dp(this, 28), dp(this, 60), dp(this, 28), dp(this, 48));
        l.setBackground(RingLook.background(this, t));
        // The buttons always keep their place; the clock shrinks when the rest needs room.
        LinearLayout top = box(this, true);
        top.setGravity(Gravity.CENTER_HORIZONTAL);
        if (p.getBoolean("ringMoon", true)) top.addView(icon(this, R.drawable.ic_moon, WHITE, 48));
        int style = p.getInt("ringClock", -1);
        if (style < 0) style = p.getInt("clock", 0);
        ClockFace face = new ClockFace(this, style, 0, WHITE, 0xB3FFFFFF, WHITE, 0x33000000);
        face.maxHeight = dp(this, ClockFace.height(style) * p.getInt("ringSize", 125) / 100f);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, 0, 1);
        cp.topMargin = dp(this, 14); cp.bottomMargin = dp(this, 14);
        top.addView(face, cp);
        String hello = p.getString("ringText", "");
        TextView say = text(this, hello.isEmpty() ? RingLook.hello(this) : hello, 20, WHITE, BOLD);
        say.setGravity(Gravity.CENTER);
        say.setMaxLines(3);
        say.setEllipsize(TextUtils.TruncateAt.END);
        top.addView(say, new LinearLayout.LayoutParams(-2, -2));
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-1, 0, 1);
        tp.bottomMargin = dp(this, 20);
        l.addView(top, tp);
        LinearLayout now = box(this, false);
        now.setBackground(round(this, 20, 0x33000000));
        now.setPadding(dp(this, 18), dp(this, 18), dp(this, 18), dp(this, 18));
        now.addView(icon(this, R.drawable.ic_music, WHITE, 28));
        LinearLayout names = box(this, true);
        names.setPadding(dp(this, 16), 0, 0, 0);
        song = text(this, "", 17, WHITE, BOLD);
        song.setEllipsize(TextUtils.TruncateAt.END);
        artist = text(this, "", 14, 0xCCFFFFFF, BOLD);
        artist.setSingleLine(true);
        artist.setEllipsize(TextUtils.TruncateAt.END);
        names.addView(song);
        names.addView(artist);
        now.addView(names, new LinearLayout.LayoutParams(0, -2, 1));
        if (p.getBoolean("ringSong", true)) l.addView(now, wide(this, 0));
        int snooze = Alarms.snooze(this);
        if (snooze > 0) l.addView(pill(this, tr("Báo lại sau " + snooze + " phút", "Snooze " + snooze + " min"), 0x33FFFFFF, WHITE, v -> send("SNOOZE")), wide(this, 20));
        TextView stop = pill(this, tr("Tắt báo thức", "Stop alarm"), WHITE, 0xFF1A1A2E, v -> send("STOP"));
        stop.setTextSize(19);
        l.addView(stop, wide(this, 12));
        int[] bg = RingLook.colors(t, p.getInt("ringBack", 0));
        getWindow().setStatusBarColor(bg[0]);
        getWindow().setNavigationBarColor(bg[2]);
        getWindow().getDecorView().setSystemUiVisibility(0);
        setContentView(l);
        refresh();
    }

    /** The real alarm may start while the preview is open. */
    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); setIntent(i); if (preview) recreate(); }

    @Override protected void onResume() { super.onResume(); TestHands.front = this; }
    @Override protected void onPause() { TestHands.front = null; super.onPause(); }
    private void send(String action) { if (preview) finishAndRemoveTask(); else startService(new Intent(this, AlarmService.class).setAction(action)); }
    /** The song Spotify has now, so the preview looks like the real thing. */
    private String sample() {
        android.media.session.MediaController c = AlarmService.spotify(this);
        return c != null && c.getMetadata() != null ? AlarmService.title(c) : tr("Tên bài hát\nCa sĩ", "Song name\nArtist");
    }
    void refresh() {
        String[] s = (preview ? sample() : AlarmService.status).split("\n", 2);
        song.setMaxLines(s.length > 1 ? 1 : 2);       // long song names end in …, but a status message is shown whole
        song.setText(s[0]);
        artist.setText(s.length > 1 ? s[1] : "");
        artist.setVisibility(s.length > 1 ? View.VISIBLE : View.GONE);
    }
    @Override public void onBackPressed() { if (preview) finishAndRemoveTask(); /* a real alarm needs snooze or stop */ }
    @Override protected void onDestroy() { if (current == this) current = null; super.onDestroy(); }
}
