package vn.local.sleepspot.data;

import android.content.Intent;

/** What the alarm is doing right now, shared by the service that rings and the screen that shows it. Main thread only. */
public final class Ringing {
    public static boolean on;
    public static String status = "";      // "title\nartist", or a single line of news
    public static String greeting = "";    // the random one of this alarm, see core/Greeting
    public static Screen screen;           // the open alarm screen, or null
    public static boolean front;           // it is what the user sees now
    public static String testUri;          // plays this instead of a random playlist, set only by TestReceiver

    public interface Screen {
        void refresh();
        void close();
        void startActivity(Intent i);
    }

    private Ringing() {}
}
