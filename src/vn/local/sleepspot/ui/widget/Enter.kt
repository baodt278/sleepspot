package vn.local.sleepspot.ui.widget

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.min

/**
 * The pieces of a page or a sheet come up one after another; i is the place of this one. Only right after opened, in
 * milliseconds as in SystemClock.uptimeMillis: what is scrolled into sight later is just there.
 */
@Composable
fun Modifier.enter(i: Int, opened: Long): Modifier {
    val at = remember(opened) { Animatable(if (SystemClock.uptimeMillis() - opened < FRESH) 0f else 1f) }
    LaunchedEffect(at) { at.animateTo(1f, tween(340, min(i, MOST) * 38, LinearOutSlowInEasing)) }
    return graphicsLayer { alpha = at.value; translationY = 26 * density * (1 - at.value) }
}
private const val FRESH = 300L
private const val MOST = 9
