package vn.local.sleepspot.ui.widget;

import android.content.Context;
import android.graphics.*;
import android.view.*;

/** Shows how much of a row is in sight, and moves the row when it is pulled. */
public final class SlideBar extends View {
    private final Row row;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private boolean held;
    private float downX, downY;

    public SlideBar(Context c, Row row) {
        super(c);
        this.row = row;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);       // the row itself can be scrolled
        row.setOnScrollChangeListener((v, x, y, a, b) -> invalidate());
    }
    private int all() { return row.getChildCount() == 0 ? 0 : row.getChildAt(0).getWidth() + row.getPaddingLeft() + row.getPaddingRight(); }
    private float thumb() { return Math.max(Ui.dp(getContext(), 28), getWidth() * Math.min(1f, row.getWidth() / (float) Math.max(1, all()))); }

    @Override protected void onDraw(Canvas c) {
        int far = all() - row.getWidth();
        float h = Ui.dp(getContext(), held ? 8 : 5), y = getHeight() / 2f, w = thumb(), x = far <= 0 ? 0 : (getWidth() - w) * Math.max(0, Math.min(1, row.getScrollX() / (float) far));
        p.setColor(Ui.DIM);
        p.setAlpha(50);
        c.drawRoundRect(0, y - h / 2, getWidth(), y + h / 2, h / 2, h / 2, p);
        p.setAlpha(held ? 255 : 170);
        c.drawRoundRect(x, y - h / 2, x + w, y + h / 2, h / 2, h / 2, p);
    }
    @Override public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: downX = e.getX(); downY = e.getY(); return true;
            case MotionEvent.ACTION_MOVE:
                float dx = e.getX() - downX;
                if (!held && Math.abs(dx) > ViewConfiguration.get(getContext()).getScaledTouchSlop() && Row.across(dx, e.getY() - downY)) {
                    held = true;                 // sideways: not a scroll of the page
                    getParent().requestDisallowInterceptTouchEvent(true);
                }
                if (held) row.scrollTo(under(e.getX()), 0);
                break;
            case MotionEvent.ACTION_UP:
                if (!held) row.smoothScrollTo(under(e.getX()), 0);
                held = false;
                break;
            default: held = false;
        }
        invalidate();
        return true;
    }
    /** How far the row is pulled when the bar is held at x. */
    private int under(float x) {
        float free = getWidth() - thumb();
        return free <= 0 ? 0 : Math.round((all() - row.getWidth()) * Math.max(0, Math.min(1, (x - thumb() / 2) / free)));
    }
}
