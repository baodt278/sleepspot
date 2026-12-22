package vn.local.sleepspot;

import android.app.job.*;
import android.util.Log;
import vn.local.sleepspot.data.*;
import vn.local.sleepspot.update.Updater;

/** Daily look for a new release. */
public class UpdateJob extends JobService {
    @Override public boolean onStartJob(JobParameters p) {
        if (Ringing.on || !Prefs.AUTO_UPDATE.get(this)) return false;
        new Thread(() -> {
            try { if (Updater.fetch(this)) Updater.announce(this); }
            catch (Exception e) { Log.w(Parts.TAG, "update job", e); }
            jobFinished(p, false);
        }).start();
        return true;
    }
    @Override public boolean onStopJob(JobParameters p) { return false; }
}
