package vn.local.sleepspot

import java.io.File
import java.lang.reflect.InvocationTargetException
import java.lang.reflect.Modifier
import java.util.TimeZone
import kotlin.system.exitProcess
import vn.local.sleepspot.core.*
import vn.local.sleepspot.data.PrefsTest

/** A very small test runner, so the project needs no test library. Every public method of the classes below is one test. */
private val TESTS = listOf(
    SleepPlanTest::class.java, ReleaseTest::class.java, SpotifyLinkTest::class.java, SumTest::class.java, TimeEntryTest::class.java, GaugeTest::class.java,
    DealTest::class.java, LoadingTest::class.java, CallingTest::class.java, WifiTryTest::class.java, LangTest::class.java, GreetingTest::class.java,
    WeatherTest::class.java, DefaultsTest::class.java, PrefsTest::class.java)

fun main() {
    TimeZone.setDefault(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"))
    Defaults.use { File("assets/defaults/$it.properties").reader() }
    var ok = 0
    var bad = 0
    for (t in TESTS) for (m in t.declaredMethods.filter { Modifier.isPublic(it.modifiers) && it.parameterCount == 0 && !it.isSynthetic }) {
        speak("vi")
        try { m.invoke(t.getConstructor().newInstance()); ok++ }
        catch (e: InvocationTargetException) { bad++; println("FAIL ${t.simpleName}.${m.name}: ${e.cause}") }
    }
    println("$ok tests passed, $bad failed")
    if (bad > 0 || ok == 0) exitProcess(1)
}

/** The real texts of a language. */
fun speak(id: String) = Lang.use(id, texts(id), texts(Lang.BASE))
private fun texts(id: String) = File("assets/lang/$id.properties").reader().use(Lang::read)

fun same(want: Any?, got: Any?) { if (want != got) throw AssertionError("wanted <$want> but got <$got>") }
fun yes(b: Boolean) = same(true, b)
fun no(b: Boolean) = same(false, b)
