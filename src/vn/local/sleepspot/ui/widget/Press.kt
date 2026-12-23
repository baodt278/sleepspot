package vn.local.sleepspot.ui.widget

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import vn.local.sleepspot.core.tr
import vn.local.sleepspot.data.Prefs

/** What a button does while it is pressed; the user picks one. */
object Press {
    // Saved on people's phones: never change or reuse a number.
    const val SINK = 0
    const val BOUNCE = 1
    const val SHAKE = 2
    const val FADE = 3
    const val NONE = 4
    fun names(): List<String> = listOf("sink", "bounce", "shake", "fade", "none").map { tr("press.$it") }

    /** How far a thing is pressed down, and how far through a shake it is. */
    class Effect internal constructor(private val kind: Int) {
        private val down = Animatable(0f)
        private val shake = Animatable(0f)

        suspend fun press() {
            if (kind == SHAKE) shake() else if (kind != NONE) down.animateTo(1f, tween(90, easing = LinearOutSlowInEasing))
        }
        suspend fun back() {
            if (kind == BOUNCE) down.animateTo(0f, spring(.35f, Spring.StiffnessMediumLow * 1.6f)) else down.animateTo(0f, tween(170, easing = LinearOutSlowInEasing))
        }
        suspend fun shake() {
            shake.snapTo(0f)
            shake.animateTo(1f, tween(320, easing = LinearEasing))
        }
        internal fun Modifier.moved() = graphicsLayer {
            val d = down.value
            val s = 1 - d * when (kind) { BOUNCE -> .1f; FADE -> 0f; else -> .05f }
            scaleX = s; scaleY = s
            if (kind == FADE) alpha = 1 - .55f * d.coerceIn(0f, 1f)
            // left, right, and ever less
            val at = shake.value * 5
            val i = at.toInt().coerceAtMost(4)
            translationX = 7 * density * (SWAY[i] + (SWAY[i + 1] - SWAY[i]) * (at - i))
        }
        private companion object { val SWAY = floatArrayOf(0f, -1f, 1f, -.6f, .4f, 0f) }
    }

    /** Plays an effect over and over, to show what it does. */
    @Composable
    fun demo(kind: Int): Modifier {
        val m = remember(kind) { Effect(kind) }
        if (kind != NONE) LaunchedEffect(m) {
            delay(600)
            while (true) { m.press(); m.back(); delay(1300) }
        }
        return with(m) { Modifier.moved() }
    }
}

/** For what is to shake because something was wrong: call shake() on it. */
@Composable
fun rememberShake(): Press.Effect = remember { Press.Effect(Press.SHAKE) }
fun Modifier.shaken(m: Press.Effect): Modifier = with(m) { moved() }

/** A thing that can be tapped, with the effect the user picked. It never plays when a scroll starts on it. */
@Composable
fun Modifier.tap(label: String? = null, role: Role = Role.Button, act: () -> Unit): Modifier {
    val kind = Prefs.PRESS.now()
    val m = remember(kind) { Press.Effect(kind) }
    val source = remember { MutableInteractionSource() }
    LaunchedEffect(m) {
        // One after the other: a quick tap is seen as well
        source.interactions.collect { if (it is PressInteraction.Press) m.press() else if (it is PressInteraction.Release || it is PressInteraction.Cancel) launch { m.back() } }
    }
    return with(m) { moved() }.clickable(source, null, onClickLabel = label, role = role, onClick = act)
}
