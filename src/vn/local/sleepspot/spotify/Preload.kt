package vn.local.sleepspot.spotify

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import vn.local.sleepspot.core.tr
import vn.local.sleepspot.data.Parts
import vn.local.sleepspot.data.Prefs
import vn.local.sleepspot.data.Ringing
import vn.local.sleepspot.data.Store
import vn.local.sleepspot.data.service

/**
 * A locked phone cannot switch Spotify to another playlist, but it can go on with what Spotify already has. So on phones
 * with a secure lock the playlist is chosen when the alarm is set: Spotify opens muted, starts it, and is paused again.
 */
object Preload {
    // Saved numbers; the other ways to end are in Attempt.
    private const val BUSY = 1
    private const val IN_USE = 4
    private const val SOON = 60_000L     // too close to the alarm to begin
    private val h = Handler(Looper.getMainLooper())
    private var now: Attempt? = null     // non-null while working
    private var waiting = false          // the volume is about to be given back
    /** Set while the app is on the screen: draws it anew. */
    var front: (() -> Unit)? = null

    fun secure(c: Context): Boolean = c.service<KeyguardManager>().isKeyguardSecure
    fun wanted(c: Context): Boolean = secure(c) && Prefs.PRELOAD[c]

    /** Lets Spotify start in the background while the user is still picking a time. */
    fun warm(c: Context) {
        if (wanted(c) && now == null && !Ringing.on && Spotify.session(c) == null) c.sendBroadcast(Parts.prepare(c))
    }

    /** For the alarm that was just set. anyway: the user asked for it, even if that stops the music Spotify is playing. */
    fun start(any: Context, anyway: Boolean = false) {
        val c = any.applicationContext
        val at = Prefs.AT[c]
        now?.let { save(c, at, it.uri, BUSY); return }                 // only the time was changed
        Prefs.LOAD_AT[c] = 0L
        if (!wanted(c) || TrialPlay.running() != null || at - System.currentTimeMillis() < SOON) return
        val s = Spotify.session(c)
        if (!anyway && s != null && Spotify.playing(c, s)) { save(c, at, "", IN_USE); return }       // never cut off what is being listened to
        h.removeCallbacksAndMessages(null); waiting = false
        restoreVolume(c)                 // the one before may still have it at zero
        val am = c.service<AudioManager>()
        Prefs.QUIET_FROM.save(c, am.getStreamVolume(AudioManager.STREAM_MUSIC))
        val a = Attempt(c, Playlists.random(c), true, 3) { how -> end(c, how) }
        now = a
        save(c, at, a.uri, BUSY)
        am.setStreamVolume(AudioManager.STREAM_MUSIC, 0, 0)
        a.start()
    }

    private fun end(c: Context, how: Int) {
        val a = now ?: return
        save(c, Prefs.AT[c], a.uri, how)
        now = null
        // The pause needs a moment, or the last note comes through at full volume.
        waiting = true
        h.postDelayed({ waiting = false; restoreVolume(c) }, 700)
        comeBack(c, a.stays, 0)
    }

    /** stays: the app was brought back earlier, so nobody is waiting in Spotify. */
    internal fun comeBack(c: Context, stays: Boolean, tab: Int) {
        val f = front
        if (f != null) f()
        else if (!stays) {
            val i = Parts.main(c).putExtra("tab", tab).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            c.startActivity(if (tab == 0) i.putExtra("y", 0) else i)       // the card of the alarm is at the top
        }
    }

    /** The app is on the screen again. */
    fun back(c: Context) {
        now?.stay()
        if (!waiting) restoreVolume(c)   // in case it was killed halfway
    }

    /** The alarm rings, or was cancelled, while this is still working. */
    fun stop(c: Context) {
        h.removeCallbacksAndMessages(null); waiting = false
        now?.cancel()
        now = null
        restoreVolume(c)
    }

    private fun restoreVolume(c: Context) {
        val v = Prefs.QUIET_FROM[c]
        if (v < 0 || now != null) return
        Prefs.QUIET_FROM.clear(c)
        c.service<AudioManager>().setStreamVolume(AudioManager.STREAM_MUSIC, v, 0)
    }

    private fun save(c: Context, at: Long, u: String, state: Int) {
        val e = Prefs.of(c).edit()
        Prefs.LOAD_AT.put(e, at); Prefs.LOAD_URI.put(e, u); Prefs.LOAD_STATE.put(e, state)
        e.commit()
    }

    /** The playlist loaded for the alarm due at this time, or null. */
    fun ready(c: Context, at: Long): String? =
        if (at != 0L && Prefs.LOAD_AT[c] == at && Prefs.LOAD_STATE[c] == Attempt.DONE) Prefs.LOAD_URI[c] else null

    /** One line for the card of the pending alarm, "" when there is nothing to say. */
    fun note(c: Context, at: Long): String {
        if (Prefs.LOAD_AT[c] != at) return ""
        val name = Store.find(Playlists.all(c), Prefs.LOAD_URI[c])?.optString("name").orEmpty()
        return when (Prefs.LOAD_STATE[c]) {
            BUSY -> if (now == null) tr("preload.failed") else if (Net.offline(c)) tr("preload.waiting") else tr("preload.loading", name)
            Attempt.DONE -> tr("preload.done", name)
            Attempt.FAILED -> tr("preload.failed")
            Attempt.OFFLINE -> tr("preload.offline")
            else -> tr("preload.kept")
        }
    }

    /** Whether a button to load a playlist after all makes sense on that card. */
    fun again(c: Context, at: Long): Boolean =
        now == null && wanted(c) && Prefs.LOAD_AT[c] == at && Prefs.LOAD_STATE[c] != Attempt.DONE && at - System.currentTimeMillis() > SOON
}
