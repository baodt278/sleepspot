package vn.local.sleepspot.core

import java.io.Reader
import java.util.Properties

/**
 * Everything the app starts with, from assets/defaults: settings, playlists, colours, lists to choose from. The code
 * only knows the names. data/DefaultFiles loads it when the app's process starts, the tests read the same files.
 */
object Defaults {
    /** The files, without ".properties". */
    val FILES = listOf("settings", "playlists", "themes", "lists")
    private var all = emptyMap<String, Properties>()

    /** open: gives the contents of one of the files. */
    fun use(open: (String) -> Reader) { all = FILES.associateWith { f -> open(f).use(Lang::read) } }

    /** A missing name is a mistake in the files, which the tests find. */
    fun text(file: String, name: String): String =
        all[file]?.getProperty(name)?.trim() ?: throw IllegalStateException("assets/defaults/$file.properties: $name is missing")

    fun setting(name: String): String = text("settings", name)
    fun settings(): Set<String> = all.getValue("settings").stringPropertyNames()

    fun list(name: String): List<String> = split(text("lists", name))
    fun numbers(name: String): List<Int> = list(name).map(String::toInt)
    private fun split(s: String) = s.split(',').map(String::trim)

    class Playlist internal constructor(val uri: String, val name: String, val on: Boolean)

    fun playlists(): List<Playlist> =
        generateSequence(1) { it + 1 }.takeWhile { all.getValue("playlists").containsKey("$it.id") }.map {
            Playlist("spotify:playlist:" + text("playlists", "$it.id"), text("playlists", "$it.name"), text("playlists", "$it.on").toBooleanStrict())
        }.toList()

    /** The name for the user's own playlist number n that came without one. */
    fun mine(n: Int): String = text("playlists", "mine") + " " + n

    fun themes(): List<String> = split(text("themes", "all"))
    fun light(theme: String): Boolean = text("themes", "$theme.light").toBooleanStrict()
    /** Backgrounds of the alarm screen besides the one of the theme; colors("ringback", id) has their colours. */
    fun ringBacks(): List<String> = split(text("themes", "ringbacks"))
    /** Colours as Android wants them, 0xFFrrggbb. */
    fun colors(theme: String, part: String): IntArray = split(text("themes", "$theme.$part")).map {
        require(it.matches(Regex("#[0-9A-F]{6}"))) { "$theme.$part: $it" }
        (0xFF000000L or it.drop(1).toLong(16)).toInt()
    }.toIntArray()
}
