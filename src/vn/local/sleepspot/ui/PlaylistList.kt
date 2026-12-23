package vn.local.sleepspot.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.io.IOException
import java.util.Random
import kotlin.concurrent.thread
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import vn.local.sleepspot.R
import vn.local.sleepspot.core.Deal
import vn.local.sleepspot.core.SpotifyLink
import vn.local.sleepspot.core.tr
import vn.local.sleepspot.data.Store
import vn.local.sleepspot.spotify.Playlists
import vn.local.sleepspot.spotify.TrialPlay
import vn.local.sleepspot.ui.widget.Cover
import vn.local.sleepspot.ui.widget.Field
import vn.local.sleepspot.ui.widget.Icon
import vn.local.sleepspot.ui.widget.Knob
import vn.local.sleepspot.ui.widget.LocalSaved
import vn.local.sleepspot.ui.widget.LocalTheme
import vn.local.sleepspot.ui.widget.Moving
import vn.local.sleepspot.ui.widget.Pill
import vn.local.sleepspot.ui.widget.Small
import vn.local.sleepspot.ui.widget.Strip
import vn.local.sleepspot.ui.widget.Words
import vn.local.sleepspot.ui.widget.rememberStrip
import vn.local.sleepspot.ui.widget.tap

// The card with the playlists, and the sheets to add and edit one.

private var checking by mutableStateOf(false)

/** All of them, always as they are now. */
@Composable
internal fun playlists(): List<JSONObject> {
    val a = LocalShell.current.a
    val version = LocalSaved.current.version(Playlists.KEY)
    return remember(version) { Playlists.all(a) }
}

/** The picture of each playlist: the one picked for it, or else one dealt out by its link. */
@Composable
private fun covers(l: List<JSONObject>): List<String> = remember(l) {
    val dealt = Deal.byName(l.map { it.optString("id") }, Cover.IDS.size)
    l.mapIndexed { i, o -> o.optString("cover").takeIf { it in Cover.IDS } ?: Cover.IDS[dealt[i]] }
}

internal fun LazyListScope.playlistCard() = fold("playlists", R.drawable.ic_music, "Playlist",
    { playlists().let { l -> tr("playlists.now", l.count { it.optBoolean("on") }, l.size) } }) {
    val shell = LocalShell.current
    val a = shell.a
    val l = playlists()
    val covers = covers(l)
    Side(12) {
        Pill(tr("playlists.add_button"), Modifier.weight(1f), main = true, size = 14, padding = PaddingValues(4.dp, 11.dp)) { shell.addPlaylist() }
        Small(tr(if (checking) "app.checking" else "playlists.check_links"), Modifier.weight(1f)) { checkAll(shell) }
    }
    if (l.size > 3) Tiles(l.size, -1, { if (it < l.size) PlaylistTile(l[it], covers[it]) }) {
        shell.show { val all = playlists(); val pictures = covers(all); Everything(R.drawable.ic_music, "Playlist", all.size, 0) { PlaylistLine(all[it], pictures[it]) } }
    } else for ((i, o) in l.withIndex()) PlaylistLine(o, covers[i])
    Small(tr("playlists.shuffle_covers"), Modifier.padding(top = 12.dp).fillMaxWidth()) {
        val all = Playlists.all(a)
        val dealt = Deal.shuffled(all.size, Cover.IDS.size, Random())
        for ((i, o) in all.withIndex()) o.put("cover", Cover.IDS[dealt[i]])
        Store.save(a, Playlists.KEY, all)
    }
    if (!remember(l) { Playlists.complete(a) }) Small(tr("playlists.restore"), Modifier.padding(top = 8.dp).fillMaxWidth()) { Playlists.restore(a) }
}

/** A playlist's cover: colours of its own, always the same ones. The picture moves while it is on. */
@Composable
private fun CoverOf(id: String, picture: String, on: Boolean, modifier: Modifier) {
    val hue = (id.hashCode() * 47).mod(360).toFloat()
    Moving(id, picture, on, modifier = modifier.clip(RoundedCornerShape(12.dp)).background(Brush.linearGradient(listOf(Color.hsv(hue, .6f, .8f), Color.hsv((hue + 40) % 360, .7f, .5f)))), moves = on) {
        Cover(it, picture, id.hashCode(), on)
    }
}

/** A tap switches it on or off, the pencil opens it. */
@Composable
private fun PlaylistTile(o: JSONObject, cover: String) {
    val shell = LocalShell.current
    val id = o.optString("id")
    val name = o.optString("name")
    val on = o.optBoolean("on")
    val now = state(o)
    Tile(name, on, note = now ?: tr(if (on) "playlists.is_on" else "playlists.is_off"), noteColor = color(o), pick = { Store.set(shell.a, Playlists.KEY, id, "on" to !on) }) {
        Box(Modifier.fillMaxWidth().height(84.dp)) {
            CoverOf(id, cover, on, Modifier.matchParentSize())
            val edit = tr("playlists.edit_title") + ": " + name
            Box(Modifier.align(Alignment.TopEnd).size(40.dp).clickable(role = Role.Button) { shell.editPlaylist(id) }.semantics { contentDescription = edit }, Alignment.Center) {
                Icon(R.drawable.ic_edit, Color.White, 22.dp, Modifier.padding(start = 2.dp, bottom = 2.dp))
            }
        }
    }
}

/** The same over the whole width, with a switch; a tap opens it. */
@Composable
private fun PlaylistLine(o: JSONObject, cover: String) {
    val shell = LocalShell.current
    val id = o.optString("id")
    val name = o.optString("name")
    val on = o.optBoolean("on")
    Row(Modifier.fillMaxWidth().tap(act = choosing { shell.editPlaylist(id) }).padding(vertical = 10.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
        CoverOf(id, cover, on, Modifier.size(44.dp))
        Label(name, state(o) ?: tr("playlists.untested"), Modifier.weight(1f), color(o))
        Box(Modifier.toggleable(on, null, null, role = Role.Switch) { Store.set(shell.a, Playlists.KEY, id, "on" to it) }.semantics { contentDescription = name }.padding(6.dp, 10.dp)) { Knob(on) }
    }
}

/** What is known about it; null = nothing yet. */
@Composable
private fun state(o: JSONObject): String? {
    LocalShell.current.watch()
    return if (o.optString("id") == TrialPlay.running()) tr("playlists.testing") else when (o.optString("state")) {
        "played" -> tr("playlists.plays", o.optString("info"))
        "silent" -> tr("playlists.did_not_play")
        "link" -> tr("playlists.link_works")
        "dead" -> tr("playlists.link_not_found")
        else -> null
    }
}
@Composable
private fun color(o: JSONObject) = LocalTheme.current.let { when (o.optString("state")) { "played", "link" -> it.good; "silent", "dead" -> it.bad; else -> it.dim } }

/** All pictures in a row to pick one, and a button that picks for you. */
@Composable
private fun Pictures(id: String, now: Int, modifier: Modifier, pick: (Int) -> Unit) {
    val t = LocalTheme.current
    val s = rememberStrip(Cover.IDS.size, now, 56.dp, 8.dp)
    Strip(s, 56.dp, modifier, 8.dp) { i ->
        val name = tr("cover." + Cover.IDS[i])
        Box(Modifier.fillMaxWidth().tap { pick(i) }.clip(RoundedCornerShape(16.dp)).background(if (i == now) t.accent else t.bg).padding(3.dp).semantics { contentDescription = name; selected = i == now }) {
            CoverOf(id, Cover.IDS[i], true, Modifier.size(50.dp))
        }
    }
}

internal fun Shell.addPlaylist() = show {
    val t = LocalTheme.current
    val scope = rememberCoroutineScope()
    val link = rememberTextFieldState()
    val name = rememberTextFieldState()
    var note by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    Header(R.drawable.ic_music, tr("playlists.add_title"), tr("playlists.add_how"), Modifier.piece(0))
    Field(link, tr("playlists.link"), Modifier.piece(14))
    Field(name, tr("playlists.name_hint"), Modifier.piece(10))
    Words(note, 14, if (busy) t.dim else t.bad, Modifier.piece(8))
    Buttons(tr("playlists.add"), close = false) {
        val uri = SpotifyLink.find(link.text.toString()).firstOrNull()
        val same = uri?.let { Store.find(Playlists.all(a), it) }
        if (busy) return@Buttons
        if (uri == null) note = tr("playlists.not_a_link")
        else if (same != null) note = tr("playlists.already", same.optString("name"))
        else scope.launch {                  // ends when the sheet is closed meanwhile
            busy = true
            note = tr("app.checking")
            var title: String? = null
            val state = try { title = withContext(Dispatchers.IO) { Playlists.lookup(uri) }; if (title == null) "dead" else "link" } catch (offline: IOException) { "" }
            busy = false
            if (state == "dead") note = tr("playlists.not_found")
            else {
                val n = name.text.trim().toString().ifEmpty { title.orEmpty() }.ifEmpty { tr("playlists.my_playlist") }
                Store.save(a, Playlists.KEY, listOf(Store.item("id" to uri, "name" to n, "on" to true, "state" to state)) + Playlists.all(a))
                close()
            }
        }
    }
}

internal fun Shell.editPlaylist(id: String) = show {
    val l = playlists()
    val at = l.indexOfFirst { it.optString("id") == id }
    if (at < 0) return@show                  // just deleted
    val o = l[at]
    val before = Cover.IDS.indexOf(covers(l)[at])
    var cover by remember { mutableIntStateOf(before) }
    val name = rememberTextFieldState(o.optString("name"))
    fun save() {
        if (cover != before) Store.set(a, Playlists.KEY, id, "cover" to Cover.IDS[cover])
        val n = name.text.trim().toString()
        if (n.isNotEmpty()) Store.set(a, Playlists.KEY, id, "name" to n)
    }
    Header(tr("playlists.edit_title"), state(o) ?: tr("playlists.untested"), Modifier.piece(0)) { CoverOf(id, Cover.IDS[cover], true, Modifier.size(44.dp)) }
    Field(name, tr("app.name"), Modifier.piece(14))
    Pictures(id, cover, Modifier.piece(12)) { cover = it }
    Small(tr("playlists.random_cover"), Modifier.piece(10)) { cover = Deal.other(cover, Cover.IDS.size, Random()) }
    Side(0, Modifier.piece(12)) {
        Small("▶  " + tr("playlists.test_play"), Modifier.weight(1f)) { save(); this@show.close(); TrialPlay.start(a, id); refresh() }
        Delete(Modifier.weight(1f)) { this@show.close(); Store.remove(a, Playlists.KEY, id) }
    }
    Tip(tr("playlists.test_play_note"), modifier = Modifier.piece(0))
    Buttons(tr("app.save")) { save() }
}

internal fun checkAll(shell: Shell) {
    if (checking) return
    checking = true
    val app = shell.a.applicationContext
    thread {
        var offline = false
        for (o in Playlists.all(app)) {
            val id = o.optString("id")
            val state = try { if (Playlists.lookup(id) == null) "dead" else "link" } catch (e: IOException) { offline = true; break }
            val keep = state == "link" && o.optString("state") == "played"       // really playing says more
            if (!keep) app.mainExecutor.execute { Store.set(app, Playlists.KEY, id, "state" to state) }
        }
        app.mainExecutor.execute {
            checking = false
            if (offline) Toast.makeText(app, tr("playlists.offline"), Toast.LENGTH_LONG).show()
        }
    }
}
