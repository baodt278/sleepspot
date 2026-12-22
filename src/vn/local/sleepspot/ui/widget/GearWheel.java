package vn.local.sleepspot.ui.widget;

import android.animation.*;
import android.content.Context;
import android.graphics.*;
import android.os.Bundle;
import android.view.*;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.animation.DecelerateInterpolator;
import java.util.Locale;

/** An endless number drum that clicks and buzzes like a ratchet, once per number. Flat, it is a plain list of numbers. */
public final class GearWheel extends View {
    private static final float STEP = 24;         // degrees between two numbers on the drum
    private final boolean flat;
    private final int count;
    private final float dp, pitch;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG), text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();
    private float pos, downY, lastY;
    private boolean dragging;
    private VelocityTracker speed;
    private ValueAnimator spin;

    public GearWheel(Context c, int count, int value, float pitch, String name, boolean flat) {
        super(c);
        this.flat = flat;
        this.count = count; this.pitch = pitch; pos = value;
        dp = getResources().getDisplayMetrics().density;
        text.setTextAlign(Paint.Align.CENTER);
        text.setTypeface(Ui.BOLD);
        text.setFontFeatureSettings("tnum");
        setContentDescription(name);
        setFocusable(true);
    }

    public int value() { return Math.floorMod(spin != null && spin.isRunning() ? target : Math.round(pos), count); }
    private int target;

    private float radius() { return getHeight() / 2f; }
    /** Finger travel that turns the drum by one number at its front. */
    private float notch() { return radius() * (float) Math.toRadians(STEP); }

    private void turnTo(float to) {
        boolean clicked = Math.round(to) != Math.round(pos);
        pos = to;
        if (clicked) {
            Clicks.tick(getContext(), pitch);
            performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
        }
        invalidate();
    }

    public void spinTo(int to, long ms) {
        stop();
        target = to;
        boolean moves = Math.abs(to - pos) > 0.02f;
        spin = ValueAnimator.ofFloat(pos, to);
        spin.setDuration(ms);
        spin.setInterpolator(new DecelerateInterpolator(1.8f));
        spin.addUpdateListener(a -> turnTo((float) a.getAnimatedValue()));
        spin.addListener(new AnimatorListenerAdapter() {
            boolean cancelled;
            @Override public void onAnimationCancel(Animator a) { cancelled = true; }
            @Override public void onAnimationEnd(Animator a) {
                if (cancelled || !moves) return;
                Clicks.lock(getContext());
                performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            }
        });
        spin.start();
    }

    private void stop() { if (spin != null) { spin.cancel(); spin = null; } }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
            getParent().requestDisallowInterceptTouchEvent(true);
            stop();
            speed = VelocityTracker.obtain();
            downY = lastY = e.getY();
            dragging = false;
        }
        if (speed == null) return true;
        speed.addMovement(e);
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_MOVE:
                if (!dragging && Math.abs(e.getY() - downY) > ViewConfiguration.get(getContext()).getScaledTouchSlop()) {
                    dragging = true;
                    lastY = e.getY();
                }
                if (dragging) { turnTo(pos - (e.getY() - lastY) / notch()); lastY = e.getY(); }
                break;
            case MotionEvent.ACTION_UP:
                if (dragging) {
                    speed.computeCurrentVelocity(1000);
                    float coast = Math.max(-count, Math.min(count, -speed.getYVelocity() / notch() * 0.32f));
                    int to = Math.round(pos + coast);
                    spinTo(to, (long) Math.min(1600, 180 + 95 * Math.abs(to - pos)));
                } else {                                    // a tap brings that number to the front
                    double s = Math.max(-1, Math.min(1, (e.getY() - radius()) / radius()));
                    spinTo(Math.round(pos + (float) (Math.toDegrees(Math.asin(s)) / STEP)), 260);
                    performClick();
                }
                speed.recycle(); speed = null;
                break;
            case MotionEvent.ACTION_CANCEL:
                spinTo(Math.round(pos), 180);
                speed.recycle(); speed = null;
        }
        return true;
    }

    @Override public boolean performClick() { return super.performClick(); }
    @Override protected void onDetachedFromWindow() { stop(); super.onDetachedFromWindow(); }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), r = radius();
        if (flat) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(Ui.GOLD);
            float line = notch() * .62f;
            c.drawRect(w * .14f, r - line - dp, w * .86f, r - line + dp, p);
            c.drawRect(w * .14f, r + line - dp, w * .86f, r + line + dp, p);
        } else drum(c, w, h, r);

        for (int i = Math.round(pos) - 3; i <= Math.round(pos) + 3; i++) {
            double a = Math.toRadians((i - pos) * STEP);
            float cos = (float) Math.cos(a);
            if (Math.abs(a) >= Math.PI / 2) continue;
            float near = Math.max(0, 1 - Math.abs(i - pos));
            text.setTextSize((25 + 13 * near) * dp);
            text.setColor(mix(Ui.DIM, flat ? Ui.GOLD : Ui.TEXT, near));
            text.setAlpha((int) (255 * Math.pow(cos, 1.6)));
            c.save();
            c.translate(w / 2, r + r * (float) Math.sin(a));
            if (!flat) c.scale(1, cos);
            c.drawText(String.format(Locale.US, "%02d", Math.floorMod(i, count)), 0, -(text.ascent() + text.descent()) / 2, text);
            c.restore();
        }
    }

    private void drum(Canvas c, float w, float h, float r) {
        // dark at the top and bottom, lit in the middle
        box.set(0, 0, w, h);
        int edge = mix(Ui.BG, Color.BLACK, .25f), lit = mix(Ui.CARD, Ui.GOLD, .16f);
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(0, 0, 0, h, new int[]{edge, lit, edge}, null, Shader.TileMode.CLAMP));
        c.drawRoundRect(box, 14 * dp, 14 * dp, p);
        p.setShader(null);

        // window that marks the chosen number
        float band = notch() * .56f;
        box.set(6 * dp, r - band, w - 6 * dp, r + band);
        p.setColor(Ui.GOLD); p.setAlpha(38);
        c.drawRoundRect(box, 10 * dp, 10 * dp, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.6f * dp); p.setAlpha(210);
        c.drawRoundRect(box, 10 * dp, 10 * dp, p);
        p.setStyle(Paint.Style.FILL); p.setAlpha(255);
    }

    private static int mix(int a, int b, float t) {
        return Color.rgb((int) (Color.red(a) + (Color.red(b) - Color.red(a)) * t),
                (int) (Color.green(a) + (Color.green(b) - Color.green(a)) * t),
                (int) (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t));
    }

    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo i) {
        super.onInitializeAccessibilityNodeInfo(i);
        i.setText(String.valueOf(value()));
        i.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD);
        i.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD);
    }
    @Override public boolean performAccessibilityAction(int a, Bundle b) {
        if (a == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD) { spinTo(Math.round(pos) + 1, 150); return true; }
        if (a == AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD) { spinTo(Math.round(pos) - 1, 150); return true; }
        return super.performAccessibilityAction(a, b);
    }
}
