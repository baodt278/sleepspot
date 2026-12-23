package vn.local.sleepspot.ui.widget

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import vn.local.sleepspot.data.Prefs

/** A card in colours that run from corner to corner, with a moving picture drawn faintly on top. words, number: see Motion. */
@Composable
fun Scenery(scene: String, colors: List<Color>, modifier: Modifier = Modifier, words: Int = Motion.NOWHERE, number: Int = 0,
            align: Alignment = Alignment.TopStart, content: @Composable BoxScope.() -> Unit = {}) =
    Box(modifier.clip(RoundedCornerShape(20.dp)).background(Brush.linearGradient(colors)), align) {
        if (scene != "plain") Moving(scene, words, number, modifier = Modifier.matchParentSize()) { Motion(it, scene, 20f, words, number) }
        content()
    }

/** The picture the user chose for the cards in the app. */
@Composable @ReadOnlyComposable
fun cardScene(): String = Motion.chosen(Prefs.CARD_MOTION.now(), Prefs.PATTERN.now())
