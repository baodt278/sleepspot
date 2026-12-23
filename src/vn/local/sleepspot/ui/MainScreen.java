package vn.local.sleepspot.ui;

import static vn.local.sleepspot.core.Lang.tr;
import static vn.local.sleepspot.ui.widget.Ui.*;

import android.content.Intent;
import android.graphics.*;
import android.graphics.drawable.ColorDrawable;
import android.os.*;
import android.view.*;
import android.widget.*;
import vn.local.sleepspot.R;
import vn.local.sleepspot.alarm.*;
import vn.local.sleepspot.core.*;
import vn.local.sleepspot.data.*;
import vn.local.sleepspot.spotify.*;
import vn.local.sleepspot.ui.widget.*;
import vn.local.sleepspot.update.Updater;
import vn.local.sleepspot.weather.Here;

/** The main window: the four tabs, the bar to switch between them, and the first-run questions on top. */
public class MainScreen extends Screen {
    private static final long MIN = SleepPlan.MIN;
    private static final int[] ICONS = {R.drawable.ic_moon, R.drawable.ic_alarm, R.drawable.ic_palette, R.drawable.ic_tune};

    private LinearLayout nav;
    private FrameLayout frame;
    private ScrollView scroll;
    private SleepTab sleep;
    private Welcome welcome;
    private final Handler h = new Handler(Looper.getMainLooper());
    private final Runnable everyMinute = this::minute;

    @Override protected void onCreate(Bundle b) {
        theme = apply(this);
        super.onCreate(b);
        Welcome.check(this);
        Clicks.load(this);
        sleep = new SleepTab(this);
        fresh = true;
        frame = new FrameLayout(this);
        setContentView(frame);
        build();
        tab = b != null ? b.getInt("tab") : getIntent().getIntExtra("tab", 0);
        int y = b != null ? b.getInt("y") : getIntent().getIntExtra("y", 0);
        scroll.post(() -> scroll.scrollTo(0, y));
        if (Welcome.due(this)) welcome = new Welcome(this, frame, this::welcomed);
    }

    /** All questions answered. Without the permissions the alarm cannot play, so go there next. */
    private void welcomed() {
        welcome = null;
        go(SettingsTab.missing(this) ? SETTINGS : SLEEP);
        UpdateSheet.onOpen(this);
    }
    @Override public void onBackPressed() { if (welcome == null || !welcome.back()) super.onBackPressed(); }

    /** Everything that depends on the theme colours. */
    private void build() {
        LinearLayout root = box(this, true);
        root.setBackgroundColor(BG);
        scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        page = box(this, true);
        page.setPadding(dp(this, 20), dp(this, 24), dp(this, 20), dp(this, 28));
        scroll.addView(page);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        nav = box(this, false);
        nav.setBackgroundColor(CARD);
        root.addView(nav, new LinearLayout.LayoutParams(-1, dp(this, 68)));
        frame.removeAllViews();
        frame.addView(root);
    }

    @Override protected void onSaveInstanceState(Bundle b) { super.onSaveInstanceState(b); b.putInt("tab", tab); b.putInt("y", scroll.getScrollY()); }
    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); tab = i.getIntExtra("tab", tab); if (i.hasExtra("y")) scroll.postDelayed(() -> scroll.scrollTo(0, i.getIntExtra("y", 0)), 400); }
    @Override protected void onResume() {
        super.onResume();
        TestHands.front = this;
        if (Theme.of(this) != theme || !Lang.id().equals(Prefs.LANGUAGE.get(this))) { recreate(); return; }
        Alarms.look(this);
        Preload.back(this);
        Preload.front = this::render;
        TrialPlay.back();
        render();
        h.postDelayed(everyMinute, MIN - System.currentTimeMillis() % MIN + 50);
        showDemo();
        Updater.schedule(this);
        Preload.warm(this);
        if (welcome == null) UpdateSheet.onOpen(this);
        WeatherCard.onOpen(this);
    }
    @Override protected void onPause() { TestHands.front = null; Preload.front = null; Backup.quiet(); h.removeCallbacks(everyMinute); super.onPause(); }

    @Override public void onWindowFocusChanged(boolean on) { super.onWindowFocusChanged(on); Net.focused = on; }

    @Override protected void onDestroy() { TestHands.sheet = null; super.onDestroy(); }

    /** Changes the look or the language with a cross-fade instead of a flash. */
    @Override void swap() {
        // The graphics chip copies what it has on the screen anyway; to paint it all once more would take several pictures' time
        Bitmap before = Bitmap.createBitmap(frame.getWidth(), frame.getHeight(), Bitmap.Config.ARGB_8888);
        int[] at = new int[2];
        frame.getLocationInWindow(at);
        PixelCopy.request(getWindow(), new Rect(at[0], at[1], at[0] + frame.getWidth(), at[1] + frame.getHeight()), before,
                done -> { if (!isDestroyed()) swap(done == PixelCopy.SUCCESS ? before : null); }, h);
    }
    private void swap(Bitmap before) {
        int y = scroll.getScrollY();
        if (Theme.of(this) == theme) Languages.use(this);
        else {
            theme = apply(this);
            Window w = getWindow();
            w.setBackgroundDrawable(new ColorDrawable(BG));
            w.setStatusBarColor(BG);
            w.setNavigationBarColor(CARD);
            w.getDecorView().setSystemUiVisibility(theme.light ? View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR : 0);
            build();
        }
        render();
        scroll.post(() -> scroll.scrollTo(0, y));
        if (before == null) return;
        ImageView old = new ImageView(this);
        old.setImageBitmap(before);
        old.setClickable(true);          // no taps on what is still changing
        frame.addView(old, new FrameLayout.LayoutParams(-1, -1));
        old.animate().alpha(0).setStartDelay(40).setDuration(380).withEndAction(() -> frame.removeView(old)).start();
    }

    @Override public void onRequestPermissionsResult(int code, String[] names, int[] results) {
        if (code == WeatherCard.ASK) WeatherCard.answered(Here.allowed(this));
    }

    @Override protected void onActivityResult(int code, int result, Intent data) {
        if (result != RESULT_OK || data == null || data.getData() == null) return;
        if (code == AlarmTab.PICK) { AlarmTab.picked(this, data.getData()); render(); }
        if (code != SoundList.PICK) return;
        String error = Clicks.add(this, data.getData());
        Toast.makeText(this, error == null ? tr("sounds.added") : error, Toast.LENGTH_LONG).show();
        render();
    }

    public static int demo;     // set only by TestReceiver, to look at the sheets without touching the phone
    private void showDemo() {
        int x = demo; demo = 0;
        if (x == 1) AlarmSheets.confirm(this, System.currentTimeMillis() + 464 * MIN, 0); else if (x == 2) sleep.choose(); else if (x == 3) AlarmSheets.pick(this, System.currentTimeMillis() + 74 * MIN, 0);
        else if (x == 4) PlaylistList.add(this); else if (x == 5) PlaylistList.edit(this, Playlists.all(this).get(0));
        else if (x == 7) PlaylistList.checkAll(this); else if (x == 8) LanguageList.sheet(this); else if (x == 9) GreetingCard.write(this); else if (x == 11) ReportSheet.show(this); else if (x == 10) WeatherCard.where(this, true);
        else if (x == 6) SoundList.edit(this, Clicks.all(this).get(0));
    }
    @Override int[] cardColors() { return sleep.wakeMode ? theme.wake : theme.sleep; }
    private void minute() { if (tab == SLEEP) render(); h.postDelayed(everyMinute, MIN - System.currentTimeMillis() % MIN + 50); }

    @Override void go(int t) { tab = t; fresh = true; render(); scroll.scrollTo(0, 0); }

    @Override void render() {
        nav.removeAllViews();
        String[] names = {tr("app.tab_sleep"), tr("app.tab_alarm"), tr("app.tab_look"), tr("app.tab_settings")};
        for (int i = 0; i < ICONS.length; i++) {
            int n = i, color = i == tab ? GOLD : DIM;
            LinearLayout item = box(this, true);
            item.setGravity(Gravity.CENTER);
            item.addView(icon(this, ICONS[i], color, 24));
            item.addView(text(this, names[i], 12, color, BOLD), new LinearLayout.LayoutParams(-2, -2));
            item.setOnClickListener(v -> { picked = "tab" + n; go(n); });
            if (picked.equals("tab" + i)) Press.pop(item); else Press.on(item);
            nav.addView(item, new LinearLayout.LayoutParams(0, -1, 1));
        }
        page.removeAllViews();
        Motion.restart();
        if (tab != SETTINGS) UpdateSheet.banner(this);          // that tab has its own card for it
        if (tab == SLEEP) sleep.draw(); else if (tab == ALARM) AlarmTab.draw(this); else if (tab == LOOKS) LooksTab.draw(this); else SettingsTab.draw(this);
        if (fresh) Enter.play(page);
        fresh = false;
        picked = "";
    }
}
