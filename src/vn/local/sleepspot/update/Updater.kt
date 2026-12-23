package vn.local.sleepspot.update

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import java.io.File
import java.io.IOException
import org.json.JSONObject
import vn.local.sleepspot.R
import vn.local.sleepspot.core.Release
import vn.local.sleepspot.core.tr
import vn.local.sleepspot.data.Journal
import vn.local.sleepspot.data.Languages
import vn.local.sleepspot.data.Parts
import vn.local.sleepspot.data.Prefs
import vn.local.sleepspot.data.Web
import vn.local.sleepspot.data.service

/** Looks for a newer release on GitHub, downloads and checks it, then hands it to the system installer. */
object Updater {
    const val REPO = "baodt278/sleepspot"
    private const val MOST = 50_000_000  // bytes
    private const val JOB = 1
    private const val NOTE = 2
    private const val EVERY = 6 * 3600_000L

    /** A few times a day in the background, while automatic updates are on. */
    fun schedule(c: Context) {
        val s = c.service<JobScheduler>()
        if (!Prefs.AUTO_UPDATE[c]) s.cancel(JOB)
        else if (s.getPendingJob(JOB)?.intervalMillis != EVERY) s.schedule(JobInfo.Builder(JOB, Parts.updateJob(c))
            .setPeriodic(EVERY).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPersisted(true).build())
    }

    /** The newest version there is. Asks the web page, because the API answers only 60 times an hour for a whole home network. */
    private fun latest(): String {
        val h = Web.connect("https://github.com/$REPO/releases/latest")
        h.instanceFollowRedirects = false
        h.requestMethod = "HEAD"
        val v = Release.tag(h.getHeaderField("Location"))
        h.disconnect()
        return v.ifEmpty { throw IOException("no latest release") }
    }

    /** True when a newer release is downloaded and has passed every check. found hears its version before the download. Blocking. */
    @Synchronized fun fetch(c: Context, found: (String) -> Unit): Boolean {
        val newest = latest()
        Prefs.UPDATE_AT[c] = System.currentTimeMillis()
        val mine = installed(c).versionName.orEmpty()
        if (!Release.newer(newest, mine)) { file(c).delete(); return false }
        if (ready(c) != null && newest == Prefs.UPDATE_NAME[c]) return true
        found(newest)
        val r = JSONObject(String(Web.get("https://api.github.com/repos/$REPO/releases/latest", 2_000_000)))
        val version = r.getString("tag_name").removePrefix("v")
        if (!Release.newer(version, mine)) return false

        val assets = r.getJSONArray("assets")
        val apk = List(assets.length()) { assets.getJSONObject(it) }.lastOrNull { it.getString("name").endsWith(".apk") } ?: return false        // release still being prepared
        val url = apk.getString("browser_download_url")
        if (!url.startsWith("https://github.com/$REPO/")) throw IOException("unexpected address")
        val b = Web.get(url, MOST)
        if (!Release.intact(apk.optString("digest"), b)) throw IOException("checksum does not match")
        val part = File(c.filesDir, "update.part")
        part.writeBytes(b)
        if (check(c, part) == null) { part.delete(); throw IOException("not a newer build signed with the same key") }
        if (!part.renameTo(file(c))) throw IOException("cannot save")
        val e = Prefs.of(c).edit()
        Prefs.UPDATE_NAME.put(e, version); Prefs.UPDATE_NOTES.put(e, r.optString("body"))
        e.apply()
        Journal.note("update $version downloaded and checked")
        return true
    }

    fun file(c: Context): File = File(c.filesDir, "update.apk")

    /** The downloaded update, checked again, or null. */
    fun ready(c: Context): PackageInfo? {
        val f = file(c)
        if (!f.exists()) return null
        return check(c, f) ?: null.also { f.delete() }                 // already installed, or damaged
    }

    /** Same app, same signing key, higher version. Android checks the key again when installing. */
    @Suppress("DEPRECATION")
    private fun check(c: Context, f: File): PackageInfo? {
        val n = c.packageManager.getPackageArchiveInfo(f.path, PackageManager.GET_SIGNATURES) ?: return null
        val me = installed(c)
        val same = !n.signatures.isNullOrEmpty() && n.signatures.contentEquals(me.signatures)
        return n.takeIf { it.packageName == c.packageName && it.longVersionCode > me.longVersionCode && same }
    }

    @Suppress("DEPRECATION")
    fun installed(c: Context): PackageInfo = c.packageManager.getPackageInfo(c.packageName, PackageManager.GET_SIGNATURES)

    fun install(c: Context) {
        if (ready(c) == null) return
        c.startActivity(Intent(Intent.ACTION_VIEW)
            .setDataAndType(Uri.parse("content://${c.packageName}.update/update.apk"), "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    /** Takes the notification below away. */
    fun quiet(c: Context) = c.service<NotificationManager>().cancel(NOTE)

    /** From the daily job: a quiet notification that opens the app. */
    fun announce(c: Context) {
        Languages.use(c)
        val n = c.service<NotificationManager>()
        n.createNotificationChannel(NotificationChannel("update", tr("update.channel"), NotificationManager.IMPORTANCE_LOW))
        n.notify(NOTE, Notification.Builder(c, "update").setSmallIcon(R.drawable.ic_moon).setAutoCancel(true)
            .setContentTitle(tr("update.notice", Prefs.UPDATE_NAME[c]))
            .setContentText(tr("update.notice_note"))
            .setContentIntent(PendingIntent.getActivity(c, 7, Parts.main(c), 0)).build())
    }
}
