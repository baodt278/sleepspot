package vn.local.sleepspot.ui.widget

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.maxLengthTrim
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import vn.local.sleepspot.ui.widget.Drawing.Companion.ease
import vn.local.sleepspot.ui.widget.Drawing.Companion.part

/** White that can be seen through, for things on a coloured card. */
val GLASS = Color(0x33FFFFFF)
val SOFT = Color(0xE0FFFFFF)
/** Words on something white. */
val INK = Color(0xFF1A1A2E)
private val MEDIUM = FontFamily(Drawing.BOLD)

/** Words, in the one weight the app uses. lines: more than that end in "…". */
@Composable
fun Words(s: String, size: Number, color: Color, modifier: Modifier = Modifier, align: TextAlign = TextAlign.Start, lines: Int = Int.MAX_VALUE,
          font: FontFamily = MEDIUM, spacing: Float = 1.18f) =
    BasicText(s, modifier, TextStyle(color, size.toFloat().sp, fontFamily = font, textAlign = align, lineHeight = spacing.em),
        overflow = if (lines == Int.MAX_VALUE) TextOverflow.Clip else TextOverflow.Ellipsis, maxLines = lines)

@Composable
fun Icon(@DrawableRes res: Int, color: Color, size: Dp, modifier: Modifier = Modifier) =
    Image(painterResource(res), null, modifier.size(size), colorFilter = ColorFilter.tint(color))

/** A button. The main one of a page or a sheet is in the accent colour, and a light crosses it now and then. */
@Composable
fun Pill(s: String, modifier: Modifier = Modifier, main: Boolean = false, @DrawableRes icon: Int? = null, bg: Color = LocalTheme.current.let { if (main) it.accent else it.bg },
         fg: Color = LocalTheme.current.let { if (main) it.onAccent else it.text }, size: Number = 16, label: String? = null,
         padding: PaddingValues = PaddingValues(20.dp, 14.dp), act: () -> Unit) =
    Box(modifier.tap(act = act).clip(ROUND).background(bg).semantics(mergeDescendants = true) { if (label != null) contentDescription = label }, Alignment.Center) {
        if (main) Glint()
        Row(Modifier.padding(padding), Arrangement.Center, Alignment.CenterVertically) {
            if (icon != null) { Icon(icon, fg, 20.dp); Spacer(Modifier.width(10.dp)) }
            Words(s, size, fg, align = TextAlign.Center)
        }
    }
private val ROUND = RoundedCornerShape(28.dp)

/** A smaller one, for what is done less often. */
@Composable
fun Small(s: String, modifier: Modifier = Modifier, bg: Color = LocalTheme.current.bg, fg: Color = LocalTheme.current.text, act: () -> Unit) =
    Pill(s, modifier, bg = bg, fg = fg, size = 14, padding = PaddingValues(12.dp, 11.dp), act = act)

@Composable
private fun BoxScope.Glint() {
    val beat = LocalBeat.current
    Spacer(Modifier.matchParentSize().graphicsLayer {}.drawBehind {
        val at = part(beat.time.toFloat() / EVERY) * EVERY / LONG
        if (at < 1 && Beat.on()) {
            val wide = 70.dp.toPx()
            withTransform({
                translate(-wide * 1.5f + (size.width + wide * 2) * ease(at))
                transform(Matrix().apply { values[4] = -.35f })
            }) { drawRect(Brush.horizontalGradient(listOf(Color.White.copy(0f), Color.White.copy(.35f), Color.White.copy(0f)), 0f, wide), Offset.Zero, size.copy(width = wide)) }
        }
    })
}
private const val EVERY = 5f             // seconds
private const val LONG = .9f

/** The part of a switch that is seen; what is around it takes the tap. */
@Composable
fun Knob(on: Boolean, modifier: Modifier = Modifier) {
    val t = LocalTheme.current
    val at by animateDpAsState(if (on) 23.dp else 3.dp)
    Box(modifier.size(46.dp, 26.dp).clip(CircleShape).background(if (on) t.accent else t.dim.copy(.35f))) {
        Box(Modifier.offset { IntOffset(at.roundToPx(), 3.dp.roundToPx()) }.size(20.dp).clip(CircleShape).background(if (on) t.onAccent else t.text))
    }
}

/** A rounded text box. most: letters that fit in. */
@Composable
fun Field(state: TextFieldState, hint: String, modifier: Modifier = Modifier, most: Int = Int.MAX_VALUE, lines: IntRange = 1..1,
          keyboard: KeyboardOptions = KeyboardOptions.Default, done: (() -> Unit)? = null) {
    val t = LocalTheme.current
    val style = TextStyle(t.text, 16.sp, fontFamily = MEDIUM, lineHeight = 1.18.em)
    BasicTextField(state, modifier.semantics { contentDescription = hint }, inputTransformation = if (most == Int.MAX_VALUE) null else InputTransformation.maxLengthTrim(most),
        textStyle = style, keyboardOptions = keyboard, onKeyboardAction = if (done == null) null else { _ -> done() }, cursorBrush = SolidColor(t.accent),
        lineLimits = if (lines.last == 1) TextFieldLineLimits.SingleLine else TextFieldLineLimits.MultiLine(lines.first, lines.last),
        decorator = { inside ->
            Box(Modifier.clip(RoundedCornerShape(14.dp)).background(t.bg).padding(16.dp, 14.dp)) {
                if (state.text.isEmpty()) Words(hint, 16, t.dim, lines = lines.last)
                inside()
            }
        })
}
