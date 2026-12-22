package vn.local.sleepspot.ui;

import static vn.local.sleepspot.core.Lang.tr;
import static vn.local.sleepspot.ui.widget.Ui.*;

import android.app.Dialog;
import android.content.Intent;
import android.widget.*;
import org.json.JSONObject;
import vn.local.sleepspot.R;
import vn.local.sleepspot.data.*;
import vn.local.sleepspot.ui.widget.Clicks;

/** The card with the selection sounds, and the sheet to edit one. */
final class SoundList {
    static final int PICK = 7;        // the answer of the system's file picker

    private SoundList() {}

    static void draw(Screen a) {
        JSONObject now = Store.find(Clicks.all(a), Clicks.chosen(a));
        a.fold("sounds", tr("Âm thanh khi chọn", "Selection sound"), !Prefs.CLICKS.get(a) || now == null ? tr("Đang tắt", "Off") : Clicks.name(now), c -> list(a, c));
    }

    private static void list(Screen a, LinearLayout c) {
        LinearLayout r = box(a, false);
        r.addView(text(a, tr("Kêu theo từng nấc", "Clicks on every step"), 14, DIM, BOLD), new LinearLayout.LayoutParams(0, -2, 1));
        Switch s = new Switch(a);
        s.setChecked(Prefs.CLICKS.get(a));
        s.setContentDescription(tr("Âm thanh khi chọn", "Selection sound"));
        s.setOnCheckedChangeListener((v, on) -> { Prefs.CLICKS.set(a, on); a.render(); if (on) Clicks.preview(a); });
        r.addView(s);
        c.addView(r, wide(a, 4));
        if (!Prefs.CLICKS.get(a)) return;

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

    static void edit(Screen a, JSONObject o) {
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
}
