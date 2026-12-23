package vn.local.sleepspot

import android.app.job.JobParameters
import android.app.job.JobService
import kotlin.concurrent.thread
import vn.local.sleepspot.data.Journal
import vn.local.sleepspot.data.Prefs
import vn.local.sleepspot.data.Ringing
import vn.local.sleepspot.update.Updater

/** A look now and then for a new release. */
class UpdateJob : JobService() {
    override fun onStartJob(p: JobParameters): Boolean {
        if (Ringing.on || !Prefs.AUTO_UPDATE[this]) return false
        thread {
            try { if (Updater.fetch(this) {}) Updater.announce(this) } catch (e: Exception) { Journal.warn("update job", e) }
            jobFinished(p, false)
        }
        return true
    }
    override fun onStopJob(p: JobParameters): Boolean = false
}
