package vn.local.sleepspot;

import android.app.job.*;
import android.util.Log;

/** Daily look for a new release. */
public class UpdateJob extends JobService {
    @Override public boolean onStartJob(JobParameters p) {
        if (AlarmService.ringing || !Updater.auto(this)) return false;
        new Thread(() -> {
            try { if (Updater.fetch(this)) Updater.announce(this); }
            catch (Exception e) { Log.w(AlarmService.TAG, "update job", e); }
            jobFinished(p, false);
        }).start();
        return true;
    }
    @Override public boolean onStopJob(JobParameters p) { return false; }
}
