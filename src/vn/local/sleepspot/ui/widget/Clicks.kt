package vn.local.sleepspot.ui.widget

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaMetadataRetriever
import android.media.SoundPool
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.OpenableColumns
import java.io.File
import org.json.JSONObject
import vn.local.sleepspot.core.Defaults
import vn.local.sleepspot.core.tr
import vn.local.sleepspot.data.Journal
import vn.local.sleepspot.data.Prefs
import vn.local.sleepspot.data.Store

/** Click sounds for the time wheels and sliders: built-in sets plus files the user adds. They follow the system volume. */
object Clicks {
    const val KEY = "sounds"
    private const val MAX_MS = 3000L
    private const val FILE = "file_"
    private val builtIn get() = Defaults.list("sounds")
    private var pool: SoundPool? = null
    private var tick = 0
    private var lock = 0
    private var loaded: String? = null
    private var last = 0L
    /** Read by TestHands only. */
    var played = 0

    fun all(c: Context): MutableList<JSONObject> {
        if (!Store.exists(c, KEY)) restore(c)
        return Store.load(c, KEY)
    }
    fun restore(c: Context) = Store.load(c, KEY).let { l -> Store.save(c, KEY, l + missing(l).map { Store.item("id" to it, "name" to "") }) }
    fun complete(c: Context): Boolean = missing(all(c)).isEmpty()
    private fun missing(l: List<JSONObject>) = builtIn.filter { Store.find(l, it) == null }

    fun name(o: JSONObject): String {
        val id = o.optString("id")
        return o.optString("name").ifEmpty { if (id in builtIn) tr("sound.$id") else "" }
    }

    /** The chosen sound, or the first one left; "" when the list is empty. */
    fun chosen(c: Context): String {
        val l = all(c)
        val id = Prefs.SOUND[c]
        return if (Store.find(l, id) != null) id else l.firstOrNull()?.optString("id").orEmpty()
    }

    fun load(c: Context, ready: () -> Unit = {}) {
        val id = chosen(c)
        if (id == loaded) { ready(); return }
        pool?.release()
        val new = SoundPool.Builder().setMaxStreams(8).setAudioAttributes(AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build()
        pool = new
        loaded = id; tick = 0; lock = 0
        if (id.isEmpty()) return
        var left = if (id.startsWith(FILE)) 1 else 2
        new.setOnLoadCompleteListener { _, _, _ -> if (--left == 0) ready() }
        fun raw(part: String) = new.load(c, c.resources.getIdentifier("${id}_$part", "raw", c.packageName), 1)
        if (id.startsWith(FILE)) { tick = new.load(file(c, id).path, 1); lock = tick }
        else { tick = raw("tick"); lock = raw("lock") }
    }

    fun choose(c: Context, id: String) {
        Prefs.SOUND[c] = id
        preview(c)
    }

    /** Four teeth and the lock, so the set can be judged. */
    fun preview(c: Context) {
        val h = Handler(Looper.getMainLooper())
        load(c) {
            for (i in 0 until 4) h.postDelayed({ tick(c, 1f) }, i * 110L)
            h.postDelayed({ lock(c) }, 520)
        }
    }

    /** One tooth. rate shifts the pitch: heavier wheels sound lower. */
    fun tick(c: Context, rate: Float, volume: Float = .8f) {
        val now = System.nanoTime()
        if (now - last < 22_000_000L) return       // a fast spin would otherwise turn into a buzz
        last = now
        if (tick != 0 && Prefs.CLICKS[c] && pool?.play(tick, volume, volume, 1, 0, rate * (0.97f + (now % 7) * 0.01f)) != 0) played++
    }
    fun lock(c: Context) { if (lock != 0 && Prefs.CLICKS[c]) pool?.play(lock, .9f, .9f, 2, 0, if (lock == tick) 0.8f else 1f) }

    private fun file(c: Context, id: String) = File(c.filesDir, id)

    /** Copies a picked file in. Returns an error to show, or null. */
    fun add(c: Context, from: Uri): String? {
        val id = FILE + System.currentTimeMillis()
        val f = file(c, id)
        val name = runCatching {
            c.contentResolver.query(from, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { q -> if (q.moveToFirst()) q.getString(0) else null }
        }.getOrNull()?.replaceFirst(Regex("\\.[A-Za-z0-9]{2,4}$"), "") ?: tr("sounds.new_sound")
        val m = MediaMetadataRetriever()
        try {
            m.setDataSource(c, from)               // check before copying, so a long song is not copied for nothing
            val ms = m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION) ?: return tr("sounds.not_audio")
            if (ms.toLong() > MAX_MS) return tr("sounds.too_long")
            c.contentResolver.openInputStream(from)!!.use { i -> f.outputStream().use { i.copyTo(it) } }
        } catch (e: Exception) {
            Journal.warn("add sound", e)
            f.delete()
            return tr("sounds.unreadable")
        } finally { try { m.release() } catch (alreadyGone: Exception) {} }
        Store.save(c, KEY, listOf(Store.item("id" to id, "name" to name)) + all(c))
        choose(c, id)
        return null
    }

    fun remove(c: Context, id: String) {
        Store.remove(c, KEY, id)
        if (id.startsWith(FILE)) file(c, id).delete()
        load(c)
    }
}
