package vn.local.sleepspot.data

import android.content.Context
import vn.local.sleepspot.core.Defaults

/** Loads assets/defaults. */
object DefaultFiles {
    fun load(c: Context) = Defaults.use { c.assets.open("defaults/$it.properties").reader() }
}
