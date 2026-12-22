package vn.local.sleepspot.ui.widget;

import static vn.local.sleepspot.core.Lang.tr;
import static vn.local.sleepspot.ui.widget.Ui.dp;

import android.animation.*;
import android.view.View;
import android.view.animation.*;
import vn.local.sleepspot.data.*;

/** What a button does while it is pressed; the user picks one. */
public final class Press {
    public static final int SINK = 0, BOUNCE = 1, SHAKE = 2, FADE = 3, NONE = 4;
    public static String[] names() { return new String[]{tr("press.sink"), tr("press.bounce"), tr("press.shake"), tr("press.fade"), tr("press.none")}; }

    /** Plays by itself on every press, and never when a scroll starts on the button. */
    public static <T extends View> T on(T v) {
        int kind = Prefs.PRESS.get(v.getContext());
        if (kind == NONE) { v.setStateListAnimator(null); return v; }
        StateListAnimator s = new StateListAnimator();
        s.addState(new int[]{android.R.attr.state_pressed}, kind == SHAKE ? shake(v)
                : kind == FADE ? to(v, 1, .45f, 90, new DecelerateInterpolator()) : to(v, kind == BOUNCE ? .9f : .95f, 1, 90, new DecelerateInterpolator()));
        s.addState(new int[0], to(v, 1, 1, kind == BOUNCE ? 340 : 170, kind == BOUNCE ? new OvershootInterpolator(5) : new DecelerateInterpolator()));
        v.setStateListAnimator(s);
        return v;
    }

    /** The same effect once, for a view that was just redrawn as the chosen one. */
    public static void pop(View v) { pop(v, Prefs.PRESS.get(v.getContext()), () -> on(v)); }

    /** Plays an effect over and over while the view is on the screen, to show what it does. */
    public static void demo(View v, int kind) {
        if (kind != NONE) v.postDelayed(new Runnable() {
            @Override public void run() {
                if (!v.isAttachedToWindow()) return;
                if (v.isShown()) pop(v, kind, () -> {});
                v.postDelayed(this, 1500);
            }
        }, 600);
    }

    private static void pop(View v, int kind, Runnable then) {
        if (kind == NONE) return;
        v.setStateListAnimator(null);       // it would pull the view back while this plays
        Animator a;
        if (kind == SHAKE) a = shake(v);
        else {
            if (kind == FADE) v.setAlpha(.35f); else { v.setScaleX(kind == BOUNCE ? .86f : .93f); v.setScaleY(v.getScaleX()); }
            a = to(v, 1, 1, kind == BOUNCE ? 420 : 240, kind == BOUNCE ? new OvershootInterpolator(5) : new DecelerateInterpolator());
        }
        a.addListener(new AnimatorListenerAdapter() { @Override public void onAnimationEnd(Animator x) { then.run(); } });
        a.start();
    }

    private static Animator to(View v, float scale, float alpha, int ms, TimeInterpolator how) {
        ObjectAnimator a = ObjectAnimator.ofPropertyValuesHolder(v, PropertyValuesHolder.ofFloat(View.SCALE_X, scale), PropertyValuesHolder.ofFloat(View.SCALE_Y, scale),
                PropertyValuesHolder.ofFloat(View.ALPHA, alpha), PropertyValuesHolder.ofFloat(View.TRANSLATION_X, 0));
        a.setDuration(ms);
        a.setInterpolator(how);
        return a;
    }
    public static Animator shake(View v) {
        float d = dp(v.getContext(), 7);
        return ObjectAnimator.ofFloat(v, View.TRANSLATION_X, 0, -d, d, -d * .6f, d * .4f, 0).setDuration(320);
    }
}
