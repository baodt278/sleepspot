package vn.local.sleepspot.spotify

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Bundle
import android.view.KeyEvent
import vn.local.sleepspot.core.Loading
import vn.local.sleepspot.core.tr
import vn.local.sleepspot.data.Journal
import vn.local.sleepspot.data.Parts
import vn.local.sleepspot.data.service

/**
 * The remote control for the Spotify app. Only a ":play" link really switches playlist: Spotify ignores playFromUri and
 * the like from other apps, and obeys nothing more than play, pause, shuffle and next.
 */
object Spotify {
    const val PACKAGE = "com.spotify.music"

    /** Spotify's media session; null while it is not running, or without notification access. */
    fun session(x: Context): MediaController? = try {
        x.service<MediaSessionManager>().getActiveSessions(Parts.listener(x)).firstOrNull { it.packageName == PACKAGE }
    } catch (noAccess: SecurityException) { null }       // works without it, only less random

    fun playing(x: Context, c: MediaController?): Boolean =
        if (c == null) x.service<AudioManager>().isMusicActive else c.playbackState?.state == PlaybackState.STATE_PLAYING

    /** What it is doing, see core/Loading. */
    fun state(x: Context): Int {
        val c = session(x)
        return c?.playbackState?.state ?: if (playing(x, c)) Loading.PLAYING else Loading.ABSENT
    }

    /** "title\nartist" */
    fun title(c: MediaController?): String {
        val m = c?.metadata ?: return tr("ring.playing_from_spotify")
        return m.getString(MediaMetadata.METADATA_KEY_TITLE) + "\n" + m.getString(MediaMetadata.METADATA_KEY_ARTIST)
    }

    fun shuffleOn(c: MediaController) {
        val b = Bundle()
        b.putInt("android.support.v4.media.session.action.ARGUMENT_SHUFFLE_MODE", 1)
        c.transportControls.sendCustomAction("android.support.v4.media.session.action.SET_SHUFFLE_MODE", b)
    }

    fun link(uri: String): Intent = Intent(Intent.ACTION_VIEW, Uri.parse(uri)).setPackage(PACKAGE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    fun open(c: Context, uri: String) {
        try { c.startActivity(link(uri)) } catch (e: Exception) { Journal.warn("open $uri", e) }
    }

    /** Starts Spotify's process quietly. No key event is attached, so nothing plays. */
    fun wake(c: Context) {
        Journal.note("waking Spotify")
        c.sendBroadcast(button())
    }

    private val PRESS = listOf(KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP)
    /** The play button of a headset: works without Spotify's screen, even when it has no media session yet. */
    fun playButton(c: Context) {
        for (action in PRESS) c.sendBroadcast(button().putExtra(Intent.EXTRA_KEY_EVENT, KeyEvent(action, KeyEvent.KEYCODE_MEDIA_PLAY)))
    }
    /** The same button, given to a session that is already there. */
    fun playButton(c: MediaController) { for (action in PRESS) c.dispatchMediaButtonEvent(KeyEvent(action, KeyEvent.KEYCODE_MEDIA_PLAY)) }

    private fun button() = Intent(Intent.ACTION_MEDIA_BUTTON)
        .setComponent(ComponentName(PACKAGE, "com.spotify.mediasession.mediasession.receiver.MediaButtonReceiver"))
        .addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES)
}
