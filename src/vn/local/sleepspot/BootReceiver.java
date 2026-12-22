package vn.local.sleepspot;

import android.content.*;
import vn.local.sleepspot.alarm.Alarms;

/** After a reboot or an update. */
public class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) { Alarms.restore(c); }
}
