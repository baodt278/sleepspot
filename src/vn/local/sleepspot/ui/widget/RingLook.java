package vn.local.sleepspot.ui.widget;

import static vn.local.sleepspot.core.Lang.tr;

import android.content.Context;
import android.graphics.drawable.*;
import vn.local.sleepspot.core.*;
import vn.local.sleepspot.data.*;

/** How the alarm screen looks: its background colours, pattern and greeting. */
public final class RingLook {
    // Dark enough for white text from top to bottom.
    private static final int[][] BACKS = {{0xFF000000, 0xFF000000, 0xFF000000}, {0xFF2B1B5A, 0xFF8A2F6B, 0xFFC4572F}, {0xFF16305E, 0xFF7A4A86, 0xFFC2663F},
            {0xFF04263B, 0xFF07506B, 0xFF0B7D86}, {0xFF0A2A1E, 0xFF14543A, 0xFF3C7A3B}, {0xFF0B1A3A, 0xFF0E5A5E, 0xFF5A3A93}, {0xFF5B1E4F, 0xFFA83268, 0xFFB5487F}};

    public static String[] names() {
        return new String[]{tr("ringback.match_the_app"), tr("ringback.pure_black"), tr("ringback.sunset"), tr("ringback.sunrise"),
                tr("ringback.deep_sea"), tr("ringback.forest"), tr("ringback.aurora"), tr("ringback.rose")};
    }

    public static int[] colors(Theme t, int n) { return n == 0 ? t.ring : BACKS[n - 1]; }

    public static Drawable background(Context c, Theme t) {
        return new LayerDrawable(new Drawable[]{new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, colors(t, Prefs.RING_BACK.get(c))), new Pattern(pattern(c), Ui.dp(c, 1), 0)});
    }

    /** The still pattern; none under a moving one. */
    public static int pattern(Context c) { return Prefs.RING_MOTION.get(c).isEmpty() ? Prefs.RING_PATTERN.get(c) : 0; }

    /** What moves behind everything, for the choice "weather" what fits the sky; "" if nothing does. now may be null. */
    public static String scene(Context c, Weather.Now now) {
        String id = Prefs.RING_MOTION.get(c);
        return !id.equals("weather") ? id : now == null ? "clouds" : Weather.scene(now.sky, now.night);
    }

    /** Greeting and the line under it, for what was saved in RING_HELLO; random is what to show if that says so. */
    public static String[] greeting(Context c, String random) {
        String id = chosen(c);
        if (id.equals(Greeting.RANDOM)) id = random;
        return Greeting.all().contains(id) ? new String[]{tr("hello." + id), tr("hello." + id + "_note")} : own(c);
    }

    /** What is really shown: the usual greeting as long as the user has not written one. */
    public static String chosen(Context c) {
        String id = Prefs.RING_HELLO.get(c);
        return id.equals(Greeting.RANDOM) || Greeting.all().contains(id) ? id : written(c) ? Greeting.OWN : Greeting.USUAL;
    }
    public static boolean written(Context c) { return !Prefs.RING_TEXT.get(c).isEmpty() || !Prefs.RING_NOTE.get(c).isEmpty(); }
    public static String[] own(Context c) { return words(Prefs.RING_TEXT.get(c), Prefs.RING_NOTE.get(c)); }

    /** The user's words, with the usual greeting for what was left empty. */
    public static String[] words(String hello, String note) {
        boolean none = hello.isEmpty() && note.isEmpty();
        return new String[]{hello.isEmpty() ? tr("hello.time") : hello, none ? tr("hello.time_note") : note};
    }
}
