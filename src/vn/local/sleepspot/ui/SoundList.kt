package vn.local.sleepspot.ui

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.json.JSONObject
import vn.local.sleepspot.R
import vn.local.sleepspot.core.tr
import vn.local.sleepspot.data.Prefs
import vn.local.sleepspot.data.Store
import vn.local.sleepspot.ui.widget.Clicks
import vn.local.sleepspot.ui.widget.Field
import vn.local.sleepspot.ui.widget.Icon
import vn.local.sleepspot.ui.widget.LocalSaved
import vn.local.sleepspot.ui.widget.LocalTheme
import vn.local.sleepspot.ui.widget.Moving
import vn.local.sleepspot.ui.widget.Small
import vn.local.sleepspot.ui.widget.WaveSample
import vn.local.sleepspot.ui.widget.now

// The card with the selection sounds, and the sheet to edit one.

@Composable
private fun sounds(): List<JSONObject> {
    val a = LocalShell.current.a
    val version = LocalSaved.current.version(Clicks.KEY)
    return remember(version) { Clicks.all(a) }
}
@Composable
private fun chosen(l: List<JSONObject>): String = Prefs.SOUND.now().let { id -> if (Store.find(l, id) != null) id else l.firstOrNull()?.optString("id").orEmpty() }

internal fun LazyListScope.soundCard() = fold("sounds", R.drawable.ic_volume, tr("sounds.title"),
    { val l = sounds(); val now = Store.find(l, chosen(l)); if (!Prefs.CLICKS.now() || now == null) tr("sounds.off") else Clicks.name(now) }) {
    val shell = LocalShell.current
    val a = shell.a
    val on = Prefs.CLICKS.now()
    val add = rememberFile { Toast.makeText(a, Clicks.add(a, it) ?: tr("sounds.added"), Toast.LENGTH_LONG).show() }
    Toggle(R.drawable.ic_volume, tr("sounds.switch"), "", on) { Prefs.CLICKS[a] = it; if (it) Clicks.preview(a) }
    if (!on) return@fold

    val l = sounds()
    val chosen = chosen(l)
    Options(R.drawable.ic_volume, tr("sounds.title"), l.size, l.indexOfFirst { it.optString("id") == chosen }) { i ->
        val o = l.getOrNull(i) ?: return@Options
        val id = o.optString("id")
        val name = Clicks.name(o)
        val plays = id == Prefs.SOUND.now() || id == chosen
        Tile(name, plays, pick = { Clicks.choose(a, id) }) {
            Box(Modifier.fillMaxWidth().height(56.dp)) {
                Wave(id, plays, Modifier.matchParentSize().padding(end = 28.dp))         // the pencil sits there
                val edit = tr("sounds.edit", name)
                Box(Modifier.align(Alignment.TopEnd).size(40.dp).clickable(role = Role.Button, onClick = choosing { shell.editSound(id) }).semantics { contentDescription = edit }, Alignment.TopEnd) {
                    Icon(R.drawable.ic_edit, LocalTheme.current.dim, 25.dp, Modifier.padding(4.dp))
                }
            }
        }
    }
    Small(tr("sounds.add_button"), Modifier.padding(top = 10.dp).fillMaxWidth(), act = add)
    if (!remember(l) { Clicks.complete(a) }) Small(tr("sounds.restore"), Modifier.padding(top = 8.dp).fillMaxWidth()) { Clicks.restore(a); Clicks.load(a) }
}

@Composable
private fun Wave(id: String, plays: Boolean, modifier: Modifier) {
    val t = LocalTheme.current
    Moving(t, id, plays, modifier = modifier) { WaveSample(it, t, id, plays) }
}

internal fun Shell.editSound(id: String) = show {
    val o = Store.find(sounds(), id) ?: return@show          // just deleted
    val name = rememberTextFieldState(Clicks.name(o))
    Header(R.drawable.ic_volume, tr("sounds.edit_title"), Clicks.name(o), Modifier.piece(0))
    Wave(id, true, Modifier.piece(14).height(56.dp))
    Field(name, tr("app.name"), Modifier.piece(14))
    Delete(Modifier.piece(12)) { close(); Clicks.remove(a, id) }
    Buttons(tr("app.save")) {
        val n = name.text.trim().toString()
        if (n.isNotEmpty() && n != Clicks.name(o)) Store.set(a, Clicks.KEY, id, "name" to n)
    }
}
