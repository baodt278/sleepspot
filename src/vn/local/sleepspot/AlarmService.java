package vn.local.sleepspot;

import android.app.*;
import android.content.*;
import android.media.*;
import android.media.session.*;
import android.net.Uri;
import android.os.*;
import android.util.Log;
import android.view.KeyEvent;

/** Rings: starts Spotify, watches that it is really audible, and falls back to the system alarm tone. */
public class AlarmService extends Service {
    static final String SPOTIFY = "com.spotify.music";
    static final String TAG = "SleepSpot";
    static boolean ringing;
    static String status = "";
    static String testUri;      // set only by TestReceiver

    private static final int FALLBACK_AFTER = 60, SILENCE_LIMIT = 12, GIVE_UP = 20 * 60;

    private final Handler h = new Handler(Looper.getMainLooper());
    private PowerManager.WakeLock wake;
    private MediaPlayer tone;
    private String uri;
    private int sec, silent, tries, oldVolume = -1;
    private boolean heard, linked, fixed;

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent i, int flags, int id) {
        String a = i == null ? null : i.getAction();
        if ("RING".equals(a)) ring();
        else if ("SNOOZE".equals(a)) { finish(); Alarms.set(this, System.currentTimeMillis() + Math.max(1, Alarms.snooze(this)) * 60_000L); }
        else finish();
        return START_NOT_STICKY;
    }

    private void ring() {
        Ui.lang(this);
        startForeground(1, notification());
        if (ringing) return;
        ringing = true;
        Preload.stop(this);                  // gives the volume back before it is remembered below
        String loaded = Preload.ready(this, Alarms.next(this));
        Alarms.prefs(this).edit().remove("at").apply();
        wake = getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "sleepspot:ring");
        wake.acquire((GIVE_UP + 60) * 1000L);

        AudioManager am = getSystemService(AudioManager.class);
        oldVolume = am.getStreamVolume(AudioManager.STREAM_MUSIC);
        int max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
        int pct = Alarms.prefs(this).getInt("vol", 70);
        am.setStreamVolume(AudioManager.STREAM_MUSIC, Math.max(1, max * pct / 100), 0);

        uri = testUri != null ? testUri : loaded != null ? loaded : Playlists.random(this);
        fixed = testUri != null;
        testUri = null;
        say(Ui.tr("Đang mở Spotify…", "Opening Spotify…"));
        try { startActivity(new Intent(this, RingActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }
        catch (Exception e) { Log.w(TAG, "ring screen", e); }
        h.post(tick);
    }

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            MediaController c = spotify(AlarmService.this);
            boolean on = playing(AlarmService.this, c);
            if (on) {
                silent = 0;
                if (!heard) {
                    heard = true;
                    Log.i(TAG, "Spotify audible after " + sec + "s, linked=" + linked);
                    if (c != null) h.postDelayed(AlarmService.this::shuffle, 500);
                    if (linked) h.postDelayed(AlarmService.this::bringBack, 800);
                }
                stopTone();
                say(title(c));
            } else {
                silent++;
                // Only a ":play" link really switches playlist; Spotify ignores playFromUri and resumes the old
                // queue on play(). A freshly started Spotify also drops the first link, hence the retries.
                if (!heard) {
                    if (locked()) resume(c);
                    else if (sec >= 1 && !linked || (c == null && sec == 40)) openLink();
                    else if (c != null) {
                        tries++;
                        if (tries == 6 || tries == 15 || tries == 24) relink();
                        else if (tries == 32) { Log.i(TAG, sec + "s play"); c.getTransportControls().play(); }
                    }
                }
                if (tone == null && silent >= (heard ? SILENCE_LIMIT : FALLBACK_AFTER)) startTone();
            }
            if (++sec > GIVE_UP) finish(); else h.postDelayed(this, 1000);
        }
    };

    /** A PIN, pattern or fingerprint lock is on the screen right now. */
    private boolean locked() {
        KeyguardManager k = getSystemService(KeyguardManager.class);
        return k.isKeyguardSecure() && k.isKeyguardLocked();
    }

    /**
     * Behind a secure lock Spotify's screen cannot open: trying only hides the alarm screen under the lock, and the
     * link never plays. Spotify also ignores every remote command that names a playlist. It does obey play, shuffle
     * and next, so the song comes from whatever it had last.
     */
    private void resume(MediaController c) {
        if (c == null) {
            if (sec % 8 == 1) { Log.i(TAG, sec + "s locked, play button"); PrepareReceiver.play(this); }
        } else if (tries++ % 3 == 0) {
            Log.i(TAG, sec + "s locked, play");
            c.getTransportControls().play();
        }
    }

    /** Shuffle on, then skip, so it is not always the first track. */
    private void shuffle() {
        MediaController c = spotify(AlarmService.this);
        if (c == null) return;
        shuffleOn(c);
        h.postDelayed(() -> { if (ringing) c.getTransportControls().skipToNext(); }, 1200);
    }

    static void shuffleOn(MediaController c) {
        Bundle b = new Bundle();
        b.putInt("android.support.v4.media.session.action.ARGUMENT_SHUFFLE_MODE", 1);
        c.getTransportControls().sendCustomAction("android.support.v4.media.session.action.SET_SHUFFLE_MODE", b);
    }

    /** Reopening the page Spotify already shows does nothing, so leave it first. */
    private void relink() {
        if (tries > 6 && !fixed) uri = Playlists.random(this);   // maybe this playlist is the problem
        view("spotify:collection:tracks");
        h.postDelayed(() -> { if (ringing && !heard) openLink(); }, 1500);
    }

    private void openLink() {
        linked = true;
        Log.i(TAG, sec + "s open " + uri);
        view(uri + ":play");
    }

    private void view(String link) {
        if (locked()) return;
        Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(link)).setPackage(SPOTIFY)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try { (RingActivity.current != null ? RingActivity.current : this).startActivity(i); }
        catch (Exception e) { Log.w(TAG, "open link", e); }
    }

    private void bringBack() {
        try { startActivity(new Intent(this, RingActivity.class).addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)); }
        catch (Exception e) { Log.w(TAG, "bring back", e); }
    }

    static MediaController spotify(Context x) {
        try {
            for (MediaController c : x.getSystemService(MediaSessionManager.class)
                    .getActiveSessions(new ComponentName(x, MediaAccess.class)))
                if (SPOTIFY.equals(c.getPackageName())) return c;
        } catch (SecurityException noAccess) { /* works without it, only less random */ }
        return null;
    }

    static boolean playing(Context x, MediaController c) {
        if (c == null) return x.getSystemService(AudioManager.class).isMusicActive();
        PlaybackState s = c.getPlaybackState();
        return s != null && s.getState() == PlaybackState.STATE_PLAYING;
    }

    static String title(MediaController c) {
        MediaMetadata m = c == null ? null : c.getMetadata();
        if (m == null) return Ui.tr("Đang phát từ Spotify", "Playing from Spotify");
        return m.getString(MediaMetadata.METADATA_KEY_TITLE) + "\n" + m.getString(MediaMetadata.METADATA_KEY_ARTIST);
    }

    private void startTone() {
        Log.w(TAG, "fallback tone");
        say(Ui.tr("Spotify không phát được, dùng chuông mặc định", "Spotify did not start, using the default alarm"));
        for (int type : new int[]{RingtoneManager.TYPE_ALARM, RingtoneManager.TYPE_RINGTONE}) {
            MediaPlayer p = new MediaPlayer();
            try {
                p.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build());
                p.setDataSource(this, RingtoneManager.getDefaultUri(type));
                p.setLooping(true);
                p.prepare();
                p.start();
                tone = p;
                return;
            } catch (Exception e) { Log.w(TAG, "tone " + type, e); p.release(); }
        }
    }

    private void stopTone() { if (tone != null) { tone.release(); tone = null; } }

    private void say(String s) {
        status = s;
        if (RingActivity.current != null) RingActivity.current.refresh();
    }

    private void finish() {
        h.removeCallbacksAndMessages(null);
        if (ringing) {
            MediaController c = spotify(AlarmService.this);
            AudioManager am = getSystemService(AudioManager.class);
            if (c != null) c.getTransportControls().pause();
            else if (am.isMusicActive()) {
                am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PAUSE));
                am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PAUSE));
            }
            if (oldVolume >= 0) am.setStreamVolume(AudioManager.STREAM_MUSIC, oldVolume, 0);
        }
        ringing = false;
        stopTone();
        if (wake != null && wake.isHeld()) wake.release();
        if (RingActivity.current != null) RingActivity.current.finishAndRemoveTask();
        stopForeground(true);
        stopSelf();
    }

    private Notification notification() {
        NotificationChannel ch = new NotificationChannel("ring", Ui.tr("Báo thức", "Alarm"), NotificationManager.IMPORTANCE_HIGH);
        ch.setSound(null, null);
        ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        getSystemService(NotificationManager.class).createNotificationChannel(ch);
        PendingIntent full = PendingIntent.getActivity(this, 3, new Intent(this, RingActivity.class), 0);
        int snooze = Alarms.snooze(this);
        Notification.Builder n = new Notification.Builder(this, "ring")
                .setSmallIcon(R.drawable.ic_alarm)
                .setContentTitle(Ui.tr("Đến giờ dậy", "Time to wake up")).setContentText(Ui.tr("Chạm để mở báo thức", "Tap to open the alarm"))
                .setCategory(Notification.CATEGORY_ALARM).setVisibility(Notification.VISIBILITY_PUBLIC)
                .setOngoing(true).setContentIntent(full).setFullScreenIntent(full, true);
        if (snooze > 0) n.addAction(action(Ui.tr("Báo lại " + snooze + " phút", "Snooze " + snooze + " min"), "SNOOZE", 4));
        // A one-tap stop here would get around a harder way to stop; tapping the notification opens the alarm screen.
        if (StopView.chosen(this) == StopView.TAP) n.addAction(action(Ui.tr("Tắt", "Stop"), "STOP", 5));
        return n.build();
    }

    private Notification.Action action(String label, String act, int code) {
        return new Notification.Action.Builder(null, label, PendingIntent.getService(this, code,
                new Intent(this, AlarmService.class).setAction(act), 0)).build();
    }
}
