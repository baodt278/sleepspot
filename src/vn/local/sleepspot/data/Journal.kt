package vn.local.sleepspot.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * What the app did lately, kept on the phone so the user can send it when something goes wrong. Nothing is ever sent by
 * itself. The user's own words and places never get in.
 */
object Journal {
    private const val MOST = 96 * 1024
    /** Settings whose words may be shown; of all other texts only that they changed. */
    private val OPEN = setOf("lang", "theme", "cardMotion", "ringMotion", "loadUri")
    private val DULL = setOf("placeLooked", "weatherAt", "weatherData", "updAt", "updName", "updNotes", "helloLast")
    private val TIMES = setOf("at", "loadAt", "missed")
    private val FOLDED = Regex("(open|p)_.*")
    private val out = Executors.newSingleThreadExecutor()
    private var file: File? = null
    // Android itself holds it only weakly
    private val changes = SharedPreferences.OnSharedPreferenceChangeListener { p, key ->
        if (key != null && key !in DULL) note("set $key = ${shown(key, p.all[key])}")
    }

    /** Once, when the app's process starts. */
    fun start(c: Context, version: String) {
        file = File(c.filesDir, "journal.txt")
        out.execute(::trim)
        note("--- started $version")
        Prefs.of(c).registerOnSharedPreferenceChangeListener(changes)
        val usual = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            append(line("CRASH in ${t.name}\n${e.stackTraceToString()}"))      // at once: there is no later
            usual?.uncaughtException(t, e)
        }
    }

    fun note(what: String) {
        Log.i(Parts.TAG, what)
        val l = line(what)
        if (file != null) out.execute { append(l) }
    }
    fun warn(what: String, e: Throwable) = note("$what: $e")

    /** The last lines, at most this many letters. Not for a moment when time matters. */
    fun read(most: Int): String = try {
        val s = out.submit(Callable { file?.takeIf(File::exists)?.readText().orEmpty() })[2, TimeUnit.SECONDS]
        if (s.length <= most) s else s.takeLast(most).substringAfter('\n')
    } catch (e: Exception) { "journal: $e" }

    /** The one report that can be shared, see ReportProvider. */
    fun report(c: Context): File = File(c.cacheDir, "report.txt")

    /** All settings that were ever changed, one in a line. */
    fun settings(c: Context): String = Prefs.of(c).all.toSortedMap()
        .filterKeys { it !in DULL && !it.matches(FOLDED) }
        .map { (k, v) -> "$k=${shown(k, v)}\n" }.joinToString("")

    private fun shown(key: String, v: Any?): String = when {
        v == null -> "(removed)"
        v is String && key !in OPEN -> "(${v.length} letters)"
        v is Long && key in TIMES && v != 0L -> time(v)
        else -> v.toString()
    }

    fun time(at: Long): String = SimpleDateFormat("MM-dd HH:mm:ss", Locale.US).format(Date(at))
    private fun line(what: String) = "${time(System.currentTimeMillis())}  $what\n"
    @Synchronized private fun append(l: String) {
        try { file?.appendText(l) } catch (e: IOException) { Log.w(Parts.TAG, "journal", e) }
    }
    private fun trim() {
        try {
            val f = file ?: return
            if (f.length() >= MOST) f.writeBytes(f.readBytes().let { it.copyOfRange(it.size - MOST / 2, it.size) })
        } catch (e: IOException) { Log.w(Parts.TAG, "journal", e) }
    }
}
