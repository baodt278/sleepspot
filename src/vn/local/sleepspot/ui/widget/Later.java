package vn.local.sleepspot.ui.widget;

import android.content.Context;
import android.view.ViewTreeObserver;
import android.widget.LinearLayout;
import java.util.function.Consumer;

/** The inside of a card. While the card is far from the screen it stays empty and only keeps its place. */
public final class Later extends LinearLayout {
    private static final int NEAR = 160;            // dp above and below the screen
    private Consumer<LinearLayout> fill;
    private final ViewTreeObserver.OnPreDrawListener look = this::ready;

    public Later(Context c) { super(c); setOrientation(VERTICAL); }

    /** tall: how high it was the last time. Without that it is filled at once. */
    public void fill(int tall, Consumer<LinearLayout> fill) {
        if (tall <= 0) { fill.accept(this); return; }
        this.fill = fill;
        setMinimumHeight(tall);
    }
    /** Its height, or 0 while it waits. */
    public int tall() { return fill == null ? getHeight() : 0; }

    private boolean ready() {
        if (fill == null || !isShown()) return true;
        int[] at = new int[2];
        getLocationInWindow(at);
        int more = Ui.dp(getContext(), NEAR);
        if (at[1] > getRootView().getHeight() + more || at[1] + getHeight() < -more) return true;
        Consumer<LinearLayout> now = fill;
        fill = null;
        setMinimumHeight(0);
        now.accept(this);
        return false;                               // it gets its place before anything is drawn
    }
    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); if (fill != null) getViewTreeObserver().addOnPreDrawListener(look); }
    @Override protected void onDetachedFromWindow() { getViewTreeObserver().removeOnPreDrawListener(look); super.onDetachedFromWindow(); }
}
