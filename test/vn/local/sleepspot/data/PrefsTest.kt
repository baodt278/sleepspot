package vn.local.sleepspot.data

import android.content.SharedPreferences
import java.lang.reflect.Proxy
import vn.local.sleepspot.*
import vn.local.sleepspot.core.Defaults

class PrefsTest {
    private fun all(): List<Prefs.Key<*>> =
        Prefs::class.java.declaredFields.filter { it.type == Prefs.Key::class.java }.map { it.isAccessible = true; it.get(null) as Prefs.Key<*> }

    fun namesAndDefaultsStayAsTheyAreOnPhones() = same(SAVED, all().map { "${it.name}=${it.normal}" }.sorted().joinToString(" "))
    fun namesAreUnique() = same(all().size, all().map { it.name }.toSet().size)
    fun nothingInTheFileIsForgotten() = same(Defaults.settings(), all().map { it.name }.toSet())
    fun emptyStorageGivesTheDefaults() { val p = Memory().prefs; for (k in all()) same(k.normal, k[p]) }
    fun whatIsPutComesBack() {
        val m = Memory()
        Prefs.VOLUME.put(m.editor, 45); Prefs.WIFI.put(m.editor, true); Prefs.AT.put(m.editor, 1_800_000_000_000L); Prefs.LANGUAGE.put(m.editor, "en")
        same(45, Prefs.VOLUME[m.prefs]); same(true, Prefs.WIFI[m.prefs]); same(1_800_000_000_000L, Prefs.AT[m.prefs]); same("en", Prefs.LANGUAGE[m.prefs])
    }
    fun foldedCardsHaveTheirOwnKeys() {
        same("open_volume", Prefs.open("volume", false).name)
        same("p_abc", Prefs.oldSwitch("abc", true).name)
    }

    /** SharedPreferences in memory. */
    private class Memory {
        val map = HashMap<String, Any?>()
        val prefs = fake(SharedPreferences::class.java)
        val editor = fake(SharedPreferences.Editor::class.java)

        private fun <T> fake(type: Class<T>): T = type.cast(Proxy.newProxyInstance(type.classLoader, arrayOf(type)) { self, m, a ->
            when {
                m.name.startsWith("put") -> { map[a[0] as String] = a[1]; self }
                m.name.startsWith("get") -> map.getOrDefault(a[0] as String, a[1])
                else -> throw UnsupportedOperationException(m.name)
            }
        })!!
    }

    private companion object {
        /**
         * What is on people's phones. A line here may be added, never changed: a renamed key loses that setting on update,
         * and a changed default changes the app for everyone who never touched it.
         */
        const val SAVED = "at=0 autoUpdate=true backupName= backupOwn=false cardMotion= clicks=true clock=0 fall=14 fallback=30 helloLast= lang=vi loadAt=0 loadState=0 loadUri= missed=0 pattern=1 picker=0 " +
            "place= placeGps=false placeLooked=0 placeName= placePage=false preload=true press=0 quietFrom=-1 raise=true ringBack=0 ringClock=-1 ringHello= ringMotion= ringNote= " +
            "ringPattern=0 ringSize=125 ringSong=true ringText= snooze=10 sound=gear src= stop=0 theme=night updAt=0 updName= updNotes= vol=70 weather=false " +
            "weatherAt=0 weatherData= welcome=false wh=7 wifi=false wifiAsks=false wm=0"
    }
}
