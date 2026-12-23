package vn.local.sleepspot.spotify

import android.content.Context
import java.io.IOException
import java.net.URLEncoder
import org.json.JSONException
import org.json.JSONObject
import vn.local.sleepspot.core.Defaults
import vn.local.sleepspot.core.SpotifyLink
import vn.local.sleepspot.data.Prefs
import vn.local.sleepspot.data.Store
import vn.local.sleepspot.data.Web

/** The user's playlists. Fields: id (spotify: URI), name, on, state, info, cover (its picture, when one was picked). */
object Playlists {
    /** state: "" never checked, link = link exists, dead = link not found, played = really played, silent = did not play */
    const val KEY = "playlists"

    /** The ones the app comes with, see assets/defaults/playlists.properties. */
    private fun item(p: Defaults.Playlist, on: Boolean = p.on) = Store.item("id" to p.uri, "name" to p.name, "on" to on)

    fun all(c: Context): MutableList<JSONObject> {
        if (!Store.exists(c, KEY)) {                       // first run, or coming from the version with fixed switches
            val l = Defaults.playlists().mapTo(mutableListOf()) { item(it, Prefs.oldSwitch(it.uri.substringAfterLast(':'), it.on)[c]) }
            var n = 0
            for (uri in SpotifyLink.find(Prefs.OLD_LINKS[c])) if (Store.find(l, uri) == null)
                l.add(n++, Store.item("id" to uri, "name" to Defaults.mine(n), "on" to true))
            Store.save(c, KEY, l)
        }
        return Store.load(c, KEY)
    }

    /** Puts back the ones the app came with that were deleted; everything else stays as it is. */
    fun restore(c: Context) = Store.save(c, KEY, all(c) + missing(c).map { item(it) })
    fun complete(c: Context): Boolean = missing(c).isEmpty()
    private fun missing(c: Context) = all(c).let { l -> Defaults.playlists().filter { Store.find(l, it.uri) == null } }

    /** One that is on, other than this one; this one when there is no other. */
    fun other(c: Context, uri: String): String = (enabled(c) - uri).randomOrNull() ?: uri

    fun enabled(c: Context): List<String> = all(c).filter { it.optBoolean("on") }.map { it.optString("id") }

    fun random(c: Context): String = enabled(c).randomOrNull() ?: Defaults.playlists().first().uri

    /** Asks Spotify's public oEmbed page for the title. Null when the link does not exist. Not for the main thread. */
    fun lookup(uri: String): String? = try {
        JSONObject(String(Web.get("https://open.spotify.com/oembed?url=" + URLEncoder.encode(SpotifyLink.web(uri), "UTF-8"), 1_000_000))).optString("title")
    } catch (e: Web.Refused) { if (e.code == 404 || e.code == 400) null else throw e }
    catch (e: JSONException) { throw IOException(e) }
}
