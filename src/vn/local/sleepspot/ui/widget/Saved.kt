package vn.local.sleepspot.ui.widget

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.staticCompositionLocalOf
import vn.local.sleepspot.data.Prefs

/** The settings as the screen sees them: whatever reads one here is drawn again when that one changes, and nothing else is. */
class Saved(context: Context) {
    private val prefs = Prefs.of(context)
    private val changes = HashMap<String, MutableIntState>()
    // Android itself holds it only weakly
    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, name -> changes[name]?.let { it.intValue++ } }

    init { prefs.registerOnSharedPreferenceChangeListener(listener) }
    fun close() = prefs.unregisterOnSharedPreferenceChangeListener(listener)

    operator fun <T : Any> get(key: Prefs.Key<T>): T { version(key.name); return key[prefs] }
    /** Goes up whenever what is saved under this name changes; for the lists in data/Store. */
    fun version(name: String): Int = changes.getOrPut(name) { mutableIntStateOf(0) }.intValue
}
val LocalSaved = staticCompositionLocalOf<Saved> { error("no settings") }

/** What a setting is now. */
@Composable @ReadOnlyComposable
fun <T : Any> Prefs.Key<T>.now(): T = LocalSaved.current[this]
