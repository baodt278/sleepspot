package vn.local.sleepspot;

import android.content.*;
import android.util.Log;

/** Starts Spotify's process quietly before the alarm. No key event is attached, so nothing plays. */
public class PrepareReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        Log.i(AlarmService.TAG, "waking Spotify");
        c.sendBroadcast(new Intent(Intent.ACTION_MEDIA_BUTTON).setComponent(new ComponentName(AlarmService.SPOTIFY,
                "com.spotify.mediasession.mediasession.receiver.MediaButtonReceiver"))
                .addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES));
    }
}
