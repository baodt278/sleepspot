package vn.local.sleepspot.alarm

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.OpenableColumns
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import vn.local.sleepspot.core.tr
import vn.local.sleepspot.data.Journal
import vn.local.sleepspot.data.Prefs
import vn.local.sleepspot.data.Ringing

/** What rings when Spotify stays silent: a song of the user's, copied in so it cannot go missing, or the phone's own alarm. */
object Backup {
    private const val MOST = 60L shl 20  // bytes
    private const val PREVIEW = 12_000L
    private val h = Handler(Looper.getMainLooper())
    private var sample: MediaPlayer? = null
    /** Whether the last start() came down to the user's song. */
    internal var ownPlays = false
        private set

    /** A song was picked once; it stays when the user goes back to the phone's own sound. */
    fun there(c: Context): Boolean = Prefs.BACKUP_NAME[c].isNotEmpty() && file(c).exists()
    fun own(c: Context): Boolean = Prefs.BACKUP_OWN[c] && there(c)
    private fun file(c: Context) = File(c.filesDir, "backup")

    /** Playing already, on the alarm's volume. A song that does not play gives way to the phone's sounds. Null when nothing plays. */
    internal fun start(c: Context): MediaPlayer? {
        val mine = if (own(c)) Uri.fromFile(file(c)) else null
        val phone = listOf(RingtoneManager.TYPE_ALARM, RingtoneManager.TYPE_RINGTONE).map { RingtoneManager.getDefaultUri(it) }
        for ((i, u) in (listOfNotNull(mine) + phone).withIndex()) {
            val p = MediaPlayer()
            try {
                p.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build())
                p.setDataSource(c, u)
                p.isLooping = true
                p.prepare()
                p.start()
                ownPlays = u === mine
                return p
            } catch (e: Exception) { Journal.warn("backup $i", e); p.release() }
        }
        return null
    }

    /** Copies a picked song in. Returns an error to show, or null. Not for the main thread. */
    fun add(c: Context, from: Uri): String? {
        val part = File(c.filesDir, "backup.part")
        val m = MediaMetadataRetriever()
        val name: String
        try {
            if (!copy(c, from, part)) return tr("alarm.backup_too_big")
            m.setDataSource(part.path)
            if (m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO) == null) return tr("sounds.not_audio")
            name = m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.trim()?.replace(Regex("\\s+"), " ")?.ifEmpty { null } ?: called(c, from)
            val p = MediaPlayer()        // the only sure way to know that this phone can play it
            try { p.setDataSource(part.path); p.prepare() } finally { p.release() }
            Files.move(part.toPath(), file(c).toPath(), StandardCopyOption.REPLACE_EXISTING)
        } catch (e: Exception) {
            Journal.note("backup song: ${e.javaClass.simpleName}")
            return tr("sounds.unreadable")
        } finally {
            part.delete()
            try { m.release() } catch (alreadyGone: Exception) {}
        }
        Prefs.BACKUP_NAME[c] = name
        Prefs.BACKUP_OWN[c] = true
        return null
    }
    /** False when it is too big. */
    private fun copy(c: Context, from: Uri, to: File): Boolean {
        c.contentResolver.openInputStream(from)!!.use { i -> to.outputStream().use { o ->
            val b = ByteArray(1 shl 16)
            var all = 0L
            while (true) {
                val n = i.read(b)
                if (n <= 0) return true
                all += n
                if (all > MOST) return false
                o.write(b, 0, n)
            }
        } }
    }
    private fun called(c: Context, from: Uri): String = runCatching {
        c.contentResolver.query(from, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { q ->
            if (q.moveToFirst()) q.getString(0)?.replaceFirst(Regex("\\.[A-Za-z0-9]{2,4}$"), "") else null
        }
    }.getOrNull() ?: tr("alarm.backup_song")

    // ---- to hear it in the settings ----

    fun previewing(): Boolean = sample != null
    /** Plays it for a few seconds; ended runs when that is over on its own. */
    fun preview(c: Context, ended: () -> Unit) {
        quiet()
        if (!Ringing.on) sample = start(c)
        h.postDelayed({ quiet(); ended() }, PREVIEW)
    }
    fun quiet() {
        h.removeCallbacksAndMessages(null)
        sample?.release()
        sample = null
    }
}
