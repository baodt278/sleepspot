package vn.local.sleepspot

import vn.local.sleepspot.update.Updater

/** For the system installer: the one downloaded update. */
class ApkProvider : OneFile("SleepSpot.apk", "application/vnd.android.package-archive", Updater::file)
