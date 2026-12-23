package vn.local.sleepspot.core

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/** When to wake up or go to bed, in whole 90-minute cycles. All moments are milliseconds, as in System.currentTimeMillis(). */
object SleepPlan {
    const val MIN = 60_000L
    const val CYCLE = 90
    /** Sleep lengths offered, in minutes, shortest first. */
    private fun lengths() = Defaults.numbers("sleep.lengths")

    /** One suggestion: sleep this many minutes, and the moment to wake up (or go to bed). */
    class Choice internal constructor(val minutes: Int, val at: Long) {
        fun nap(): Boolean = minutes < CYCLE
        fun recommended(): Boolean = minutes >= 5 * CYCLE
    }

    /** Wake-up times for someone who goes to bed at this moment and needs so many minutes to fall asleep. */
    fun wakeTimes(bed: Long, fallAsleep: Int): List<Choice> =
        lengths().map { Choice(it, (bed + (fallAsleep + it) * MIN) / MIN * MIN) }

    /** Bedtimes for a fixed wake-up time. The ones already gone are left out. */
    fun bedtimes(wake: Long, fallAsleep: Int, now: Long): List<Choice> =
        lengths().map { Choice(it, wake - (fallAsleep + it) * MIN) }.filter { it.at >= now - MIN }

    /** The next moment after now when the clock shows h:m. */
    fun next(h: Int, m: Int, now: Long): Long {
        val k = calendar(now)
        k.set(Calendar.HOUR_OF_DAY, h); k.set(Calendar.MINUTE, m)
        k.set(Calendar.SECOND, 0); k.set(Calendar.MILLISECOND, 0)
        if (k.timeInMillis <= now) k.add(Calendar.DATE, 1)
        return k.timeInMillis
    }
    private fun calendar(at: Long): Calendar = Calendar.getInstance().apply { timeInMillis = at }

    /** "06:30" */
    fun clock(at: Long): String = SimpleDateFormat("HH:mm", Locale.US).format(Date(at))

    /** "Chợp mắt 15 phút", "5 chu kỳ · 7 giờ 30 phút" */
    fun length(min: Int): String = if (min < CYCLE) tr("plan.nap", min) else tr("plan.cycles", min / CYCLE, span(min.toLong()))

    /** "45 phút", "7 giờ", "7 giờ 30 phút" */
    fun span(min: Long): String {
        val h = min / 60
        val m = min % 60
        return if (h == 0L) tr("plan.minutes", m) else if (m == 0L) tr("plan.hours", h) else tr("plan.hours_minutes", h, m)
    }

    /** Minutes of real sleep between going to bed and the alarm. */
    fun asleep(bed: Long, fallAsleep: Int, alarm: Long): Int = max(0, (alarm - bed + MIN / 2) / MIN - fallAsleep).toInt()

    /** What that much sleep means: a nap, whole cycles (give or take 10 minutes), or waking up inside one. */
    fun verdict(asleep: Int): String {
        if (asleep <= 0) return tr("plan.no_sleep")
        if (asleep < CYCLE - 10) return tr("plan.nap", asleep)
        val whole = (asleep / CYCLE.toFloat()).roundToInt()
        if (abs(asleep - whole * CYCLE) <= 10) return tr("plan.full_cycles", whole)
        return tr("plan.inside_cycle", asleep / CYCLE + 1)
    }

    /** "Hôm nay", "Ngày mai" */
    fun day(at: Long, now: Long): String =
        if (calendar(at).get(Calendar.DAY_OF_YEAR) == calendar(now).get(Calendar.DAY_OF_YEAR)) tr("plan.today") else tr("plan.tomorrow")

    /** Time from now until then, rounded to the nearest minute. */
    fun left(at: Long, now: Long): String {
        val m = max(0, at - now + MIN / 2) / MIN
        return if (m < 1) tr("plan.less_than_a_minute") else span(m)
    }
}
