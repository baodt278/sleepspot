package vn.local.sleepspot.alarm

import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.session.MediaController
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.view.KeyEvent
import java.util.Calendar
import java.util.Random
import vn.local.sleepspot.R
import vn.local.sleepspot.core.Calling
import vn.local.sleepspot.core.Greeting
import vn.local.sleepspot.core.Loading
import vn.local.sleepspot.core.SleepPlan
import vn.local.sleepspot.core.StopWay
import vn.local.sleepspot.core.tr
import vn.local.sleepspot.data.Journal
import vn.local.sleepspot.data.Languages
import vn.local.sleepspot.data.Parts
import vn.local.sleepspot.data.Prefs
import vn.local.sleepspot.data.Ringing
import vn.local.sleepspot.data.service
import vn.local.sleepspot.spotify.Net
import vn.local.sleepspot.spotify.Playlists
import vn.local.sleepspot.spotify.Preload
import vn.local.sleepspot.spotify.Spotify
import vn.local.sleepspot.spotify.TrialPlay
import vn.local.sleepspot.weather.Forecast

/** Rings: starts Spotify, watches that it is really audible, and falls back to the system alarm tone. */
open class RingService : Service() {
    private val h = Handler(Looper.getMainLooper())
    private val calling = Calling()
    private var wake: PowerManager.WakeLock? = null
    private var tone: MediaPlayer? = null
    private var uri = ""
    private var last = -2
    private var sec = 0
    private var silent = 0
    private var tries = 0
    private var oldVolume = -1
    private var oldAlarm = -1
    private var volume = 0
    private var raise = false
    private var loud = false
    private var heard = false
    private var linked = false
    private var fixed = false
    private var ready = false            // Spotify already holds the playlist

    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(i: Intent?, flags: Int, id: Int): Int {
        when (i?.action) {
            "RING" -> ring()
            "SNOOZE" -> { finish(); Alarms.set(this, System.currentTimeMillis() + maxOf(1, Prefs.SNOOZE[this]) * SleepPlan.MIN) }
            else -> finish()
        }
        return START_NOT_STICKY
    }

    private fun ring() {
        Languages.use(this)
        startForeground(1, notification())
        if (Ringing.on) return
        Ringing.on = true
        if (Prefs.RING_HELLO[this] == Greeting.RANDOM) {
            Ringing.greeting = Greeting.random(Random(), Calendar.getInstance().get(Calendar.HOUR_OF_DAY), Prefs.HELLO_LAST[this])
            Prefs.HELLO_LAST[this] = Ringing.greeting
        }
        Journal.note("ring, network ${Net.kind(this)}, locked=${locked()}")
        Backup.quiet()
        Net.wakeAlone(this)
        TrialPlay.stop()
        Preload.stop(this)               // gives the volume back before it is remembered below
        val loaded = Preload.ready(this, Alarms.next(this))
        Prefs.AT[this] = 0L
        Prefs.MISSED[this] = 0L
        wake = service<PowerManager>().newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "sleepspot:ring").also { it.acquire((GIVE_UP + 60) * 1000L) }

        val am = service<AudioManager>()
        oldVolume = am.getStreamVolume(AudioManager.STREAM_MUSIC)
        raise = Prefs.RAISE[this]
        volume = if (raise) share(am, AudioManager.STREAM_MUSIC) else oldVolume
        am.setStreamVolume(AudioManager.STREAM_MUSIC, 0, 0)            // until the new song plays, see shuffle()

        val test = Ringing.testUri
        uri = test ?: loaded ?: Playlists.random(this)
        ready = test == null && loaded != null
        fixed = test != null || ready                                  // the app has promised this playlist
        Ringing.testUri = null
        say(tr("ring.opening_spotify"))
        try { startActivity(Parts.ringScreen(this).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        catch (e: Exception) { Journal.warn("ring screen", e) }
        h.post(::tick)
        // The saved forecast is on the screen already; this only makes it newer, and never holds up the alarm
        Forecast.refresh(this, 30 * SleepPlan.MIN) { Ringing.screen?.refresh() }
    }

    /** The chosen part of the loudest this phone can do. */
    private fun share(am: AudioManager, stream: Int) = maxOf(1, am.getStreamMaxVolume(stream) * Prefs.VOLUME[this] / 100)

    private fun tick() {
        val c = Spotify.session(this)
        val state = Spotify.state(this)
        if (state != last) Journal.note("${sec}s Spotify state $state, network ${Net.kind(this)}")
        last = state
        if (Spotify.playing(this, c)) {
            silent = 0
            if (!heard) {
                heard = true
                Journal.note("Spotify audible after ${sec}s, linked=$linked")
                if (c != null) shuffle(c) else loud(null)
                if (linked) h.postDelayed(::bringBack, 800)
            }
            if (loud) { stopTone(); say(Spotify.title(c)) }
        } else {
            silent++
            if (!heard) ask(c, state)
            if (tone == null && silent >= (if (heard) SILENCE_LIMIT else Prefs.FALLBACK[this])) startTone()
        }
        if (++sec > GIVE_UP) finish() else h.postDelayed(::tick, 1000)
    }

    /**
     * Only a ":play" link really switches playlist; Spotify ignores playFromUri and resumes the old queue on play(). A
     * freshly started Spotify also drops the first link, hence the retries.
     */
    private fun ask(c: MediaController?, state: Int) {
        if (locked()) resume(c)
        else if (Loading.busy(state)) return
        else if (calling.next(sec, Ringing.front, c != null)) openLink()
        else if (linked && c != null && (ready || !Net.offline(this))) {
            tries++                      // seconds in which it did nothing at all
            if (tries == 6 && ready) { Journal.note("${sec}s play"); c.transportControls.play() }
            else if (tries == 6 || tries == 15 || tries == 24) relink(c, state)
        }
    }

    /** A PIN, pattern or fingerprint lock is on the screen right now. */
    private fun locked(): Boolean = service<KeyguardManager>().let { it.isKeyguardSecure && it.isKeyguardLocked }

    /**
     * Behind a secure lock Spotify's screen cannot open: trying only hides the alarm screen under the lock, and the
     * link never plays. Spotify also ignores every remote command that names a playlist. It does obey play, shuffle
     * and next, so the song comes from whatever it had last. Without a network it can stay "connecting" for good and not
     * hear play at all, while the play button of a headset gets through; so the ways take turns.
     */
    private fun resume(c: MediaController?) {
        if (c == null) {
            if (sec % 8 == 1) { Journal.note("${sec}s locked, play button"); Spotify.playButton(this) }
            return
        }
        if (tries % 3 == 0) {
            val way = tries / 3 % 3
            Journal.note("${sec}s locked, play $way")
            when (way) { 0 -> c.transportControls.play(); 1 -> Spotify.playButton(this); else -> Spotify.playButton(c) }
        }
        tries++
    }

    /** Spotify always starts with the song it had last. Shuffle and skip while still muted, so only the new song is heard. */
    private fun shuffle(c: MediaController) {
        val old = Spotify.title(c)
        Spotify.shuffleOn(c)
        h.postDelayed({
            c.transportControls.skipToNext()
            waitForNew(c, old, 0)
        }, 700)
    }

    private fun waitForNew(c: MediaController, old: String, n: Int) {
        // Four seconds at most: hearing the old song is better than hearing nothing.
        if (n >= 27 || Spotify.playing(this, c) && old != Spotify.title(c)) loud(c)
        else h.postDelayed({ waitForNew(c, old, n + 1) }, 150)
    }

    private fun loud(c: MediaController?) {
        loud = true
        stopTone()                       // it may have started before Spotify was ready
        service<AudioManager>().setStreamVolume(AudioManager.STREAM_MUSIC, volume, 0)
        Journal.note("volume up on " + Spotify.title(c).replace("\n", " - "))
        say(Spotify.title(c))
    }

    /** Spotify ignores the link of the playlist it already holds paused; another one may also just be gone. */
    private fun relink(c: MediaController, state: Int) {
        val other = if (tries > 6 && !fixed) Playlists.other(this, uri) else uri
        if (tries > 6 && other == uri && state == Loading.PAUSED) { Journal.note("${sec}s play"); c.transportControls.play(); return }
        uri = other
        calling.opened(sec, Ringing.front)
        openLink()
    }

    private fun openLink() {
        linked = true
        Journal.note("${sec}s open $uri" + if (Ringing.front) "" else ", alarm screen not in front")
        val i = Spotify.link("$uri:play")
        try { Ringing.screen?.startActivity(i) ?: startActivity(i) } catch (e: Exception) { Journal.warn("open link", e) }
        if (tone != null) h.postDelayed({ if (!heard) bringBack() }, 6000)         // awake already: the stop button must be in reach
    }

    private fun bringBack() {
        try { startActivity(Parts.ringScreen(this).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)) }
        catch (e: Exception) { Journal.warn("bring back", e) }
    }

    private fun startTone() {
        Journal.note("fallback tone, own song=${Backup.own(this)}, alarm screen in front=${Ringing.front}")
        if (linked && !Ringing.front) bringBack()
        val am = service<AudioManager>()
        if (raise && oldAlarm < 0) {     // the tone has its own volume, which may well be at zero
            oldAlarm = am.getStreamVolume(AudioManager.STREAM_ALARM)
            am.setStreamVolume(AudioManager.STREAM_ALARM, share(am, AudioManager.STREAM_ALARM), 0)
        }
        tone = Backup.start(this)
        val offline = Net.offline(this)
        say(if (Backup.ownPlays) Prefs.BACKUP_NAME[this] + "\n" + if (offline) tr("ring.offline_short") else tr("ring.no_spotify_short")
            else if (offline) tr("ring.offline") else tr("ring.no_spotify"))
    }

    private fun stopTone() { tone?.release(); tone = null }

    private fun say(s: String) {
        Ringing.status = s
        Ringing.screen?.refresh()
    }

    private fun finish() {
        Journal.note("ring ends after ${sec}s")
        h.removeCallbacksAndMessages(null)
        if (Ringing.on) {
            val c = Spotify.session(this)
            val am = service<AudioManager>()
            if (c != null) c.transportControls.pause()
            else if (am.isMusicActive) for (a in listOf(KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP)) am.dispatchMediaKeyEvent(KeyEvent(a, KeyEvent.KEYCODE_MEDIA_PAUSE))
            if (oldVolume >= 0) am.setStreamVolume(AudioManager.STREAM_MUSIC, oldVolume, 0)
            if (oldAlarm >= 0) am.setStreamVolume(AudioManager.STREAM_ALARM, oldAlarm, 0)
        }
        Ringing.on = false
        stopTone()
        wake?.takeIf { it.isHeld }?.release()
        Ringing.screen?.close()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun notification(): Notification {
        val ch = NotificationChannel("ring", tr("app.tab_alarm"), NotificationManager.IMPORTANCE_HIGH)
        ch.setSound(null, null)
        ch.lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        service<NotificationManager>().createNotificationChannel(ch)
        val full = PendingIntent.getActivity(this, 3, Parts.ringScreen(this), 0)
        val snooze = Prefs.SNOOZE[this]
        val n = Notification.Builder(this, "ring")
            .setSmallIcon(R.drawable.ic_alarm)
            .setContentTitle(tr("ring.notice")).setContentText(tr("ring.notice_note"))
            .setCategory(Notification.CATEGORY_ALARM).setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOngoing(true).setContentIntent(full).setFullScreenIntent(full, true)
        if (snooze > 0) n.addAction(action(tr("ring.snooze", snooze), "SNOOZE", 4))
        // A one-tap stop here would get around a harder way to stop; tapping the notification opens the alarm screen.
        if (Prefs.STOP[this] == StopWay.TAP) n.addAction(action(tr("ring.stop"), "STOP", 5))
        return n.build()
    }

    private fun action(label: String, act: String, code: Int) =
        Notification.Action.Builder(null, label, PendingIntent.getService(this, code, Parts.alarm(this, act), 0)).build()

    private companion object {
        const val SILENCE_LIMIT = 12     // seconds
        const val GIVE_UP = 20 * 60      // seconds
    }
}
