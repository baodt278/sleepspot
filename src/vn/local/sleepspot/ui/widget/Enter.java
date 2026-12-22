package vn.local.sleepspot.ui.widget;

import android.animation.*;
import android.view.*;
import android.view.animation.DecelerateInterpolator;

/** The pieces of a page or a sheet come up one after another. Leaves alone what Press moves. */
public final class Enter {
    private static final int MOST = 9;
    private Enter() {}

    public static void play(ViewGroup g) {
        if (!Beat.on()) return;
        for (int i = 0; i < g.getChildCount(); i++) {
            View v = g.getChildAt(i);
            v.setTranslationY(Ui.dp(g.getContext(), 26));
            v.setTransitionAlpha(0);
            ObjectAnimator a = ObjectAnimator.ofPropertyValuesHolder(v, PropertyValuesHolder.ofFloat(View.TRANSLATION_Y, 0), PropertyValuesHolder.ofFloat("transitionAlpha", 1));
            a.setStartDelay(Math.min(i, MOST) * 38L);
            a.setDuration(340);
            a.setInterpolator(new DecelerateInterpolator(1.8f));
            a.start();
        }
    }
    /** The same as soon as g is on the screen. */
    public static void with(ViewGroup g) {
        g.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View v) { play(g); }
            @Override public void onViewDetachedFromWindow(View v) {}
        });
    }
}
