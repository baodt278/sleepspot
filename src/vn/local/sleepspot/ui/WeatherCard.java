package vn.local.sleepspot.ui;

import static vn.local.sleepspot.core.Lang.tr;
import static vn.local.sleepspot.ui.widget.Ui.*;

import android.app.Dialog;
import android.content.*;
import android.provider.Settings;
import android.util.Log;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import java.util.List;
import vn.local.sleepspot.R;
import vn.local.sleepspot.core.*;
import vn.local.sleepspot.data.*;
import vn.local.sleepspot.ui.widget.*;
import vn.local.sleepspot.weather.*;

/** The weather on the alarm screen: the switch, where the user lives, and the piece that shows it. */
final class WeatherCard {
    static final int ASK = 8;                   // the answer of the system's permission question
    private static final long OLD = 30 * 60_000L, MOVED = 3 * 3600_000L;
    private static Runnable allowed, denied, back;      // back: once the user returns from the page with the location switch

    private WeatherCard() {}

    static void draw(Screen a) {
        boolean on = Prefs.WEATHER.get(a), known = !Prefs.PLACE.get(a).isEmpty();
        a.fold("weather", tr("weather.title"), on ? place(a) : tr("weather.off"), c -> {
            if (on) {
                FrameLayout f = new FrameLayout(a);
                f.setBackground(card(a, RingLook.scene("weather", Forecast.at(a, System.currentTimeMillis())), RingLook.colors(a.theme, Prefs.RING_BACK.get(a)), Motion.MIDDLE));
                f.setPadding(dp(a, 12), dp(a, 18), dp(a, 12), dp(a, 18));
                Weather.Now now = Forecast.at(a, System.currentTimeMillis());
                View v = now == null ? Screen.center(text(a, tr("weather.waiting"), 15, WHITE, BOLD)) : row(a, now);
                f.addView(v, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
                c.addView(f, wide(a, 4));
            }
            a.toggle(c, R.drawable.ic_cloud, tr("weather.switch"), tr("weather.switch_note"), on, x -> {
                if (x && !known) { where(a, true); return; }        // stays off until there is a place
                Prefs.WEATHER.set(a, x);
                if (x) Forecast.refresh(a, OLD, a::render);
            });
            if (known) c.addView(a.small(tr("weather.change", place(a)), v -> where(a, false)), wide(a, 14));
            if (known && Prefs.PLACE_GPS.get(a)) a.toggle(c, R.drawable.ic_here, tr("weather.page"), tr("weather.page_note"), Prefs.PLACE_PAGE.get(a), x -> Prefs.PLACE_PAGE.set(a, x));
            Tiles.tip(a, c, tr("weather.privacy"), DIM);
        });
    }
    private static String place(Context c) { return Prefs.PLACE_GPS.get(c) ? tr("weather.here") : Prefs.PLACE_NAME.get(c); }

    /** Whenever the app comes to the front. Someone who chose "where I am" may have travelled. */
    static void onOpen(Screen a) {
        Runnable next = back;
        back = null;
        if (next != null) { next.run(); return; }
        if (!Forecast.wanted(a)) return;
        long now = System.currentTimeMillis();
        if (!Prefs.PLACE_GPS.get(a) || !Here.allowed(a) || Math.abs(now - Prefs.PLACE_LOOKED.get(a)) < MOVED) { Forecast.refresh(a, OLD, () -> redraw(a)); return; }
        Prefs.PLACE_LOOKED.save(a, now);        // first, so that the page opens once and not again on the way back
        if (!Here.on(a) && Prefs.PLACE_PAGE.get(a)) { back = () -> follow(a); page(a); return; }
        follow(a);
    }
    private static void follow(Screen a) {
        Here.find(a, at -> {
            if (at != null && Prefs.PLACE_GPS.get(a) && !at.equals(Prefs.PLACE.get(a))) Forecast.place(a, "", at, true);
            Forecast.refresh(a, OLD, () -> redraw(a));
        });
    }
    /** No app may turn on the location itself, so this is as close as it gets. */
    private static void page(Screen a) {
        try { a.startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NO_HISTORY)); } catch (ActivityNotFoundException e) { Log.w(Parts.TAG, "location settings", e); }
    }
    private static void redraw(Screen a) { if (!a.isDestroyed() && a.tab == Screen.LOOKS) a.render(); }

    /** Asks where the user is. With show, the weather is turned on once there is an answer. */
    static void where(Screen a, boolean show) {
        LinearLayout c = box(a, true), list = box(a, true);
        Dialog d = a.sheet(c);
        Tiles.header(a, c, R.drawable.ic_place, tr("weather.where"), tr("weather.where_why"));
        TextView note = text(a, "", 14, DIM, BOLD);
        note.setVisibility(View.GONE);
        d.setOnDismissListener(x -> { allowed = denied = back = null; if (!a.isDestroyed()) a.render(); });

        Pick pick = (name, at, gps) -> {
            Forecast.place(a, name, at, gps);
            if (show) Prefs.WEATHER.save(a, true);
            Forecast.refresh(a, 0, () -> redraw(a));
            if (d.isShowing()) d.dismiss();
        };
        boolean[] busy = {false};
        c.addView(pill(a, R.drawable.ic_here, tr("weather.use_here"), GOLD, ON, v -> {
            if (busy[0]) return;
            Runnable look = () -> {
                if (!Here.on(a)) { say(note, tr("weather.gps_off"), a.bad()); return; }
                busy[0] = true;
                say(note, tr("weather.looking"), DIM);
                Here.find(a, at -> {
                    busy[0] = false;
                    if (!d.isShowing()) return;
                    if (at == null) say(note, tr("weather.not_here"), a.bad()); else pick.at("", at, true);
                });
            };
            Runnable start = () -> { if (Here.on(a)) look.run(); else note.post(() -> { back = look; page(a); }); };      // later: the answer to the permission comes just before onResume, which would take back at once
            if (Here.allowed(a)) { start.run(); return; }
            allowed = start;
            denied = () -> say(note, tr("weather.not_allowed"), a.bad());
            a.requestPermissions(Here.PERMISSIONS, ASK);
        }), wide(a, 16));

        LinearLayout r = box(a, false);
        EditText e = a.field(tr("weather.type"), "");
        e.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        r.addView(e, new LinearLayout.LayoutParams(0, -2, 1));
        Runnable search = () -> {
            String typed = e.getText().toString().trim();
            if (busy[0] || typed.isEmpty()) return;
            busy[0] = true;
            a.getSystemService(InputMethodManager.class).hideSoftInputFromWindow(e.getWindowToken(), 0);
            list.removeAllViews();
            say(note, tr("weather.searching"), DIM);
            String language = Lang.id();
            new Thread(() -> {
                List<Forecast.Place> found = null;
                try { found = Forecast.search(typed, language); } catch (Exception x) { Log.w(Parts.TAG, "place search: " + x.getClass().getSimpleName()); }
                List<Forecast.Place> l = found;
                a.runOnUiThread(() -> {
                    busy[0] = false;
                    if (!d.isShowing()) return;
                    if (l == null) say(note, tr("weather.no_internet"), a.bad());
                    else if (l.isEmpty()) say(note, tr("weather.not_found"), a.bad());
                    else {
                        note.setVisibility(View.GONE);
                        for (Forecast.Place p : l) Tiles.line(a, list, p.name, p.where, false, () -> pick.at(p.name, p.at, false));
                    }
                });
            }).start();
        };
        TextView go = a.small(tr("weather.search"), v -> search.run());
        go.setPadding(dp(a, 18), dp(a, 14), dp(a, 18), dp(a, 14));
        LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(-2, -2);
        gp.leftMargin = dp(a, 8);
        r.addView(go, gp);
        e.setOnEditorActionListener((v, action, key) -> { search.run(); return true; });
        c.addView(r, wide(a, 12));
        c.addView(note, wide(a, 12));
        c.addView(list, wide(a, 4));
        c.addView(a.small(tr("app.cancel"), v -> d.dismiss()), wide(a, 14));
        d.show();
    }
    private interface Pick { void at(String name, String at, boolean gps); }
    private static void say(TextView note, String s, int color) { note.setText(s); note.setTextColor(color); note.setVisibility(View.VISIBLE); }

    static void answered(boolean yes) {
        Runnable r = yes ? allowed : denied;
        allowed = denied = null;
        if (r != null) r.run();
    }

    /** "27° · Có mây" with its picture, and what the next hours bring. White, for the alarm screen. */
    static View row(Context c, Weather.Now n) {
        LinearLayout r = box(c, false);
        r.addView(icon(c, picture(n), WHITE, 34));
        LinearLayout t = box(c, true);
        t.setPadding(dp(c, 12), 0, 0, 0);
        t.addView(text(c, tr("weather.now", n.temp, tr("sky." + n.sky)), 17, WHITE, BOLD));
        String next = tr("weather.next", n.low, n.high);
        t.addView(text(c, n.advice.isEmpty() ? next : next + " · " + tr("advice." + n.advice), 14, 0xD9FFFFFF, BOLD));
        r.addView(t);
        return r;
    }
    private static int picture(Weather.Now n) {
        switch (n.sky) {
            case "clear": return n.night ? R.drawable.ic_moon : R.drawable.ic_sun;
            case "fog": return R.drawable.ic_fog;
            case "drizzle": case "rain": return R.drawable.ic_rain;
            case "snow": return R.drawable.ic_snow;
            case "storm": return R.drawable.ic_storm;
            default: return R.drawable.ic_cloud;
        }
    }
}
