package vn.local.sleepspot;

import static vn.local.sleepspot.Ui.tr;

import android.content.Context;
import android.graphics.drawable.*;

/** How the alarm screen looks: its background colours, pattern and greeting. */
final class RingLook {
    // Dark enough for white text from top to bottom.
    private static final int[][] BACKS = {{0xFF000000, 0xFF000000, 0xFF000000}, {0xFF2B1B5A, 0xFF8A2F6B, 0xFFC4572F}, {0xFF16305E, 0xFF7A4A86, 0xFFC2663F},
            {0xFF04263B, 0xFF07506B, 0xFF0B7D86}, {0xFF0A2A1E, 0xFF14543A, 0xFF3C7A3B}, {0xFF0B1A3A, 0xFF0E5A5E, 0xFF5A3A93}, {0xFF5B1E4F, 0xFFA83268, 0xFFB5487F}};

    static String[] names() {
        return new String[]{tr("Theo màu ứng dụng", "Match the app"), tr("Đen tuyền", "Pure black"), tr("Hoàng hôn", "Sunset"), tr("Bình minh", "Sunrise"),
                tr("Biển sâu", "Deep sea"), tr("Rừng", "Forest"), tr("Cực quang", "Aurora"), tr("Hồng", "Rose")};
    }

    static int[] colors(Theme t, int n) { return n == 0 ? t.ring : BACKS[n - 1]; }

    static Drawable background(Context c, Theme t) {
        int n = Alarms.prefs(c).getInt("ringBack", 0), pattern = Alarms.prefs(c).getInt("ringPattern", 0);
        return new LayerDrawable(new Drawable[]{new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, colors(t, n)), new Pattern(pattern, Ui.dp(c, 1), 0)});
    }

    static String hello(Context c) { return tr("Đến giờ dậy rồi", "Time to wake up"); }
}
