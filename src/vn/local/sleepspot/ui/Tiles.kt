package vn.local.sleepspot.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import vn.local.sleepspot.core.tr
import vn.local.sleepspot.ui.widget.LocalTheme
import vn.local.sleepspot.ui.widget.Pill
import vn.local.sleepspot.ui.widget.SlideBar
import vn.local.sleepspot.ui.widget.Small
import vn.local.sleepspot.ui.widget.Strip
import vn.local.sleepspot.ui.widget.Words
import vn.local.sleepspot.ui.widget.bleed
import vn.local.sleepspot.ui.widget.rememberStrip
import vn.local.sleepspot.ui.widget.tap

// Choices shown as pictures: a row to slide when there are many, with a sheet that shows them all; and choices shown as lines.

private const val FEW = 4                // up to so many are all in sight, two in a row

/** The sheet with everything a piece is on, if it is on one: a choice there closes it. */
internal val LocalWithin = compositionLocalOf<Sheet?> { null }
/** What a tap does, on a page or on a sheet with everything. */
@Composable
internal fun choosing(act: () -> Unit): () -> Unit {
    val within = LocalWithin.current
    return { within?.close(); act() }
}

/** One of several pictures. piece shows one of them, here and on the sheet. */
@Composable
internal fun Options(@DrawableRes icon: Int, title: String, count: Int, chosen: Int, piece: @Composable (Int) -> Unit) {
    val shell = LocalShell.current
    if (count <= FEW) Grid(count, piece = piece)
    else Tiles(count, chosen, piece) { shell.show { Everything(icon, title, (count + 1) / 2, chosen / 2) { Two(count, it, piece) } } }
}

/** A row that slides sideways, a bar under it and a button for the sheet with everything. */
@Composable
internal fun Tiles(count: Int, chosen: Int, piece: @Composable (Int) -> Unit, more: () -> Unit) {
    val s = rememberStrip(count, chosen, 150.dp, side = SIDE.dp)
    Strip(s, 150.dp, Modifier.padding(top = 10.dp).bleed(SIDE.dp), side = SIDE.dp, piece = piece)
    Row(Modifier.padding(top = 10.dp).fillMaxWidth(), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
        SlideBar(s, Modifier.weight(1f).height(36.dp))
        Pill(tr("app.see_all", count), size = 14, padding = PaddingValues(16.dp, 9.dp), act = more)
    }
}

/** A sheet with all there is, scrolled down to line now. */
@Composable
internal fun SheetScope.Everything(@DrawableRes icon: Int, title: String, count: Int, now: Int, line: @Composable (Int) -> Unit) {
    val list = rememberLazyListState(maxOf(0, now - 1))
    Header(icon, title, modifier = Modifier.piece(0))
    CompositionLocalProvider(LocalWithin provides sheet) {
        LazyColumn(Modifier.piece(8).heightIn(max = (LocalConfiguration.current.screenHeightDp * .66f).dp).scrollbar(list, LocalTheme.current.dim), list, PaddingValues(end = 10.dp)) {
            items(count) { line(it) }
        }
    }
    Small(tr("app.close"), Modifier.piece(14)) { close() }
}
/** How far a list is scrolled, at its right edge. */
private fun Modifier.scrollbar(s: LazyListState, color: Color) = drawWithContent {
    drawContent()
    val i = s.layoutInfo
    val one = i.visibleItemsInfo.firstOrNull()?.size?.toFloat() ?: return@drawWithContent
    val all = one * i.totalItemsCount
    if (all <= size.height) return@drawWithContent
    val high = size.height * size.height / all
    val at = (s.firstVisibleItemIndex * one + s.firstVisibleItemScrollOffset) / (all - size.height)
    drawRoundRect(color.copy(.4f), Offset(size.width - 4.dp.toPx(), (size.height - high) * at.coerceIn(0f, 1f)), Size(4.dp.toPx(), high), CornerRadius(2.dp.toPx()))
}

@Composable
internal fun Grid(count: Int, modifier: Modifier = Modifier, piece: @Composable (Int) -> Unit) = Column(modifier) { for (k in 0 until (count + 1) / 2) Two(count, k, piece) }
/** Line k of a grid with two in a line. */
@Composable
private fun Two(count: Int, k: Int, piece: @Composable (Int) -> Unit) = Row(Modifier.padding(top = 10.dp), Arrangement.spacedBy(10.dp)) {
    for (i in 2 * k until 2 * k + 2) if (i < count) Box(Modifier.weight(1f)) { piece(i) } else Spacer(Modifier.weight(1f))
}

private fun Modifier.framed(on: Boolean, accent: Color, dim: Color, bg: Color) = clip(CARD).background(bg).border(if (on) 3.dp else 1.dp, if (on) accent else dim.copy(.33f), CARD)
private fun named(name: String, on: Boolean) = if (on) "✓ $name" else name

/** A picture with its name, that can be the chosen one. note: a second line. */
@Composable
internal fun Tile(name: String, on: Boolean, modifier: Modifier = Modifier, bg: Color = LocalTheme.current.bg, fg: Color = LocalTheme.current.text, note: String? = null,
                  noteColor: Color = LocalTheme.current.dim, pick: () -> Unit, sample: @Composable () -> Unit) {
    val t = LocalTheme.current
    Column(modifier.fillMaxWidth().tap(act = choosing(pick)).framed(on, t.accent, t.dim, bg).semantics(mergeDescendants = true) { selected = on }.padding(10.dp, 10.dp, 10.dp, 12.dp)) {
        sample()
        Words(named(name, on), 13, fg, Modifier.padding(top = 8.dp), lines = 1)
        if (note != null) Words(note, 12, noteColor, lines = 1)
    }
}

/** A choice in words, over the whole width. */
@Composable
internal fun Line(name: String, note: String, on: Boolean, pick: () -> Unit) {
    val t = LocalTheme.current
    Row(Modifier.padding(top = 8.dp).fillMaxWidth().tap(act = pick).framed(on, t.accent, t.dim, t.bg).semantics(mergeDescendants = true) { selected = on }.padding(16.dp, 12.dp, 14.dp, 12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Words(name, 15, t.text)
            if (note.isNotEmpty()) Words(note, 13, t.dim)
        }
        if (on) Words("✓", 18, t.accent)
    }
}
