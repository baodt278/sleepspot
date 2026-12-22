package vn.local.sleepspot.ui.widget;

import static vn.local.sleepspot.core.Lang.tr;

import android.content.Context;
import android.graphics.drawable.*;
import vn.local.sleepspot.core.Greeting;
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
        int n = Prefs.RING_BACK.get(c), pattern = Prefs.RING_PATTERN.get(c);
        return new LayerDrawable(new Drawable[]{new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, colors(t, n)), new Pattern(pattern, Ui.dp(c, 1), 0)});
    }

    /** Greeting and the line under it, for what was saved in RING_HELLO; random is what to show if that says so. */
    public static String[] greeting(Context c, String random) {
        String id = Prefs.RING_HELLO.get(c);
        if (id.equals(Greeting.RANDOM)) id = random;
        if (Greeting.all().contains(id)) return new String[]{tr("hello." + id), tr("hello." + id + "_note")};
        String own = Prefs.RING_TEXT.get(c);
        return new String[]{own.isEmpty() ? tr("hello.time") : own, Prefs.RING_NOTE.get(c)};
    }
}
