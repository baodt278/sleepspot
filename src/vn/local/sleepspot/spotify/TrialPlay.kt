package vn.local.sleepspot.spotify

import android.content.Context
import android.widget.Toast
import vn.local.sleepspot.core.tr
import vn.local.sleepspot.data.Ringing
import vn.local.sleepspot.data.Store

/** Plays one playlist for a few seconds exactly the way the alarm does, records the outcome, and comes back. */
object TrialPlay {
    private var now: Attempt? = null

    /** The playlist being tried, or null. */
    fun running(): String? = now?.uri

    fun start(any: Context, uri: String) {
        if (now != null || Ringing.on) return
        val c = any.applicationContext
        now = Attempt(c, uri, false, 5) { how -> done(c, how) }.also { it.start() }
    }

    private fun done(c: Context, how: Int) {
        val a = now ?: return
        now = null
        // Leaving early or having no network says nothing about the playlist
        when {
            how == Attempt.DONE -> Store.set(c, Playlists.KEY, a.uri, "state" to "played", "info" to Spotify.title(Spotify.session(c)).replace("\n", " · "))
            how == Attempt.OFFLINE -> Toast.makeText(c, tr("playlists.offline"), Toast.LENGTH_LONG).show()
            !a.stays -> Store.set(c, Playlists.KEY, a.uri, "state" to "silent", "info" to "")
        }
        Preload.comeBack(c, a.stays, 1)
    }

    /** The app is on the screen again. */
    fun back() { now?.stay() }

    /** The real alarm wins. */
    fun stop() {
        now?.cancel()
        now = null
    }
}
