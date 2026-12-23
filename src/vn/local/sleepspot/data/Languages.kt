package vn.local.sleepspot.data

import android.content.Context
import java.io.IOException
import java.util.Locale
import java.util.Properties
import vn.local.sleepspot.core.Lang

/** The languages in assets/lang. A new file there is a new language, nothing else has to change. */
object Languages {
    private const val DIR = "lang"
    private const val END = ".properties"
    private var all: List<Item>? = null

    /** Makes Lang speak the saved language. */
    fun use(c: Context) {
        val id = Prefs.LANGUAGE[c]
        if (id == Lang.id()) return
        val base = read(c, Lang.BASE)
        Lang.use(id, if (id == Lang.BASE) base else read(c, id), base)
    }

    /** A language that can be chosen, described in its own words. */
    class Item internal constructor(val id: String, p: Properties) {
        val name: String = p.getProperty("language", id)
        val hello: String = p.getProperty("hello", name)
    }

    /** Every language, sorted by name. */
    @Synchronized fun all(c: Context): List<Item> = all ?: c.assets.list(DIR).orEmpty()
        .filter { it.endsWith(END) }.map { f -> f.removeSuffix(END).let { Item(it, read(c, it)) } }
        .sortedBy { it.name }.also { all = it }

    /** The phone's own language where there is one. */
    fun fromPhone(c: Context): String {
        val l = c.resources.configuration.locales
        return Lang.best(List(l.size()) { l[it].toLanguageTag() }, all(c).map { it.id })
    }

    /** "Tiếng Anh" for "en" while Vietnamese is spoken. */
    fun translated(id: String): String {
        val now = Locale.forLanguageTag(Lang.id())
        return Locale.forLanguageTag(id).getDisplayName(now).replaceFirstChar { it.titlecase(now) }
    }

    /** Empty if the file is not there, as when a language was taken out again: BASE is shown then. */
    private fun read(c: Context, id: String): Properties =
        try { c.assets.open("$DIR/$id$END").reader().use(Lang::read) } catch (e: IOException) { Properties() }
}
