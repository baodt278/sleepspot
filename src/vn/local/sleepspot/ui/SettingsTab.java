package vn.local.sleepspot.ui;

import static vn.local.sleepspot.core.Lang.*;
import static vn.local.sleepspot.ui.widget.Ui.*;

import android.content.*;
import android.net.Uri;
import android.provider.Settings;
import android.widget.*;
import vn.local.sleepspot.data.Prefs;
import vn.local.sleepspot.update.Updater;

/** The last tab: sleep, language, permissions and updates. */
final class SettingsTab {

    static void draw(Screen a) {
        a.title(tr("Cài đặt", "Settings"));

        boolean missing = missing(a);
        if (missing) access(a);              // nothing works without these, so they come first
        a.slider(a.panel(tr("Thời gian để chìm vào giấc ngủ", "Time to fall asleep")), 0, 45, Prefs.FALL_ASLEEP.get(a),
                n -> n + tr(" phút", " min"), false, v -> Prefs.FALL_ASLEEP.set(a, v));
        LinearLayout lang = a.panel(tr("Ngôn ngữ", "Language"));
        LinearLayout seg = box(a, false);
        seg.setBackground(round(a, 24, BG));
        seg.setPadding(dp(a, 4), dp(a, 4), dp(a, 4), dp(a, 4));
        for (String[] l : new String[][]{{"vi", "Tiếng Việt"}, {"en", "English"}}) {
            boolean on = l[0].equals("en") == EN;
            TextView t = a.small(l[1], v -> { if (!on) { Prefs.LANGUAGE.set(a, l[0]); a.swap(); } });
            t.setBackground(round(a, 22, on ? GOLD : BG));
            t.setTextColor(on ? ON : DIM);
            seg.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        }
        lang.addView(seg, wide(a, 10));
        if (!missing) access(a);
        updates(a);
    }

    private static void access(Screen a) {
        a.fold("permissions", tr("Quyền cần cấp", "Permissions"), missing(a) ? tr("Còn quyền chưa cấp", "Some are missing") : tr("Đã cấp đủ quyền chính", "Main ones granted"), missing(a), c -> permissions(a, c));
    }

    private static boolean notifications(Screen a) {
        String l = Settings.Secure.getString(a.getContentResolver(), "enabled_notification_listeners");
        return l != null && l.contains(a.getPackageName() + "/");
    }
    static boolean missing(Screen a) { return !notifications(a) || !Settings.canDrawOverlays(a); }

    private static void updates(Screen a) {
        LinearLayout c = a.panel(tr("Cập nhật", "Updates"));
        TextView state = text(a, UpdateSheet.state(a), 14, DIM, BOLD);
        c.addView(state, wide(a, 4));
        a.toggle(c, tr("Tự động cập nhật", "Update automatically"), tr("Tự tải bản mới, bạn chạm để cài", "Downloads by itself, you tap to install"),
                Prefs.AUTO_UPDATE.get(a), on -> { Prefs.AUTO_UPDATE.set(a, on); Updater.schedule(a); });
        c.addView(a.small(tr("Kiểm tra ngay", "Check now"), v -> UpdateSheet.check(a, true)), wide(a, 12));
    }

    private static void permissions(Screen a, LinearLayout c) {
        Uri me = Uri.parse("package:" + a.getPackageName());
        row(a, c, tr("Truy cập thông báo", "Notification access"), tr("Để điều khiển Spotify", "Controls Spotify"),
                notifications(a), new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
        row(a, c, tr("Hiển thị trên ứng dụng khác", "Display over other apps"), tr("Để mở Spotify khi tắt màn hình", "Opens Spotify when the screen is off"),
                Settings.canDrawOverlays(a), new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, me));
        row(a, c, tr("Màn hình khóa và cửa sổ nền", "Lock screen and pop-ups"), tr("Quyền riêng của MIUI, tự kiểm tra", "MIUI only, check it yourself"),
                null, new Intent("miui.intent.action.APP_PERM_EDITOR").putExtra("extra_pkgname", a.getPackageName()));
        row(a, c, tr("Tự khởi chạy, không hạn chế pin", "Autostart, no battery limits"), tr("Để hệ thống không tắt báo thức", "Keeps the alarm alive"),
                null, new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, me));
    }

    private static void row(Screen a, LinearLayout parent, String name, String why, Boolean ok, Intent open) {
        LinearLayout r = box(a, false);
        r.setPadding(0, dp(a, 12), 0, dp(a, 12));
        r.addView(a.label(name, why, DIM), new LinearLayout.LayoutParams(0, -2, 1));
        TextView s = text(a, ok == null ? tr("Mở", "Open") : ok ? tr("Đã cấp", "Granted") : tr("Cấp quyền", "Grant"), 14, ok != null && ok ? a.good() : GOLD, BOLD);
        s.setPadding(dp(a, 12), 0, 0, 0);
        r.addView(s);
        r.setOnClickListener(v -> {
            try { a.startActivity(open); } catch (Exception e) {
                a.startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + a.getPackageName())));
            }
        });
        parent.addView(r);
    }
}
