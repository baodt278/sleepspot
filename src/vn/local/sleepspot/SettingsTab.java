package vn.local.sleepspot;

import static vn.local.sleepspot.Ui.*;

import android.app.Dialog;
import android.content.*;
import android.net.Uri;
import android.provider.Settings;
import android.widget.*;
import org.json.JSONObject;

final class SettingsTab {
    static final int PICK = 7;

    static void draw(MainActivity a) {
        SharedPreferences p = Alarms.prefs(a);
        a.title(tr("Cài đặt", "Settings"));

        boolean missing = missing(a);
        if (missing) access(a);              // nothing works without these, so they come first
        a.slider(a.panel(tr("Thời gian để chìm vào giấc ngủ", "Time to fall asleep")), 0, 45, p.getInt("fall", 14),
                n -> n + tr(" phút", " min"), false, v -> p.edit().putInt("fall", v).apply());
        LinearLayout lang = a.panel(tr("Ngôn ngữ", "Language"));
        LinearLayout seg = box(a, false);
        seg.setBackground(round(a, 24, BG));
        seg.setPadding(dp(a, 4), dp(a, 4), dp(a, 4), dp(a, 4));
        for (String[] l : new String[][]{{"vi", "Tiếng Việt"}, {"en", "English"}}) {
            boolean on = l[0].equals("en") == EN;
            TextView t = a.small(l[1], v -> { if (!on) { p.edit().putString("lang", l[0]).apply(); a.swap(); } });
            t.setBackground(round(a, 22, on ? GOLD : BG));
            t.setTextColor(on ? ON : DIM);
            seg.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        }
        lang.addView(seg, wide(a, 10));
        if (!missing) access(a);
        updates(a, p);
    }

    private static void access(MainActivity a) {
        a.fold("permissions", tr("Quyền cần cấp", "Permissions"), missing(a) ? tr("Còn quyền chưa cấp", "Some are missing") : tr("Đã cấp đủ quyền chính", "Main ones granted"), missing(a), c -> permissions(a, c));
    }

    private static boolean notifications(MainActivity a) {
        String l = Settings.Secure.getString(a.getContentResolver(), "enabled_notification_listeners");
        return l != null && l.contains(a.getPackageName() + "/");
    }
    static boolean missing(MainActivity a) { return !notifications(a) || !Settings.canDrawOverlays(a); }

    private static void updates(MainActivity a, SharedPreferences p) {
        LinearLayout c = a.panel(tr("Cập nhật", "Updates"));
        TextView state = text(a, Updater.state(a), 14, DIM, BOLD);
        c.addView(state, wide(a, 4));
        a.toggle(c, tr("Tự động cập nhật", "Update automatically"), tr("Tự tải bản mới, bạn chạm để cài", "Downloads by itself, you tap to install"),
                Updater.auto(a), on -> { p.edit().putBoolean("autoUpdate", on).apply(); Updater.schedule(a); });
        c.addView(a.small(tr("Kiểm tra ngay", "Check now"), v -> Updater.check(a, true)), wide(a, 12));
    }

    private static void permissions(MainActivity a, LinearLayout c) {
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

    static void sounds(MainActivity a, SharedPreferences p) {
        JSONObject now = Store.find(Clicks.all(a), Clicks.chosen(a));
        a.fold("sounds", tr("Âm thanh khi chọn", "Selection sound"), !Clicks.on(a) || now == null ? tr("Đang tắt", "Off") : Clicks.name(now), false, c -> soundList(a, p, c));
    }

    private static void soundList(MainActivity a, SharedPreferences p, LinearLayout c) {
        LinearLayout r = box(a, false);
        r.addView(text(a, tr("Kêu theo từng nấc", "Clicks on every step"), 14, DIM, BOLD), new LinearLayout.LayoutParams(0, -2, 1));
        Switch s = new Switch(a);
        s.setChecked(Clicks.on(a));
        s.setContentDescription(tr("Âm thanh khi chọn", "Selection sound"));
        s.setOnCheckedChangeListener((v, on) -> { p.edit().putBoolean("clicks", on).apply(); a.render(); if (on) Clicks.preview(a); });
        r.addView(s);
        c.addView(r, wide(a, 4));
        if (!Clicks.on(a)) return;

        String chosen = Clicks.chosen(a);
        for (JSONObject o : Clicks.all(a)) {
            String id = o.optString("id");
            boolean on = id.equals(chosen);
            LinearLayout row = box(a, false);
            row.setPadding(0, dp(a, 4), 0, dp(a, 4));
            RadioButton b = new RadioButton(a);
            b.setChecked(on); b.setClickable(false);
            row.addView(b);
            LinearLayout name = a.label(Clicks.name(o), id.startsWith("file_") ? tr("Của bạn", "Yours") : "", DIM);
            name.setPadding(dp(a, 8), 0, 0, 0);
            row.addView(name, new LinearLayout.LayoutParams(0, -2, 1));
            ImageView e = icon(a, R.drawable.ic_edit, DIM, 44);
            e.setPadding(dp(a, 12), dp(a, 12), dp(a, 12), dp(a, 12));
            e.setContentDescription(tr("Sửa ", "Edit ") + Clicks.name(o));
            e.setOnClickListener(v -> edit(a, o));
            row.addView(e);
            row.setOnClickListener(v -> { Clicks.choose(a, id); a.render(); });
            c.addView(row);
        }
        c.addView(a.small(tr("+ Thêm từ máy (dưới 3 giây)", "+ Add a file (under 3 seconds)"), v -> a.startActivityForResult(
                new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("audio/*"), PICK)), wide(a, 10));
        if (!Clicks.complete(a)) c.addView(a.small(tr("Khôi phục âm thanh gốc", "Restore built-in sounds"),
                v -> { Clicks.restore(a); Clicks.load(a); a.render(); }), wide(a, 8));
    }

    static void edit(MainActivity a, JSONObject o) {
        String id = o.optString("id");
        LinearLayout c = box(a, true);
        Dialog d = a.sheet(c);
        c.addView(text(a, tr("Sửa âm thanh", "Edit sound"), 20, TEXT, BOLD));
        EditText name = a.field(tr("Tên", "Name"), Clicks.name(o));
        c.addView(name, wide(a, 14));
        c.addView(a.delete(() -> { Clicks.remove(a, id); d.dismiss(); a.render(); }), wide(a, 12));
        a.buttons(c, d, tr("Lưu", "Save"), true, () -> {
            String n = name.getText().toString().trim();
            if (!n.isEmpty() && !n.equals(Clicks.name(o))) Store.set(a, Clicks.KEY, id, "name", n);
            a.render();
        });
        d.show();
    }

    private static void row(MainActivity a, LinearLayout parent, String name, String why, Boolean ok, Intent open) {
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
