package vn.local.sleepspot.core

import java.util.Locale

/**
 * A forecast hour by hour, small enough to keep, so that the alarm knows the weather even without internet.
 *
 * start: seconds since 1970, a full hour. temp in °C, code from the WMO, wet: chance of rain in %, day: 1 while the sun is up.
 */
class Weather(private val start: Long, private val temp: IntArray, private val code: IntArray, private val wet: IntArray, private val day: IntArray) {

    /** One hour, and what the hours after it bring. advice "" = nothing special. */
    class Now internal constructor(val temp: Int, val low: Int, val high: Int,
                                   val sky: String, val advice: String, val night: Boolean)

    /** Null when the forecast does not reach that far. */
    fun at(millis: Long): Now? {
        val n = Math.floorDiv(millis / 1000 - start, HOUR)
        if (n < 0 || n >= temp.size) return null
        val i = n.toInt()
        val next = i until minOf(temp.size, i + AHEAD)
        val low = next.minOf { temp[it] }
        val high = next.maxOf { temp[it] }
        val advice = when {
            next.any { sky(code[it]) == "storm" } -> "storm"
            next.any { wet[it] >= 50 } -> "umbrella"
            low <= 15 -> "cold"
            high >= 35 -> "hot"
            else -> ""
        }
        return Now(temp[i], low, high, sky(code[i]), advice, day[i] == 0)
    }

    fun save(): String = "$start|" + listOf(temp, code, wet, day).joinToString("|") { it.joinToString(",") }

    companion object {
        /** The skies there are; they name the texts sky.<id>. */
        @Suppress("unused") private val SKIES = listOf("clear", "partly", "cloudy", "fog", "drizzle", "rain", "snow", "storm")
        /** What to think of before going out; they name the texts advice.<id>. */
        @Suppress("unused") private val ADVICE = listOf("storm", "umbrella", "cold", "hot")
        private const val HOUR = 3600L
        private const val AHEAD = 12

        /** From the numbers of the World Meteorological Organization. */
        fun sky(code: Int): String = when {
            code <= 1 -> "clear"
            code == 2 -> "partly"
            code <= 3 -> "cloudy"
            code <= 48 -> "fog"
            code <= 57 -> "drizzle"
            code <= 67 || code in 80..82 -> "rain"
            code <= 77 || code == 85 || code == 86 -> "snow"
            else -> "storm"
        }

        /** The moving picture that goes with a sky, see ui/widget/Motion. */
        fun scene(sky: String, night: Boolean): String = when (sky) {
            "clear" -> if (night) "stars" else "sun"
            "partly" -> if (night) "stars" else "clouds"
            "cloudy" -> "clouds"
            "fog" -> "mist"
            "snow", "storm" -> sky
            else -> "rain"
        }

        /** Null for "" or anything that save() did not write. */
        fun read(s: String): Weather? {
            val p = s.split('|')
            if (p.size != 5) return null
            val v = p.drop(1).map { list -> list.split(',').map { it.toIntOrNull() ?: return null }.toIntArray() }
            if (v.any { it.size != v[0].size }) return null
            return Weather(p[0].toLongOrNull() ?: return null, v[0], v[1], v[2], v[3])
        }

        /** About a kilometre exact: enough for the weather, and nobody learns the house. */
        fun near(lat: Double, lon: Double): String = String.format(Locale.US, "%.2f,%.2f", lat, lon)

        /** Words in front of a place's name; a pattern to look for, not to show. */
        private val KIND = Regex("(?iu)^(quận|huyện|phường|xã|thị xã|thị trấn|thành phố|tỉnh|tp\\.?|q\\.|p\\.)\\s*(?=\\S)")

        /**
         * What to look for, best first. Only places can be found, not streets, so an address loses its front part by part:
         * "12 Trần Duy Hưng, Cầu Giấy, Hà Nội", "Cầu Giấy, Hà Nội", "Hà Nội". "Quận Tân Bình" is also tried as "Tân Bình".
         */
        fun searches(typed: String): List<String> {
            val out = LinkedHashSet<String>()
            var rest = typed.trim().replace(Regex("\\s+"), " ")
            while (rest.isNotEmpty()) {
                for (s in listOf(rest, rest.replaceFirst(KIND, ""))) if (s.count(Char::isLetter) >= 2) out.add(s)
                rest = rest.substringAfter(',', "").trim()
            }
            return out.toList()
        }
    }
}
