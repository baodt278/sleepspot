package vn.local.sleepspot

import android.app.Application
import vn.local.sleepspot.data.DefaultFiles
import vn.local.sleepspot.data.Journal
import vn.local.sleepspot.update.Updater

/** The app's process, whatever it was started for. */
class App : Application() {
    override fun onCreate() {
        super.onCreate()
        DefaultFiles.load(this)          // first: every setting asks there what it is until the user changes it
        Journal.start(this, Updater.installed(this).versionName.orEmpty())
    }
}
