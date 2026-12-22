package vn.local.sleepspot;

import android.content.*;

/** adb shell am broadcast -n vn.local.sleepspot/.TestReceiver -a SET --ei sec 15   (or -a STOP) */
public class TestReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        if ("SET".equals(i.getAction())) AlarmService.testUri = i.getStringExtra("uri");
        if ("SET".equals(i.getAction())) Alarms.set(c, System.currentTimeMillis() + i.getIntExtra("sec", 15) * 1000L);
        else if ("PRELOAD".equals(i.getAction())) { Alarms.set(c, System.currentTimeMillis() + i.getIntExtra("sec", 90) * 1000L); Preload.start(c); }
        else if ("TRY".equals(i.getAction())) Tester.start(c, Playlists.all(c).get(i.getIntExtra("n", 0)).optString("id"));
        else if ("CLOCK".equals(i.getAction())) Alarms.prefs(c).edit().putInt("clock", i.getIntExtra("n", 0)).commit();
        else if ("LANG".equals(i.getAction())) Alarms.prefs(c).edit().putString("lang", i.getStringExtra("id")).commit();
        else if ("SOUND".equals(i.getAction())) android.util.Log.i(AlarmService.TAG, "add sound: "
                + Clicks.add(c, android.net.Uri.fromFile(new java.io.File(c.getExternalFilesDir(null), i.getStringExtra("file")))) + " chosen=" + Clicks.chosen(c));
        else if ("UNSOUND".equals(i.getAction())) { Clicks.remove(c, Clicks.all(c).get(0).optString("id")); Alarms.prefs(c).edit().remove("sound").commit(); }
        else if ("TAP".equals(i.getAction())) TestHands.tap(i.getStringExtra("text"));
        else if ("TOUCH".equals(i.getAction())) TestHands.stopButton(i.getIntExtra("from", 0) / 100f, i.getIntExtra("to", 100) / 100f, i.getIntExtra("ms", 500));
        else if ("SOLVE".equals(i.getAction())) TestHands.solve(i.getBooleanExtra("right", true));
        else if ("PRESS".equals(i.getAction())) TestHands.press(i.getStringExtra("text"));
        else if ("BACK".equals(i.getAction())) { if (TestHands.front != null) TestHands.front.onBackPressed(); }
        else if ("DRAG".equals(i.getAction())) TestHands.drag();
        else if ("PREVIEW".equals(i.getAction())) RingActivity.preview(c);
        else if ("INSTALL".equals(i.getAction())) Updater.install(c);
        else if ("PREF".equals(i.getAction())) {
            SharedPreferences.Editor e = Alarms.prefs(c).edit();
            String k = i.getStringExtra("key");
            if (i.hasExtra("n")) e.putInt(k, i.getIntExtra("n", 0)); else if (i.hasExtra("on")) e.putBoolean(k, i.getBooleanExtra("on", false));
            else if (i.hasExtra("s")) e.putString(k, i.getStringExtra("s")); else e.remove(k);
            e.commit();
        }
        else if ("DEMO".equals(i.getAction())) MainActivity.demo = i.getIntExtra("n", 1);
        else if ("THEME".equals(i.getAction())) Alarms.prefs(c).edit().putString("theme", i.getStringExtra("id")).commit();
        else if (AlarmService.ringing) c.startService(new Intent(c, AlarmService.class).setAction("STOP"));
    }
}
