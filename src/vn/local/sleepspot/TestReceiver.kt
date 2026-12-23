package vn.local.sleepspot

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import java.io.File
import vn.local.sleepspot.alarm.Alarms
import vn.local.sleepspot.data.Parts
import vn.local.sleepspot.data.Prefs
import vn.local.sleepspot.data.Ringing
import vn.local.sleepspot.spotify.Playlists
import vn.local.sleepspot.spotify.Preload
import vn.local.sleepspot.spotify.TrialPlay
import vn.local.sleepspot.ui.MainScreen
import vn.local.sleepspot.ui.RingScreen
import vn.local.sleepspot.ui.TestHands
import vn.local.sleepspot.ui.widget.Clicks
import vn.local.sleepspot.update.Updater

/** adb shell am broadcast -n vn.local.sleepspot/.TestReceiver -a SET --ei sec 15   (or -a STOP) */
class TestReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        fun n(name: String, normal: Int = 0) = i.getIntExtra(name, normal)
        fun s(name: String) = i.getStringExtra(name).orEmpty()
        fun later(normal: Int) = System.currentTimeMillis() + n("sec", normal) * 1000L
        when (i.action) {
            "SET" -> { Ringing.testUri = i.getStringExtra("uri"); Alarms.set(c, later(15)) }
            "PRELOAD" -> { Alarms.set(c, later(90)); Preload.start(c) }
            "TRY" -> TrialPlay.start(c, Playlists.all(c)[n("n")].optString("id"))
            "SOUND" -> Log.i(Parts.TAG, "add sound: ${Clicks.add(c, Uri.fromFile(File(c.getExternalFilesDir(null), s("file"))))} chosen=${Clicks.chosen(c)}")
            "UNSOUND" -> { Clicks.remove(c, Clicks.all(c).first().optString("id")); Prefs.SOUND.clear(c) }
            "TAP" -> TestHands.tap(s("text"))
            "TYPE" -> TestHands.type(s("hint"), s("text"))
            "TOUCH" -> { val x = n("x", 50); val y = n("y", 50); TestHands.touch(s("on"), x, y, n("toX", x), n("toY", y), n("ms", 300)) }
            "SOLVE" -> TestHands.solve(i.getBooleanExtra("right", true))
            "BACK" -> TestHands.back()
            "PREVIEW" -> RingScreen.preview(c)
            "INSTALL" -> Updater.install(c)
            "PREF" -> Prefs.of(c).edit().apply {
                val k = s("key")
                if (i.hasExtra("n")) putInt(k, n("n")) else if (i.hasExtra("on")) putBoolean(k, i.getBooleanExtra("on", false))
                else if (i.hasExtra("s")) putString(k, s("s")) else remove(k)
            }.commit()
            "DEMO" -> MainScreen.demo = n("n", 1)
            "STOP" -> if (Ringing.on) c.startService(Parts.alarm(c, "STOP"))
        }
    }
}
