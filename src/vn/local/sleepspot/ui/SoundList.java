package vn.local.sleepspot.ui;

import static vn.local.sleepspot.core.Lang.tr;
import static vn.local.sleepspot.ui.widget.Ui.*;

import android.app.Dialog;
import android.content.Intent;
import android.view.Gravity;
import android.widget.*;
import java.util.List;
import org.json.JSONObject;
import vn.local.sleepspot.R;
import vn.local.sleepspot.data.*;
import vn.local.sleepspot.ui.widget.*;

/** The card with the selection sounds, and the sheet to edit one. */
final class SoundList {
    static final int PICK = 7;        // the answer of the system's file picker

    private SoundList() {}

    static void draw(Screen a) {
        JSONObject now = Store.find(Clicks.all(a), Clicks.chosen(a));
        a.fold("sounds", tr("sounds.title"), !Prefs.CLICKS.get(a) || now == null ? tr("sounds.off") : Clicks.name(now), c -> list(a, c));
    }

    private static void list(Screen a, LinearLayout c) {
        a.toggle(c, R.drawable.ic_volume, tr("sounds.switch"), "", Prefs.CLICKS.get(a), on -> { Prefs.CLICKS.set(a, on); if (on) Clicks.preview(a); });
        if (!Prefs.CLICKS.get(a)) return;

        String chosen = Clicks.chosen(a);
        List<JSONObject> l = Clicks.all(a);
        int at = 0;
        while (at < l.size() && !l.get(at).optString("id").equals(chosen)) at++;
        Tiles.options(a, c, R.drawable.ic_volume, tr("sounds.title"), l.size(), at, i -> {
            JSONObject o = l.get(i);
            String id = o.optString("id");
            boolean on = id.equals(chosen);
            FrameLayout f = Tiles.high(a, new FrameLayout(a), 56);
            FrameLayout.LayoutParams wp = new FrameLayout.LayoutParams(-1, -1);
            wp.rightMargin = dp(a, 28);          // the pencil sits there
            f.addView(new WaveSample(a, id, on), wp);
            ImageView e = icon(a, R.drawable.ic_edit, DIM, 40);
            e.setPadding(dp(a, 11), dp(a, 4), dp(a, 4), dp(a, 11));
            e.setContentDescription(tr("sounds.edit", Clicks.name(o)));
            e.setOnClickListener(Tiles.then(() -> edit(a, o)));
            f.addView(e, new FrameLayout.LayoutParams(dp(a, 40), dp(a, 40), Gravity.TOP | Gravity.END));
            return Tiles.tile(a, Clicks.name(o), BG, TEXT, on, f, () -> { Clicks.choose(a, id); a.render(); });
        });
        c.addView(a.small(tr("sounds.add_button"), v -> a.startActivityForResult(
                new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("audio/*"), PICK)), wide(a, 10));
        if (!Clicks.complete(a)) c.addView(a.small(tr("sounds.restore"),
                v -> { Clicks.restore(a); Clicks.load(a); a.render(); }), wide(a, 8));
    }

    static void edit(Screen a, JSONObject o) {
        String id = o.optString("id");
        LinearLayout c = box(a, true);
        Dialog d = a.sheet(c);
        Tiles.header(a, c, R.drawable.ic_volume, tr("sounds.edit_title"), Clicks.name(o));
        LinearLayout.LayoutParams wp = wide(a, 14);
        wp.height = dp(a, 56);
        c.addView(new WaveSample(a, id, true), wp);
        EditText name = a.field(tr("app.name"), Clicks.name(o));
        c.addView(name, wide(a, 14));
        c.addView(a.delete(() -> { Clicks.remove(a, id); d.dismiss(); a.render(); }), wide(a, 12));
        a.buttons(c, d, tr("app.save"), true, () -> {
            String n = name.getText().toString().trim();
            if (!n.isEmpty() && !n.equals(Clicks.name(o))) Store.set(a, Clicks.KEY, id, "name", n);
            a.render();
        });
        d.show();
    }
}
