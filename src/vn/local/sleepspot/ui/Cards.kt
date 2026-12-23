package vn.local.sleepspot.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import vn.local.sleepspot.R
import vn.local.sleepspot.core.tr
import vn.local.sleepspot.data.Prefs
import vn.local.sleepspot.ui.widget.Icon
import vn.local.sleepspot.ui.widget.Knob
import vn.local.sleepspot.ui.widget.Level
import vn.local.sleepspot.ui.widget.Levels
import vn.local.sleepspot.ui.widget.LocalTheme
import vn.local.sleepspot.ui.widget.Pill
import vn.local.sleepspot.ui.widget.Small
import vn.local.sleepspot.ui.widget.Ticks
import vn.local.sleepspot.ui.widget.Words
import vn.local.sleepspot.ui.widget.enter
import vn.local.sleepspot.ui.widget.now

// What the tabs and the sheets are made of.

/** Counts the pieces of a page or a sheet, for the order in which they come up. */
internal class Pieces(val opened: Long) { var n by mutableIntStateOf(0) }
internal val LocalPieces = staticCompositionLocalOf { Pieces(0) }

/** The next piece from the top, this far below the one before. */
@Composable
internal fun Modifier.piece(top: Int): Modifier {
    val all = LocalPieces.current
    val i = remember(all) { all.n.also { all.n++ } }
    return enter(i, all.opened).padding(top = top.dp).fillMaxWidth()
}
/** One piece of a page. */
internal fun LazyListScope.piece(key: String, top: Int = 16, content: @Composable () -> Unit) = item(key) { Box(Modifier.piece(top)) { content() } }

internal fun LazyListScope.title(s: String) = piece("title", 0) { Words(s, 28, LocalTheme.current.text) }
/** Small heading between groups of cards. */
internal fun LazyListScope.head(s: String) = piece("head $s", 26) { Words(s, 15, LocalTheme.current.dim) }

internal val CARD = RoundedCornerShape(20.dp)

/** A picture in a round spot. */
@Composable
internal fun Badge(@DrawableRes icon: Int, bg: Color = LocalTheme.current.bg, fg: Color = LocalTheme.current.accent, size: Dp = 40.dp) =
    Box(Modifier.size(size).clip(CircleShape).background(bg), Alignment.Center) { Icon(icon, fg, 21.dp) }

/** What something is, with a small note under it. */
@Composable
internal fun Label(name: String, note: String, modifier: Modifier = Modifier, color: Color = LocalTheme.current.dim, lines: Int = 1, size: Int = 16) = Column(modifier) {
    Words(name, size, LocalTheme.current.text, lines = lines)
    if (note.isNotEmpty()) Words(note, 13, color, lines = lines)
}

/** The top of a card or a sheet: a picture, what this is, and a line about it. */
@Composable
internal fun Header(name: String, note: String = "", modifier: Modifier = Modifier, picture: @Composable () -> Unit) =
    Row(modifier.fillMaxWidth(), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
        picture()
        Label(name, note, Modifier.weight(1f), lines = 2, size = 18)
    }
@Composable
internal fun Header(@DrawableRes icon: Int, name: String, note: String = "", modifier: Modifier = Modifier) = Header(name, note, modifier) { Badge(icon) }

/** A card that is always open. */
@Composable
internal fun Panel(@DrawableRes icon: Int, name: String, content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxWidth().clip(CARD).background(LocalTheme.current.card).padding(14.dp, 14.dp, 14.dp, 16.dp)) {
        Header(icon, name)
        content()
    }

/** A card whose contents fold away; it remembers whether it was open. now: what is set. */
internal fun LazyListScope.fold(key: String, @DrawableRes icon: Int, name: String, now: @Composable () -> String, openAtFirst: Boolean = false,
                                content: @Composable ColumnScope.() -> Unit) = piece(key) {
    val t = LocalTheme.current
    val shell = LocalShell.current
    val saved = remember(key) { Prefs.open(key, openAtFirst) }
    val open = saved.now()
    val turn by animateFloatAsState(if (open) 180f else 0f, tween(240))
    val state = tr(if (open) "app.expanded" else "app.collapsed")
    Column(Modifier.fillMaxWidth().clip(CARD).background(t.card)) {
        Row(Modifier.fillMaxWidth().clickable(null, null, role = Role.Button) { saved[shell.a] = !open }.semantics { stateDescription = state }.padding(14.dp).heightIn(36.dp),
            Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
            Badge(icon)
            Label(name, now(), Modifier.weight(1f))
            Icon(R.drawable.ic_expand, t.dim, 26.dp, Modifier.graphicsLayer { rotationZ = turn })
        }
        AnimatedVisibility(open, enter = expandVertically(tween(240)) + fadeIn(tween(240)), exit = shrinkVertically(tween(240)) + fadeOut(tween(160))) {
            Column(Modifier.padding(SIDE.dp, 0.dp, SIDE.dp, 18.dp), content = content)
        }
    }
}
/** Room on both sides in a card that folds. */
internal const val SIDE = 18

/** A picture and a name with a switch on the right; the picture lights up when it is on. */
@Composable
internal fun Toggle(@DrawableRes icon: Int, name: String, note: String, on: Boolean, modifier: Modifier = Modifier, save: (Boolean) -> Unit) {
    val t = LocalTheme.current
    Row(modifier.padding(top = 12.dp).fillMaxWidth().toggleable(on, null, null, role = Role.Switch, onValueChange = save), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
        Badge(icon, if (on) t.accent else t.bg, if (on) t.onAccent else t.dim)
        Label(name, note, Modifier.weight(1f), lines = 2)
        Knob(on)
    }
}

/** A ruler to pull with the value above it, and usual values to tap under it; save runs on every step. */
@Composable
internal fun Ruler(name: String, min: Int, max: Int, step: Int, value: Int, show: (Int) -> String, usual: List<Int> = emptyList(), brief: (Int) -> String = show, save: (Int) -> Unit) {
    val t = LocalTheme.current
    Levels(name, value, t, modifier = Modifier.padding(top = 8.dp).fillMaxWidth().height((50 + Level.HEAD).dp), change = save) { dp -> Ticks(dp, t, min, max, step, value, show) }
    if (usual.isNotEmpty()) Usual(value, usual, brief, save)
}
@Composable
internal fun Usual(now: Int, values: List<Int>, show: (Int) -> String, pick: (Int) -> Unit) {
    val t = LocalTheme.current
    Row(Modifier.padding(top = 14.dp), Arrangement.spacedBy(8.dp)) {
        for (v in values) Pill(show(v), Modifier.weight(1f), main = false, bg = if (v == now) t.accent else t.bg, fg = if (v == now) t.onAccent else t.text, size = 14,
            padding = PaddingValues(4.dp, 11.dp)) { pick(v) }
    }
}

/** Something worth knowing, set apart from what can be tapped. */
@Composable
internal fun Tip(s: String, bad: Boolean = false, modifier: Modifier = Modifier) {
    val t = LocalTheme.current
    val color = if (bad) t.bad else t.dim
    Row(modifier.padding(top = 12.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(t.bg).padding(12.dp, 10.dp, 14.dp, 10.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        Icon(R.drawable.ic_info, color, 18.dp)
        Words(s, 13, color)
    }
}

/** Delete button that needs a second tap. */
@Composable
internal fun Delete(modifier: Modifier = Modifier, act: () -> Unit) {
    var armed by remember { mutableStateOf(false) }
    Small(tr(if (armed) "app.delete_again" else "app.delete"), modifier, fg = LocalTheme.current.bad) { if (armed) act() else armed = true }
}

/** Two or more buttons that share a line. */
@Composable
internal fun Side(top: Int, modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) =
    Row(modifier.padding(top = top.dp).fillMaxWidth(), Arrangement.spacedBy(8.dp), content = content)
