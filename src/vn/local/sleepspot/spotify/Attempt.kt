package vn.local.sleepspot.spotify

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import vn.local.sleepspot.core.Loading
import vn.local.sleepspot.data.Journal
import vn.local.sleepspot.data.Prefs
import vn.local.sleepspot.data.Ringing

/**
 * One try at making Spotify play a playlist, from opening its link to a clear yes or no. Opens only the user's playlists.
 * Spotify ignores the link of the playlist it already holds paused, whatever page it shows.
 *
 * any: another playlist will do too. enough: seconds of playing that count as success.
 */
internal class Attempt(private val c: Context, uri: String, private val any: Boolean, enough: Int, private val end: (Int) -> Unit) {
    var uri = uri
        private set
    private val rule = Loading(enough)
    private val h = Handler(Looper.getMainLooper())
    private var waited = 0
    private var last = -2
    private var opened = 0L                     // 0 = not yet
    private var agains = 0
    private var shuffled = false
    /** The app is on the screen again. */
    var stays = false
        private set

    fun start() {
        Journal.note("load $uri, network ${Net.kind(c)}")
        val s = Spotify.session(c)
        if (s != null && Spotify.playing(c, s)) s.transportControls.pause()        // or it would pass for the new playlist
        Net.wake(c)
        h.postDelayed(::first, 700)
    }

    private fun first() {
        if (Net.offline(c) && Prefs.WIFI[c] && waited++ < NETWORK) { h.postDelayed(::first, 1000); return }
        opened = SystemClock.uptimeMillis()
        open()
        h.postDelayed(::tick, 1000)
    }

    private fun open() {
        Journal.note("${rule.seconds()}s open $uri, network ${Net.kind(c)}")
        Spotify.open(c, "$uri:play")
    }

    private fun again(state: Int) {
        val second = ++agains > 1
        val o = if (second && any) Playlists.other(c, uri) else uri
        val s = Spotify.session(c)
        if (second && o == uri && state == Loading.PAUSED && s != null) {          // this very playlist, then
            Journal.note("${rule.seconds()}s play")
            s.transportControls.play()
        } else { uri = o; open() }
    }

    private fun tick() {
        val state = Spotify.state(c)
        if (state != last) Journal.note("${rule.seconds()}s Spotify state $state")
        last = state
        if (state == Loading.PLAYING && !shuffled) {
            shuffled = true
            Spotify.session(c)?.let(Spotify::shuffleOn)
        }
        when (rule.next(state, !stays && !Net.offline(c))) {
            Loading.DONE -> { finish(DONE); return }
            Loading.GIVE_UP -> { finish(if (Net.offline(c)) OFFLINE else FAILED); return }
            Loading.AGAIN -> again(state)
        }
        h.postDelayed(::tick, 1000)
    }

    private fun finish(how: Int) {
        Journal.note("${rule.seconds()}s load ended $how")
        cancel()
        end(how)
    }

    /** The app is on the screen again, by the user or because Spotify closed itself: go on, but open nothing any more. */
    fun stay() {
        if (stays || opened == 0L || SystemClock.uptimeMillis() - opened < 1000) return
        Journal.note("${rule.seconds()}s back in the app")
        stays = true
    }

    /** Stops without a word. Also pauses a Spotify that is only loading, or it would start on its own later. */
    fun cancel() {
        h.removeCallbacksAndMessages(null)
        if (opened != 0L && !Ringing.on) Spotify.session(c)?.transportControls?.pause()
    }

    companion object {
        // How it ended. Saved by Preload, so never change the numbers.
        const val DONE = 2
        const val FAILED = 3
        const val OFFLINE = 5
        private const val NETWORK = 10          // seconds for Wi-Fi to connect after it was turned on
    }
}
