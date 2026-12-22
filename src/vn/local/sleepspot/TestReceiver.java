package vn.local.sleepspot;

import android.content.*;
import vn.local.sleepspot.alarm.Alarms;
import vn.local.sleepspot.data.*;
import vn.local.sleepspot.spotify.*;
import vn.local.sleepspot.ui.*;
import vn.local.sleepspot.ui.widget.Clicks;
import vn.local.sleepspot.update.Updater;

/** adb shell am broadcast -n vn.local.sleepspot/.TestReceiver -a SET --ei sec 15   (or -a STOP) */
public class TestReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        if ("SET".equals(i.getAction())) Ringing.testUri = i.getStringExtra("uri");
        if ("SET".equals(i.getAction())) Alarms.set(c, System.currentTimeMillis() + i.getIntExtra("sec", 15) * 1000L);
        else if ("PRELOAD".equals(i.getAction())) { Alarms.set(c, System.currentTimeMillis() + i.getIntExtra("sec", 90) * 1000L); Preload.start(c); }
        else if ("TRY".equals(i.getAction())) TrialPlay.start(c, Playlists.all(c).get(i.getIntExtra("n", 0)).optString("id"));
        else if ("CLOCK".equals(i.getAction())) Prefs.of(c).edit().putInt("clock", i.getIntExtra("n", 0)).commit();
        else if ("LANG".equals(i.getAction())) Prefs.of(c).edit().putString("lang", i.getStringExtra("id")).commit();
        else if ("SOUND".equals(i.getAction())) android.util.Log.i(Parts.TAG, "add sound: "
                + Clicks.add(c, android.net.Uri.fromFile(new java.io.File(c.getExternalFilesDir(null), i.getStringExtra("file")))) + " chosen=" + Clicks.chosen(c));
        else if ("UNSOUND".equals(i.getAction())) { Clicks.remove(c, Clicks.all(c).get(0).optString("id")); Prefs.of(c).edit().remove("sound").commit(); }
        else if ("TAP".equals(i.getAction())) TestHands.tap(i.getStringExtra("text"));
        else if ("TYPE".equals(i.getAction())) TestHands.type(i.getStringExtra("hint"), i.getStringExtra("text"));
        else if ("TOUCH".equals(i.getAction())) TestHands.stopButton(i.getIntExtra("from", 0) / 100f, i.getIntExtra("to", 100) / 100f, i.getIntExtra("ms", 500));
        else if ("FINGER".equals(i.getAction())) TestHands.touch(i.getStringExtra("on"), i.getIntExtra("x", 50), i.getIntExtra("y", 50),
                i.getIntExtra("toX", i.getIntExtra("x", 50)), i.getIntExtra("toY", i.getIntExtra("y", 50)), i.getIntExtra("hold", 0));
        else if ("GLIDE".equals(i.getAction())) TestHands.glide(i.getStringExtra("on"), i.getIntExtra("ms", 2000));
        else if ("WHERE".equals(i.getAction())) TestHands.where(i.getStringExtra("on"));
        else if ("SOLVE".equals(i.getAction())) TestHands.solve(i.getBooleanExtra("right", true));
        else if ("PRESS".equals(i.getAction())) TestHands.press(i.getStringExtra("text"));
        else if ("BACK".equals(i.getAction())) { if (TestHands.front != null) TestHands.front.onBackPressed(); }
        else if ("PREVIEW".equals(i.getAction())) RingScreen.preview(c);
        else if ("INSTALL".equals(i.getAction())) Updater.install(c);
        else if ("PREF".equals(i.getAction())) {
            SharedPreferences.Editor e = Prefs.of(c).edit();
            String k = i.getStringExtra("key");
            if (i.hasExtra("n")) e.putInt(k, i.getIntExtra("n", 0)); else if (i.hasExtra("on")) e.putBoolean(k, i.getBooleanExtra("on", false));
            else if (i.hasExtra("s")) e.putString(k, i.getStringExtra("s")); else e.remove(k);
            e.commit();
        }
        else if ("DEMO".equals(i.getAction())) MainScreen.demo = i.getIntExtra("n", 1);
        else if ("THEME".equals(i.getAction())) Prefs.of(c).edit().putString("theme", i.getStringExtra("id")).commit();
        else if (Ringing.on) c.startService(Parts.alarm(c, "STOP"));
    }
}
