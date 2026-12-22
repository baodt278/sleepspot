package vn.local.sleepspot;

import android.content.*;
import android.util.Log;
import android.view.KeyEvent;

/** Starts Spotify's process quietly before the alarm. No key event is attached, so nothing plays. */
public class PrepareReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        Log.i(AlarmService.TAG, "waking Spotify");
        if (Alarms.next(c) - System.currentTimeMillis() < 120_000) Net.wake(c);      // also used while the app is just open
        c.sendBroadcast(button());
    }

    /** The play button of a headset: works without Spotify's screen, even when it has no media session yet. */
    static void play(Context c) {
        for (int action : new int[]{KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP})
            c.sendBroadcast(button().putExtra(Intent.EXTRA_KEY_EVENT, new KeyEvent(action, KeyEvent.KEYCODE_MEDIA_PLAY)));
    }

    private static Intent button() {
        return new Intent(Intent.ACTION_MEDIA_BUTTON).setComponent(new ComponentName(AlarmService.SPOTIFY,
                "com.spotify.mediasession.mediasession.receiver.MediaButtonReceiver"))
                .addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES);
    }
}
