package vn.local.sleepspot;

import android.app.Application;
import vn.local.sleepspot.data.Journal;
import vn.local.sleepspot.update.Updater;

/** The app's process, whatever it was started for. */
public class App extends Application {
    @Override public void onCreate() {
        super.onCreate();
        Journal.start(this, Updater.installed(this).versionName);
    }
}
