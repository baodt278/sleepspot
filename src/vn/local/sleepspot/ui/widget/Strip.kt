package vn.local.sleepspot.ui.widget

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/** Far more sideways than up or down: within 30 degrees. */
internal fun across(dx: Float, dy: Float) = abs(dx) > ASLANT * abs(dy)
private const val ASLANT = 1.7f

/** The pieces of a strip: all as wide as the first, side by side. */
class StripState internal constructor(val list: LazyListState, val count: Int, private val step: Float, private val side: Float, private val gap: Float) {
    private val all get() = count * step - gap + 2 * side
    private val room get() = list.layoutInfo.viewportSize.width.toFloat()
    /** How far it is pulled, and how far it can be. */
    internal val at get() = list.firstVisibleItemIndex * step + list.firstVisibleItemScrollOffset
    internal val far get() = max(0f, all - room)
    /** How much of it is in sight, 0..1. */
    internal val part get() = min(1f, room / max(1f, all))
    private fun middle(n: Int) = (-(room - (step - gap)) / 2 + side).roundToInt().let { if (n < 0) 0 else it }

    fun pull(to: Float) { list.dispatchRawDelta(to.coerceIn(0f, far) - at) }
    suspend fun center(n: Int) = list.animateScrollToItem(n, middle(n))
    /** Slides piece n into sight if any of it is cut off. */
    suspend fun reveal(n: Int) {
        val x = n * step + side - at
        if (x < 0 || x + step - gap > room) center(n)
    }
}

/** count pieces, each this wide. chosen: the one to have in the middle at first, and in sight later on; -1 = none. */
@Composable
fun rememberStrip(count: Int, chosen: Int, width: Dp, gap: Dp = 10.dp, side: Dp = 0.dp): StripState {
    val d = LocalDensity.current
    val first = with(d) { ((LocalConfiguration.current.screenWidthDp.dp - 40.dp - width).toPx() / 2 - side.toPx()).roundToInt() }
    val list = rememberLazyListState(max(0, chosen), if (chosen <= 0) 0 else -first)
    val s = remember(list, count, d) { with(d) { StripState(list, count, (width + gap).toPx(), side.toPx(), gap.toPx()) } }
    var before by remember { mutableStateOf(chosen) }
    LaunchedEffect(chosen) { if (chosen != before && chosen in 0 until count) s.reveal(chosen); before = chosen }
    return s
}

/**
 * Pieces side by side that slide. It takes a finger only when that clearly goes sideways, so a slanting swipe still
 * scrolls the page: it needs a longer way than the page does before it moves.
 */
@Composable
fun Strip(state: StripState, width: Dp, modifier: Modifier = Modifier, gap: Dp = 10.dp, side: Dp = 0.dp, piece: @Composable (Int) -> Unit) {
    val usual = LocalViewConfiguration.current
    val slow = remember(usual) { object : ViewConfiguration by usual { override val touchSlop get() = usual.touchSlop * ASLANT } }
    CompositionLocalProvider(LocalViewConfiguration provides slow) {
        LazyRow(modifier.testTag("Row"), state.list, PaddingValues(horizontal = side), horizontalArrangement = Arrangement.spacedBy(gap)) {
            items(state.count) { Box(Modifier.width(width)) { CompositionLocalProvider(LocalViewConfiguration provides usual) { piece(it) } } }
        }
    }
}

/** Shows how much of a strip is in sight, and moves it when it is pulled. */
@Composable
fun SlideBar(s: StripState, modifier: Modifier = Modifier) {
    val color = LocalTheme.current.dim
    var held by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Spacer(modifier.drawBehind {
        val h = (if (held) 8 else 5).dp.toPx()
        val w = thumb(size.width, s.part, 28.dp.toPx())
        val x = if (s.far <= 0) 0f else (size.width - w) * (s.at / s.far).coerceIn(0f, 1f)
        drawRoundRect(color.copy(.2f), Offset(0f, (size.height - h) / 2), Size(size.width, h), CornerRadius(h / 2))
        drawRoundRect(color.copy(if (held) 1f else .67f), Offset(x, (size.height - h) / 2), Size(w, h), CornerRadius(h / 2))
    }.pointerInput(s) {
        /** How far the strip is pulled when the bar is held at x. */
        fun under(x: Float): Float {
            val w = thumb(size.width.toFloat(), s.part, 28.dp.toPx())
            val free = size.width - w
            return if (free <= 0) 0f else s.far * ((x - w / 2) / free).coerceIn(0f, 1f)
        }
        awaitEachGesture {
            val down = awaitFirstDown()
            while (true) {
                val e = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                if (e.isConsumed && !held) break
                val go = e.position - down.position
                if (!held && abs(go.x) > viewConfiguration.touchSlop && across(go.x, go.y)) held = true       // sideways: not a scroll of the page
                else if (!held && abs(go.y) > viewConfiguration.touchSlop) break
                if (held) { e.consume(); s.pull(under(e.position.x)) }
                if (!e.pressed) {
                    if (!held && go.getDistance() < viewConfiguration.touchSlop) scope.launch { s.list.scroll { scrollBy(under(e.position.x) - s.at) } }
                    break
                }
            }
            held = false
        }
    })
}
private fun thumb(width: Float, part: Float, least: Float) = max(least, width * part)

/** Makes something wider than its place, to the edges of the card it is in. */
fun Modifier.bleed(by: Dp): Modifier = layout { m, c ->
    val side = by.roundToPx()
    val p = m.measure(c.copy(minWidth = c.maxWidth + 2 * side, maxWidth = c.maxWidth + 2 * side))
    layout(c.maxWidth, p.height) { p.place(-side, 0) }
}
