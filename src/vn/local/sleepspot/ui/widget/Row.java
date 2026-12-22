package vn.local.sleepspot.ui.widget;

import android.content.Context;
import android.view.*;
import android.widget.*;
import java.util.function.*;

/**
 * Pieces side by side that slide. Only those in sight, and one more on each side, are made.
 * It takes a finger only when that clearly goes sideways, so a slanting swipe still scrolls the page.
 */
public final class Row extends HorizontalScrollView {
    private final LinearLayout in;
    private FrameLayout[] spots = {};
    private IntFunction<View> make;
    private int step, first = -1;                // pixels from one piece to the next; where to start
    private float downX, downY;
    private boolean sideways, decided;

    public Row(Context c) {
        super(c);
        setHorizontalScrollBarEnabled(false);
        setClipToPadding(false);
        in = Ui.box(c, false);
        addView(in);
    }

    /** Far more sideways than up or down: within 30 degrees. */
    static boolean across(float dx, float dy) { return Math.abs(dx) > 1.7f * Math.abs(dy); }

    /** count pieces, each this wide, in pixels. at: how far it is pulled at first, or -1 - n to have piece n in the middle. Padding has to be set before. */
    public void fill(int count, int width, int gap, int at, IntFunction<View> make) {
        this.make = make;
        step = width + gap;
        spots = new FrameLayout[count];
        for (int i = 0; i < count; i++) {
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(width, -1);
            if (i > 0) p.leftMargin = gap;
            in.addView(spots[i] = new FrameLayout(getContext()), p);
        }
        int wide = getResources().getDisplayMetrics().widthPixels, all = count * step - gap + 2 * getPaddingLeft();
        first = Math.max(0, Math.min(at >= 0 ? at : middle(-1 - at, wide), all - wide / 2));
        see(first, wide);
    }
    private int middle(int n, int wide) { return n * step + getPaddingLeft() - (wide - spots[n].getLayoutParams().width) / 2; }
    /** Slides piece n into sight if any of it is cut off. */
    public void reveal(int n) {
        int x = n * step + getPaddingLeft(), w = spots[n].getLayoutParams().width;
        if (x < getScrollX() || x + w > getScrollX() + getWidth()) smoothScrollTo(middle(n, getWidth()), 0);
    }
    public void center(int n) { smoothScrollTo(middle(n, getWidth()), 0); }

    private void see(int x, int wide) {
        if (step == 0) return;
        int from = (x - getPaddingLeft()) / step - 1, to = (x + wide - getPaddingLeft()) / step + 1;
        for (int i = Math.max(0, from); i <= Math.min(spots.length - 1, to); i++)
            if (spots[i].getChildCount() == 0) spots[i].addView(make.apply(i), new FrameLayout.LayoutParams(-1, -1));
    }
    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);
        if (first >= 0) { int x = first; first = -1; scrollTo(x, 0); }          // before it is seen for the first time
    }
    @Override protected void onScrollChanged(int x, int y, int oldX, int oldY) {
        super.onScrollChanged(x, y, oldX, oldY);
        see(x, getWidth());
    }

    private void judge(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) { downX = e.getX(); downY = e.getY(); sideways = decided = false; return; }
        if (decided) return;
        float dx = e.getX() - downX, dy = e.getY() - downY, slop = ViewConfiguration.get(getContext()).getScaledTouchSlop();
        if (Math.abs(dx) > slop && across(dx, dy)) sideways = decided = true;
        else if (Math.abs(dy) > slop) decided = true;
        if (sideways) getParent().requestDisallowInterceptTouchEvent(true);
    }
    @Override public boolean onInterceptTouchEvent(MotionEvent e) {
        judge(e);
        return (e.getActionMasked() != MotionEvent.ACTION_MOVE || sideways) && super.onInterceptTouchEvent(e);
    }
    @Override public boolean onTouchEvent(MotionEvent e) {
        judge(e);
        if (e.getActionMasked() == MotionEvent.ACTION_MOVE && !sideways) return true;
        boolean mine = super.onTouchEvent(e);
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) getParent().requestDisallowInterceptTouchEvent(false);     // it stops a row that still slides, but the page may have the finger
        return mine;
    }
}
