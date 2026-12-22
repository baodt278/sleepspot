package vn.local.sleepspot.ui;

import static vn.local.sleepspot.core.Lang.tr;
import static vn.local.sleepspot.ui.widget.Ui.*;

import android.app.*;
import android.content.*;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.*;
import android.widget.*;
import vn.local.sleepspot.R;
import vn.local.sleepspot.core.Weather;
import vn.local.sleepspot.data.*;
import vn.local.sleepspot.spotify.Spotify;
import vn.local.sleepspot.ui.widget.*;
import vn.local.sleepspot.weather.Forecast;

/** What is on the screen while the alarm rings. */
public class RingScreen extends Activity implements Ringing.Screen {
    private TextView song, artist;
    private FrameLayout weather;
    private Motion motion;
    private boolean preview;

    /** Shows the screen without ringing; any button closes it. */
    public static void preview(Context c) { c.startActivity(Parts.ringScreen(c).putExtra("preview", true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }

    @Override protected void onCreate(Bundle b) {
        Theme t = apply(this);
        super.onCreate(b);
        preview = getIntent().getBooleanExtra("preview", false) && !Ringing.on;
        if (!preview && !Ringing.on) { finishAndRemoveTask(); return; }
        if (!preview) Ringing.screen = this;
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        // With no PIN set, clear the swipe lock so Spotify can really come to the front and start.
        KeyguardManager k = getSystemService(KeyguardManager.class);
        if (!preview && !k.isKeyguardSecure()) k.requestDismissKeyguard(this, null);

        LinearLayout l = box(this, true);
        l.setGravity(Gravity.CENTER_HORIZONTAL);
        l.setPadding(dp(this, 28), dp(this, 60), dp(this, 28), dp(this, 48));
        // The buttons always keep their place; the clock shrinks when the rest needs room.
        LinearLayout top = box(this, true);
        top.setGravity(Gravity.CENTER);
        int style = Prefs.RING_CLOCK.get(this);
        if (style < 0) style = Prefs.CLOCK.get(this);
        ClockFace face = new ClockFace(this, style, 0, WHITE, 0xB3FFFFFF, WHITE, 0x33000000);
        face.maxHeight = dp(this, ClockFace.height(style) * Prefs.RING_SIZE.get(this) / 100f);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, 0, 1);
        cp.topMargin = dp(this, 14); cp.bottomMargin = dp(this, 14);
        top.addView(face, cp);
        String[] hello = RingLook.greeting(this, preview ? GreetingCard.random() : Ringing.greeting);
        TextView say = text(this, hello[0], 20, WHITE, BOLD);
        say.setGravity(Gravity.CENTER);
        say.setMaxLines(3);
        say.setEllipsize(TextUtils.TruncateAt.END);
        top.addView(say, new LinearLayout.LayoutParams(-2, -2));
        if (!hello[1].isEmpty()) {
            TextView more = Screen.center(text(this, hello[1], 15, 0xD9FFFFFF, BOLD));
            more.setMaxLines(3);
            more.setEllipsize(TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(-2, -2);
            mp.topMargin = dp(this, 6);
            top.addView(more, mp);
        }
        weather = new FrameLayout(this);
        LinearLayout.LayoutParams wp = new LinearLayout.LayoutParams(-2, -2);
        wp.topMargin = dp(this, 18);
        top.addView(weather, wp);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-1, 0, 1);
        tp.bottomMargin = dp(this, 20);
        l.addView(top, tp);
        LinearLayout now = box(this, false);
        now.setBackground(round(this, 20, 0x33000000));
        now.setPadding(dp(this, 16), dp(this, 16), dp(this, 18), dp(this, 16));
        FrameLayout spot = new FrameLayout(this);
        spot.setBackground(round(this, 24, 0x33FFFFFF));
        spot.addView(icon(this, R.drawable.ic_music, WHITE, 24), new FrameLayout.LayoutParams(dp(this, 24), dp(this, 24), Gravity.CENTER));
        now.addView(spot, new LinearLayout.LayoutParams(dp(this, 48), dp(this, 48)));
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
        if (Prefs.RING_SONG.get(this)) l.addView(now, wide(this, 0));
        int snooze = Prefs.SNOOZE.get(this);
        if (snooze > 0) l.addView(pill(this, R.drawable.ic_alarm, tr("ring.snooze_notice", snooze), 0x33FFFFFF, WHITE, v -> send("SNOOZE")), wide(this, 20));
        l.addView(StopView.make(this, Prefs.STOP.get(this), () -> send("STOP")), wide(this, 12));
        int[] bg = RingLook.colors(t, Prefs.RING_BACK.get(this));
        getWindow().setStatusBarColor(bg[0]);
        getWindow().setNavigationBarColor(bg[2]);
        getWindow().getDecorView().setSystemUiVisibility(0);
        FrameLayout all = new FrameLayout(this);
        all.setBackground(RingLook.background(this, t));
        String scene = RingLook.scene(this, null);
        if (!scene.isEmpty()) all.addView(motion = new Motion(this, scene, 0));
        all.addView(l);
        setContentView(all);
        refresh();
    }

    /** The real alarm may start while the preview is open. */
    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); setIntent(i); if (preview) recreate(); }

    @Override protected void onResume() { super.onResume(); TestHands.front = this; }
    @Override protected void onPause() { TestHands.front = null; super.onPause(); }
    private void send(String action) { if (preview) finishAndRemoveTask(); else startService(Parts.alarm(this, action)); }
    /** The song Spotify has now, so the preview looks like the real thing. */
    private String sample() {
        android.media.session.MediaController c = Spotify.session(this);
        return c != null && c.getMetadata() != null ? Spotify.title(c) : tr("ring.sample_song");
    }
    @Override public void close() { finishAndRemoveTask(); }
    @Override public void refresh() {
        String[] s = (preview ? sample() : Ringing.status).split("\n", 2);
        song.setMaxLines(s.length > 1 ? 1 : 2);       // long song names end in …, but a status message is shown whole
        song.setText(s[0]);
        artist.setText(s.length > 1 ? s[1] : "");
        artist.setVisibility(s.length > 1 ? View.VISIBLE : View.GONE);

        Weather.Now now = Forecast.at(this, System.currentTimeMillis());
        if (motion != null) motion.scene(RingLook.scene(this, now));
        weather.removeAllViews();
        if (now != null && Prefs.WEATHER.get(this)) weather.addView(WeatherCard.row(this, now));
        weather.setVisibility(weather.getChildCount() > 0 ? View.VISIBLE : View.GONE);
    }
    @Override public void onBackPressed() { if (preview) finishAndRemoveTask(); /* a real alarm needs snooze or stop */ }
    @Override protected void onDestroy() { if (Ringing.screen == this) Ringing.screen = null; super.onDestroy(); }
}
