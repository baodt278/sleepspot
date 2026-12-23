package vn.local.sleepspot.alarm;

import static vn.local.sleepspot.core.Lang.tr;

import android.app.*;
import android.content.*;
import android.media.*;
import android.media.session.MediaController;
import android.os.*;
import android.view.KeyEvent;
import java.util.*;
import vn.local.sleepspot.R;
import vn.local.sleepspot.core.*;
import vn.local.sleepspot.data.*;
import vn.local.sleepspot.spotify.*;
import vn.local.sleepspot.weather.Forecast;

/** Rings: starts Spotify, watches that it is really audible, and falls back to the system alarm tone. */
public class RingService extends Service {
    private static final int SILENCE_LIMIT = 12, GIVE_UP = 20 * 60;

    private final Handler h = new Handler(Looper.getMainLooper());
    private PowerManager.WakeLock wake;
    private MediaPlayer tone;
    private String uri;
    private int last = -2, sec, silent, tries, oldVolume = -1, oldAlarm = -1, volume;
    private final Calling calling = new Calling();
    private boolean raise, loud, heard, linked, fixed, ready;      // ready: Spotify already holds the playlist

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent i, int flags, int id) {
        String a = i == null ? null : i.getAction();
        if ("RING".equals(a)) ring();
        else if ("SNOOZE".equals(a)) { finish(); Alarms.set(this, System.currentTimeMillis() + Math.max(1, Prefs.SNOOZE.get(this)) * 60_000L); }
        else finish();
        return START_NOT_STICKY;
    }

    private void ring() {
        Languages.use(this);
        startForeground(1, notification());
        if (Ringing.on) return;
        Ringing.on = true;
        if (Prefs.RING_HELLO.get(this).equals(Greeting.RANDOM)) {
            Ringing.greeting = Greeting.random(new Random(), Calendar.getInstance().get(Calendar.HOUR_OF_DAY), Prefs.HELLO_LAST.get(this));
            Prefs.HELLO_LAST.set(this, Ringing.greeting);
        }
        Journal.note("ring, network " + Net.kind(this) + ", locked=" + locked());
        Backup.quiet();
        Net.wakeAlone(this);
        TrialPlay.stop();
        Preload.stop(this);                  // gives the volume back before it is remembered below
        String loaded = Preload.ready(this, Alarms.next(this));
        Prefs.AT.set(this, 0L);
        Prefs.MISSED.set(this, 0L);
        wake = getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "sleepspot:ring");
        wake.acquire((GIVE_UP + 60) * 1000L);

        AudioManager am = getSystemService(AudioManager.class);
        oldVolume = am.getStreamVolume(AudioManager.STREAM_MUSIC);
        int max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
        raise = Prefs.RAISE.get(this);
        volume = raise ? Math.max(1, max * Prefs.VOLUME.get(this) / 100) : oldVolume;
        am.setStreamVolume(AudioManager.STREAM_MUSIC, 0, 0);       // until the new song plays, see shuffle()

        uri = Ringing.testUri != null ? Ringing.testUri : loaded != null ? loaded : Playlists.random(this);
        ready = Ringing.testUri == null && loaded != null;
        fixed = Ringing.testUri != null || ready;                  // the app has promised this playlist
        Ringing.testUri = null;
        say(tr("ring.opening_spotify"));
        try { startActivity(Parts.ringScreen(this).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }
        catch (Exception e) { Journal.warn("ring screen", e); }
        h.post(tick);
        // The saved forecast is on the screen already; this only makes it newer, and never holds up the alarm
        Forecast.refresh(this, 30 * 60_000L, () -> { if (Ringing.screen != null) Ringing.screen.refresh(); });
    }

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            MediaController c = Spotify.session(RingService.this);
            boolean on = Spotify.playing(RingService.this, c);
            int state = Spotify.state(RingService.this);
            if (state != last) Journal.note(sec + "s Spotify state " + state + ", network " + Net.kind(RingService.this));
            last = state;
            if (on) {
                silent = 0;
                if (!heard) {
                    heard = true;
                    Journal.note("Spotify audible after " + sec + "s, linked=" + linked);
                    if (c != null) shuffle(c); else loud(null);
                    if (linked) h.postDelayed(RingService.this::bringBack, 800);
                }
                if (loud) { stopTone(); say(Spotify.title(c)); }
            } else {
                silent++;
                // Only a ":play" link really switches playlist; Spotify ignores playFromUri and resumes the old
                // queue on play(). A freshly started Spotify also drops the first link, hence the retries.
                if (!heard) {
                    if (locked()) resume(c);
                    else if (!Loading.busy(state) && calling.next(sec, Ringing.front, c != null)) openLink();
                    else if (linked && c != null && !Loading.busy(state) && (ready || !Net.offline(RingService.this))) {
                        tries++;             // seconds in which it did nothing at all
                        if (tries == 6 && ready) { Journal.note(sec + "s play"); c.getTransportControls().play(); }
                        else if (tries == 6 || tries == 15 || tries == 24) relink(c, state);
                    }
                }
                if (tone == null && silent >= (heard ? SILENCE_LIMIT : Prefs.FALLBACK.get(RingService.this))) startTone();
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
     * and next, so the song comes from whatever it had last. Without a network it can stay "connecting" for good and not
     * hear play at all, while the play button of a headset gets through; so the ways take turns.
     */
    private void resume(MediaController c) {
        if (c == null) {
            if (sec % 8 == 1) { Journal.note(sec + "s locked, play button"); Spotify.playButton(this); }
        } else if (tries % 3 == 0) {
            int way = tries / 3 % 3;
            Journal.note(sec + "s locked, play " + way);
            if (way == 0) c.getTransportControls().play(); else if (way == 1) Spotify.playButton(this); else Spotify.playButton(c);
            tries++;
        } else tries++;
    }

    /** Spotify always starts with the song it had last. Shuffle and skip while still muted, so only the new song is heard. */
    private void shuffle(MediaController c) {
        String old = Spotify.title(c);
        Spotify.shuffleOn(c);
        h.postDelayed(() -> {
            c.getTransportControls().skipToNext();
            waitForNew(c, old, 0);
        }, 700);
    }

    private void waitForNew(MediaController c, String old, int n) {
        // Four seconds at most: hearing the old song is better than hearing nothing.
        if (n >= 27 || Spotify.playing(this, c) && !old.equals(Spotify.title(c))) loud(c);
        else h.postDelayed(() -> waitForNew(c, old, n + 1), 150);
    }

    private void loud(MediaController c) {
        loud = true;
        stopTone();                          // it may have started before Spotify was ready
        getSystemService(AudioManager.class).setStreamVolume(AudioManager.STREAM_MUSIC, volume, 0);
        Journal.note("volume up on " + Spotify.title(c).replace("\n", " - "));
        say(Spotify.title(c));
    }

    /** Spotify ignores the link of the playlist it already holds paused; another one may also just be gone. */
    private void relink(MediaController c, int state) {
        String other = tries > 6 && !fixed ? Playlists.other(this, uri) : uri;
        if (tries > 6 && other.equals(uri) && state == Loading.PAUSED) { Journal.note(sec + "s play"); c.getTransportControls().play(); return; }
        uri = other;
        calling.opened(sec, Ringing.front);
        openLink();
    }

    private void openLink() {
        linked = true;
        Journal.note(sec + "s open " + uri + (Ringing.front ? "" : ", alarm screen not in front"));
        view(uri + ":play");
        if (tone != null) h.postDelayed(() -> { if (!heard) bringBack(); }, 6000);      // awake already: the stop button must be in reach
    }

    private void view(String link) {
        if (locked()) return;
        Intent i = Spotify.link(link);
        try { if (Ringing.screen != null) Ringing.screen.startActivity(i); else startActivity(i); }
        catch (Exception e) { Journal.warn("open link", e); }
    }

    private void bringBack() {
        try { startActivity(Parts.ringScreen(this).addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)); }
        catch (Exception e) { Journal.warn("bring back", e); }
    }

    private void startTone() {
        Journal.note("fallback tone, own song=" + Backup.own(this) + ", alarm screen in front=" + Ringing.front);
        if (linked && !Ringing.front) bringBack();
        AudioManager am = getSystemService(AudioManager.class);
        if (raise && oldAlarm < 0) {             // the tone has its own volume, which may well be at zero
            oldAlarm = am.getStreamVolume(AudioManager.STREAM_ALARM);
            am.setStreamVolume(AudioManager.STREAM_ALARM, Math.max(1, am.getStreamMaxVolume(AudioManager.STREAM_ALARM)
                    * Prefs.VOLUME.get(this) / 100), 0);
        }
        tone = Backup.start(this);
        boolean offline = Net.offline(this);
        if (Backup.ownPlays) say(Prefs.BACKUP_NAME.get(this) + "\n" + (offline ? tr("ring.offline_short") : tr("ring.no_spotify_short")));
        else say(offline ? tr("ring.offline") : tr("ring.no_spotify"));
    }

    private void stopTone() { if (tone != null) { tone.release(); tone = null; } }

    private void say(String s) {
        Ringing.status = s;
        if (Ringing.screen != null) Ringing.screen.refresh();
    }

    private void finish() {
        Journal.note("ring ends after " + sec + "s");
        h.removeCallbacksAndMessages(null);
        if (Ringing.on) {
            MediaController c = Spotify.session(RingService.this);
            AudioManager am = getSystemService(AudioManager.class);
            if (c != null) c.getTransportControls().pause();
            else if (am.isMusicActive()) {
                am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PAUSE));
                am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PAUSE));
            }
            if (oldVolume >= 0) am.setStreamVolume(AudioManager.STREAM_MUSIC, oldVolume, 0);
            if (oldAlarm >= 0) am.setStreamVolume(AudioManager.STREAM_ALARM, oldAlarm, 0);
        }
        Ringing.on = false;
        stopTone();
        if (wake != null && wake.isHeld()) wake.release();
        if (Ringing.screen != null) Ringing.screen.close();
        stopForeground(true);
        stopSelf();
    }

    private Notification notification() {
        NotificationChannel ch = new NotificationChannel("ring", tr("app.tab_alarm"), NotificationManager.IMPORTANCE_HIGH);
        ch.setSound(null, null);
        ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        getSystemService(NotificationManager.class).createNotificationChannel(ch);
        PendingIntent full = PendingIntent.getActivity(this, 3, Parts.ringScreen(this), 0);
        int snooze = Prefs.SNOOZE.get(this);
        Notification.Builder n = new Notification.Builder(this, "ring")
                .setSmallIcon(R.drawable.ic_alarm)
                .setContentTitle(tr("ring.notice")).setContentText(tr("ring.notice_note"))
                .setCategory(Notification.CATEGORY_ALARM).setVisibility(Notification.VISIBILITY_PUBLIC)
                .setOngoing(true).setContentIntent(full).setFullScreenIntent(full, true);
        if (snooze > 0) n.addAction(action(tr("ring.snooze", snooze), "SNOOZE", 4));
        // A one-tap stop here would get around a harder way to stop; tapping the notification opens the alarm screen.
        if (Prefs.STOP.get(this) == StopWay.TAP) n.addAction(action(tr("ring.stop"), "STOP", 5));
        return n.build();
    }

    private Notification.Action action(String label, String act, int code) {
        return new Notification.Action.Builder(null, label, PendingIntent.getService(this, code,
                Parts.alarm(this, act), 0)).build();
    }
}
