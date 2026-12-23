package vn.local.sleepspot.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent

/**
 * The parts of the app Android knows by name. They live in the top package, above every layer, so the layers reach them
 * by name only. Never rename one: Android has tied permissions, pending alarms and the home screen icon to these names.
 */
object Parts {
    const val TAG = "SleepSpot"          // for the log

    fun main(c: Context): Intent = part(c, "MainActivity")
    fun ringScreen(c: Context): Intent = part(c, "RingActivity")
    fun alarm(c: Context, action: String): Intent = part(c, "AlarmService").setAction(action)
    fun prepare(c: Context): Intent = part(c, "PrepareReceiver")
    fun listener(c: Context): ComponentName = part(c, "MediaAccess").component!!
    fun updateJob(c: Context): ComponentName = part(c, "UpdateJob").component!!

    private fun part(c: Context, name: String) = Intent().setClassName(c, "vn.local.sleepspot.$name")
}
