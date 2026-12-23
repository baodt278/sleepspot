package vn.local.sleepspot

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import vn.local.sleepspot.alarm.Alarms

/** After a reboot or an update. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) = Alarms.restore(c)
}
