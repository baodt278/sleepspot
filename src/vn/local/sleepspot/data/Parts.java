package vn.local.sleepspot.data;

import android.content.*;

/**
 * The parts of the app Android knows by name. They live in the top package, above every layer, so the layers reach them
 * by name only. Never rename one: Android has tied permissions, pending alarms and the home screen icon to these names.
 */
public final class Parts {
    public static final String TAG = "SleepSpot";       // for the log

    private Parts() {}
    public static Intent main(Context c) { return part(c, "MainActivity"); }
    public static Intent ringScreen(Context c) { return part(c, "RingActivity"); }
    public static Intent alarm(Context c, String action) { return part(c, "AlarmService").setAction(action); }
    public static Intent prepare(Context c) { return part(c, "PrepareReceiver"); }
    public static ComponentName listener(Context c) { return part(c, "MediaAccess").getComponent(); }
    public static ComponentName updateJob(Context c) { return part(c, "UpdateJob").getComponent(); }

    private static Intent part(Context c, String name) { return new Intent().setClassName(c, "vn.local.sleepspot." + name); }
}
