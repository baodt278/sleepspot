package vn.local.sleepspot.ui

import android.os.SystemClock
import android.util.Log
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.AnnotatedString
import kotlin.math.max
import vn.local.sleepspot.core.SleepPlan.MIN
import vn.local.sleepspot.data.Parts
import vn.local.sleepspot.spotify.Playlists
import vn.local.sleepspot.ui.widget.Clicks

/** Taps and drags inside our own windows for TestReceiver, for phones that block "adb shell input". It finds things the way a screen reader does. */
object TestHands {
    /** All windows that are open, the last one on top. */
    internal val roots = mutableListOf<View>()

    private val top get() = roots.lastOrNull()
    private fun SemanticsNode.inside(): Sequence<SemanticsNode> = sequence { yield(this@inside); for (c in children) yieldAll(c.inside()) }
    private fun nodes() = (top as? RootForTest)?.semanticsOwner?.unmergedRootSemanticsNode?.inside().orEmpty()
    private val SemanticsNode.says get() = config.getOrNull(SemanticsProperties.Text)?.joinToString("") ?: config.getOrNull(SemanticsProperties.ContentDescription)?.firstOrNull().orEmpty()
    private fun of(tag: String) = nodes().firstOrNull { it.config.getOrNull(SemanticsProperties.TestTag) == tag }
    private fun say(s: String) { Log.i(Parts.TAG, s) }
    private fun none(s: String) { Log.w(Parts.TAG, s) }

    private fun click(n: SemanticsNode?): Boolean = generateSequence(n) { it.parent }.firstNotNullOfOrNull { it.config.getOrNull(SemanticsActions.OnClick) }?.action?.invoke() == true

    fun tap(text: String) = if (click(nodes().firstOrNull { it.says.startsWith(text) })) say("tap $text") else none("tap: not found $text")

    /** The back key. */
    fun back() { for (a in listOf(KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP)) top?.rootView?.dispatchKeyEvent(KeyEvent(a, KeyEvent.KEYCODE_BACK)) }

    /** Writes into the text box with this hint. */
    fun type(hint: String, text: String) {
        val write = nodes().firstOrNull { it.config.getOrNull(SemanticsActions.SetText) != null && it.says.startsWith(hint) }?.config?.getOrNull(SemanticsActions.SetText)
        if (write == null) none("type: no box $hint") else say("type $hint ${write.action?.invoke(AnnotatedString(text))}")
    }

    /** A finger pulled from one place to another, in percent of the first thing with this tag, in so many milliseconds. */
    fun touch(tag: String, x: Int, y: Int, toX: Int, toY: Int, ms: Int) {
        val r = of(tag)?.boundsInWindow ?: return none("touch: no $tag")
        val view = top ?: return
        val t0 = SystemClock.uptimeMillis()
        val steps = max(2, ms / 16)
        for (i in 0..steps) view.postDelayed({
            val part = i / steps.toFloat()
            val e = MotionEvent.obtain(t0, SystemClock.uptimeMillis(), if (i == 0) MotionEvent.ACTION_DOWN else if (i == steps) MotionEvent.ACTION_UP else MotionEvent.ACTION_MOVE,
                r.left + r.width * (x + (toX - x) * part) / 100, r.top + r.height * (y + (toY - y) * part) / 100, 0)
            view.rootView.dispatchTouchEvent(e)
            e.recycle()
        }, ms.toLong() * i / steps)
    }

    /** Answers the sum on screen, rightly or wrongly. */
    fun solve(right: Boolean) {
        val q = nodes().firstOrNull { it.says.contains(" = ?") }?.says ?: return none("solve: no sum")
        val (a, b, c) = Regex("[0-9]+").findAll(q).map { it.value.toInt() }.toList()
        val n = nodes().firstOrNull { it.says.toIntOrNull()?.let { v -> (v == a * b + c) == right } == true }
        say("solve $q -> ${n?.says} ${click(n)}")
    }
}

/** Opens one of the sheets, for TestReceiver. */
internal fun Shell.demo(n: Int) {
    val now = System.currentTimeMillis()
    when (n) {
        1 -> confirm(now + 464 * MIN, 0)
        2 -> askBedOrWake()
        3 -> askAlarm(now + 74 * MIN, 0)
        4 -> addPlaylist()
        5 -> editPlaylist(Playlists.all(a).first().optString("id"))
        6 -> editSound(Clicks.all(a).first().optString("id"))
        7 -> checkAll(this)
        8 -> chooseLanguage()
        9 -> writeGreeting()
        10 -> askPlace(true)
        11 -> report()
    }
}
