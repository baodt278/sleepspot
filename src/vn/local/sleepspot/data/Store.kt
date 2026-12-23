package vn.local.sleepspot.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** A named, ordered list of small records kept as JSON in the preferences. Records are found by "id". */
object Store {
    fun load(c: Context, key: String): MutableList<JSONObject> {
        val out = mutableListOf<JSONObject>()
        try {
            val a = JSONArray(Prefs.of(c).getString(key, "[]"))
            for (i in 0 until a.length()) out += a.getJSONObject(i)
        } catch (broken: JSONException) { Journal.note("bad $key") }
        return out
    }

    fun exists(c: Context, key: String): Boolean = Prefs.of(c).contains(key)
    fun save(c: Context, key: String, list: List<JSONObject>) = Prefs.of(c).edit().putString(key, JSONArray(list).toString()).apply()

    fun item(vararg fields: Pair<String, Any>): JSONObject = JSONObject().apply { for ((k, v) in fields) put(k, v) }

    fun find(list: List<JSONObject>, id: String): JSONObject? = list.firstOrNull { it.optString("id") == id }

    /** Nothing happens when it was deleted meanwhile. */
    fun set(c: Context, key: String, id: String, vararg fields: Pair<String, Any>) {
        val l = load(c, key)
        val o = find(l, id) ?: return
        for ((k, v) in fields) o.put(k, v)
        save(c, key, l)
    }
    fun remove(c: Context, key: String, id: String) = save(c, key, load(c, key).filter { it.optString("id") != id })
}
