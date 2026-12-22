package vn.local.sleepspot;

import static vn.local.sleepspot.Ui.*;

import android.animation.*;
import android.content.Context;
import android.graphics.*;
import android.view.*;
import android.view.animation.*;
import android.widget.*;
import java.util.*;

/** The ways to stop the alarm. The view itself is the slide and hold button; the others are built from pills. */
final class StopView extends View {
    static final int TAP = 0, SLIDE = 1, HOLD = 2, MANY = 3, MATH = 4;
    private static final int HOLD_MS = 2000, TAPS = 10, SUMS = 3;
    static final int DARK = 0xFF1A1A2E;

    static String[] names() { return new String[]{tr("Chạm", "Tap"), tr("Vuốt", "Slide"), tr("Giữ 2 giây", "Hold for 2 seconds"), tr("Chạm 10 lần", "Tap 10 times"), tr("Giải toán", "Solve sums")}; }
    static String[] notes() {
        return new String[]{tr("Nhanh nhất", "The quickest"), tr("Kéo nút sang hết bên phải", "Drag the knob all the way right"), tr("Thả sớm thì phải giữ lại", "Letting go early starts over"),
                tr("Tỉnh tay một chút", "Gets your hands moving"), tr("Đúng 3 phép tính mới tắt", "Three right answers to stop")};
    }
    static int chosen(Context c) { return Alarms.prefs(c).getInt("stop", TAP); }

    static View make(Context c, int mode, Runnable stop) {
        if (mode == SLIDE || mode == HOLD) return new StopView(c, mode, stop);
        if (mode == MATH) return sums(c, stop);
        TextView t = pill(c, mode == MANY ? tr("Chạm " + TAPS + " lần để tắt", "Tap " + TAPS + " times to stop") : tr("Tắt báo thức", "Stop alarm"), WHITE, DARK, null);
        t.setTextSize(19);
        int[] left = {mode == MANY ? TAPS : 1};
        t.setOnClickListener(v -> {
            if (--left[0] == 0) { stop.run(); return; }
            if (left[0] < 0) return;
            t.setText(tr("Còn " + left[0] + " lần", left[0] + " more"));
            v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
        });
        return t;
    }

    /** Easy enough to do half asleep, but not without thinking. */
    private static View sums(Context c, Runnable stop) {
        LinearLayout all = box(c, true), row = box(c, false);
        all.setBackground(round(c, 24, 0x33000000));
        all.setPadding(dp(c, 14), dp(c, 14), dp(c, 14), dp(c, 14));
        TextView step = text(c, "", 14, 0xCCFFFFFF, BOLD), q = text(c, "", 32, WHITE, BOLD);
        step.setGravity(Gravity.CENTER);
        q.setGravity(Gravity.CENTER);
        all.addView(step, wide(c, 0));
        all.addView(q, wide(c, 2));
        all.addView(row, wide(c, 12));
        int[] done = {0};
        Random r = new Random();
        Runnable[] next = new Runnable[1];
        next[0] = () -> {
            int a = 3 + r.nextInt(7), b = 3 + r.nextInt(7), d = 2 + r.nextInt(18), right = a * b + d;
            q.setText(a + " × " + b + " + " + d + " = ?");
            step.setText(tr("Giải để tắt báo thức · Câu " + (done[0] + 1) + " trên " + SUMS, "Solve to stop the alarm · " + (done[0] + 1) + " of " + SUMS));
            TreeSet<Integer> set = new TreeSet<>(Collections.singleton(right));
            while (set.size() < 4) set.add(Math.max(1, right + r.nextInt(21) - 10));
            row.removeAllViews();
            for (int n : set) {
                TextView t = pill(c, "" + n, WHITE, DARK, v -> {
                    if (n == right && ++done[0] == SUMS) { stop.run(); return; }
                    v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                    next[0].run();
                    if (n != right) {
                        Press.shake(q).start();
                        step.setText(tr("Chưa đúng, thử câu khác · Câu " + (done[0] + 1) + " trên " + SUMS, "Not quite, try another · " + (done[0] + 1) + " of " + SUMS));
                    }
                });
                t.setPadding(0, dp(c, 14), 0, dp(c, 14));
                t.setTextSize(19);
                LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
                if (row.getChildCount() > 0) p.leftMargin = dp(c, 8);
                row.addView(t, p);
            }
        };
        next[0].run();
        return all;
    }

    private final boolean slide;
    private final Runnable stop;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final float dp;
    private final android.graphics.drawable.Drawable icon;
    private float at, grab;          // at = 0..1
    private boolean held, done;
    private ValueAnimator move;

    private StopView(Context c, int mode, Runnable stop) {
        super(c);
        slide = mode == SLIDE;
        this.stop = stop;
        dp = getResources().getDisplayMetrics().density;
        icon = c.getDrawable(R.drawable.ic_alarm).mutate();
        icon.setTint(DARK);
        setContentDescription(tr("Tắt báo thức", "Stop alarm"));
        setOnClickListener(v -> finish());       // only screen readers get here, touches are handled below
    }

    @Override protected void onMeasure(int w, int h) { setMeasuredDimension(MeasureSpec.getSize(w), Math.round(68 * dp)); }

    private void finish() {
        if (done) return;
        done = true;
        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        stop.run();
    }

    private void run(float to, long ms, TimeInterpolator how) {
        if (move != null) move.cancel();
        move = ValueAnimator.ofFloat(at, to);
        move.setDuration(ms);
        move.setInterpolator(how);
        move.addUpdateListener(a -> { at = (float) a.getAnimatedValue(); if (!slide && held && at >= 1) finish(); invalidate(); });
        move.start();
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        float size = getHeight(), way = getWidth() - size;
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (done || slide && e.getX() > at * way + size * 1.3f) return false;       // must start on the knob
                getParent().requestDisallowInterceptTouchEvent(true);
                held = true;
                performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                if (slide) { if (move != null) move.cancel(); grab = e.getX() - at * way; }
                else run(1, (long) (HOLD_MS * (1 - at)), new LinearInterpolator());
                return true;
            case MotionEvent.ACTION_MOVE:
                if (slide && held && !done) {
                    at = Math.max(0, Math.min(1, (e.getX() - grab) / way));
                    invalidate();
                    if (at >= .97f) finish();
                }
                return true;
            default:
                held = false;
                if (!done) run(0, 320, slide ? new OvershootInterpolator(1.2f) : new DecelerateInterpolator());
                return true;
        }
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), x = Math.max(0, at) * (w - h);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x40FFFFFF);
        r.set(0, 0, w, h);
        c.drawRoundRect(r, h / 2, h / 2, p);
        p.setTypeface(BOLD); p.setTextSize(19 * dp); p.setTextAlign(Paint.Align.CENTER);
        float base = h / 2 - (p.ascent() + p.descent()) / 2;
        if (slide) {
            p.setColor(0x59FFFFFF);
            r.set(0, 0, x + h, h);
            c.drawRoundRect(r, h / 2, h / 2, p);
            // A band of light runs over the words, the way to pull.
            float shine = (System.currentTimeMillis() % 1800) / 1800f * (w + 120 * dp) - 60 * dp;
            p.setColor(WHITE);
            p.setAlpha(Math.round(255 * Math.max(0, 1 - at * 2)));
            p.setShader(new LinearGradient(shine - 60 * dp, 0, shine + 60 * dp, 0, new int[]{0xB3FFFFFF, 0xFFFFFFFF, 0xB3FFFFFF}, null, Shader.TileMode.CLAMP));
            c.drawText(tr("Vuốt để tắt  ›››", "Slide to stop  ›››"), h + (w - h) / 2, base, p);
            p.setShader(null);
            p.setColor(WHITE);
            c.drawCircle(x + h / 2, h / 2, h / 2 - (held ? 2 : 5) * dp, p);
            int s = Math.round(13 * dp), cx = Math.round(x + h / 2), cy = Math.round(h / 2);
            icon.setBounds(cx - s, cy - s, cx + s, cy + s);
            icon.draw(c);
            if (!held && !done) postInvalidateOnAnimation();
        } else {
            String s = held ? tr("Giữ tiếp…", "Keep holding…") : tr("Giữ để tắt", "Hold to stop");
            p.setColor(WHITE);
            c.drawText(s, w / 2, base, p);
            c.save();                               // the filled part is white with dark words
            c.clipRect(0, 0, w * Math.max(0, at), h);
            r.set(0, 0, w, h);
            c.drawRoundRect(r, h / 2, h / 2, p);
            p.setColor(DARK);
            c.drawText(s, w / 2, base, p);
            c.restore();
        }
    }
}
