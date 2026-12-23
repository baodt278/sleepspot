package vn.local.sleepspot.core

import kotlin.math.roundToLong
import vn.local.sleepspot.*

class WeatherTest {
    private fun all(v: Int) = IntArray(24) { v }
    private fun with(v: Int, hour: Int, other: Int) = all(v).also { it[hour] = other }
    private fun of(temp: IntArray, code: IntArray, wet: IntArray) = Weather(START, temp, code, wet, with(1, 0, 0))
    private fun hour(n: Double) = ((START + n * 3600) * 1000).roundToLong()
    private fun Weather.after(n: Double) = at(hour(n))!!

    fun theHourItIsCounts() {
        val w = of(with(20, 3, 27), all(0), all(0))
        same(20, w.after(2.99).temp); same(27, w.after(3.0).temp); same(27, w.after(3.99).temp); same(20, w.after(4.0).temp)
        yes(w.after(0.0).night); no(w.after(1.0).night)
    }
    fun nothingIsKnownOutsideTheForecast() {
        val w = of(all(20), all(0), all(0))
        same(null, w.at(hour(-0.01))); same(null, w.at(hour(24.0))); yes(w.at(hour(23.9)) != null)
    }
    fun lowAndHighAreOfTheNextTwelveHours() {
        val w = of(with(20, 13, 33), all(0), all(0))
        same(20, w.after(1.0).high); same(33, w.after(2.0).high); same(20, w.after(2.0).low); same(20, w.after(14.0).high)
    }
    fun adviceNamesWhatMattersMost() {
        fun advice(temp: IntArray, code: IntArray, wet: IntArray) = of(temp, code, wet).after(0.0).advice
        same("", advice(all(25), all(3), all(49)))
        same("umbrella", advice(all(25), all(3), with(0, 11, 50)))
        same("", advice(all(25), all(3), with(0, 12, 50)))
        same("storm", advice(all(25), with(0, 5, 95), all(90)))
        same("cold", advice(with(20, 4, 15), all(0), all(0)))
        same("hot", advice(with(30, 4, 35), all(0), all(0)))
        same("umbrella", advice(all(10), all(61), all(80)))
    }
    fun everyOfficialCodeHasItsSky() {
        val want = mapOf("clear" to "0 1", "partly" to "2", "cloudy" to "3", "fog" to "45 48", "drizzle" to "51 53 55 56 57",
            "rain" to "61 63 65 66 67 80 81 82", "snow" to "71 73 75 77 85 86", "storm" to "95 96 99")
        for ((sky, codes) in want) for (c in codes.split(' ')) same(sky, Weather.sky(c.toInt()))
    }
    fun sceneFollowsTheSkyAndTheNight() {
        same("sun", Weather.scene("clear", false)); same("stars", Weather.scene("clear", true)); same("clouds", Weather.scene("partly", false))
        same("rain", Weather.scene("drizzle", true)); same("storm", Weather.scene("storm", false)); same("mist", Weather.scene("fog", false))
    }
    fun whatIsSavedComesBack() {
        val s = of(with(-3, 5, 12), with(3, 5, 61), with(0, 5, 70)).save()
        val back = Weather.read(s)!!
        same(s, back.save()); same(12, back.after(5.0).temp); same(-3, back.after(5.0).low)
    }
    fun damagedDataIsNoWeather() { for (s in listOf("", "x", "1|2|3", "1|1,2|1|1|1", "a|1|1|1|1", "1|1|1|1|", "1||||")) same(null, Weather.read(s)) }
    fun placesAreRounded() { same("21.03,105.85", Weather.near(21.0278, 105.8542)); same("-0.13,51.51", Weather.near(-0.1278, 51.5074)) }
    fun anAddressLosesItsFrontUntilAPlaceIsLeft() {
        same(listOf("12 Trần Duy Hưng, Cầu Giấy, Hà Nội", "Cầu Giấy, Hà Nội", "Hà Nội"), Weather.searches(" 12 Trần Duy Hưng, Cầu Giấy,  Hà Nội "))
        same(listOf("Quận Tân Bình", "Tân Bình"), Weather.searches("Quận Tân Bình"))
        same(listOf("TP.Vinh", "Vinh"), Weather.searches("TP.Vinh"))
        same(listOf("Quận 1, TP. Hồ Chí Minh", "1, TP. Hồ Chí Minh", "TP. Hồ Chí Minh", "Hồ Chí Minh"), Weather.searches("Quận 1, TP. Hồ Chí Minh"))
        same(listOf("Phú Quốc"), Weather.searches("Phú Quốc")); same(emptyList<String>(), Weather.searches(" , 12"))
    }
    private companion object { const val START = 1_797_872_400L }     // a full hour
}
