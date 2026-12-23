package vn.local.sleepspot.core

import java.util.Calendar
import java.util.GregorianCalendar
import vn.local.sleepspot.*
import vn.local.sleepspot.core.SleepPlan.MIN

class SleepPlanTest {
    private fun at(day: Int, h: Int, m: Int) = GregorianCalendar(2026, Calendar.DECEMBER, day, h, m, 0).timeInMillis
    private fun times(l: List<SleepPlan.Choice>) = l.joinToString(" ") { "${it.minutes}=${SleepPlan.clock(it.at)}" }

    fun wakeTimesAreNapsThenWholeCyclesAfterFallingAsleep() =
        same("15=22:30 30=22:45 90=23:45 180=01:15 270=02:45 360=04:15 450=05:45 540=07:15", times(SleepPlan.wakeTimes(at(22, 22, 0), 15)))
    fun wakeTimesDropTheSeconds() = same(0L, SleepPlan.wakeTimes(at(22, 22, 0) + 42_123, 14)[0].at % MIN)
    fun bedtimesCountBackFromTheWakeUpTime() =
        same("15=06:30 30=06:15 90=05:15 180=03:45 270=02:15 360=00:45 450=23:15 540=21:45", times(SleepPlan.bedtimes(at(23, 7, 0), 15, at(22, 20, 0))))
    fun bedtimesAlreadyGoneAreLeftOut() {
        same("15=06:30 30=06:15 90=05:15", times(SleepPlan.bedtimes(at(23, 7, 0), 15, at(23, 4, 0))))
        same("", times(SleepPlan.bedtimes(at(23, 7, 0), 15, at(23, 6, 50))))
    }
    fun aBedtimeRightNowStillCounts() = same("15=06:30", times(SleepPlan.bedtimes(at(23, 7, 0), 15, at(23, 6, 30) + 59_000)))
    fun labelsForNapsAndLongNights() {
        val l = SleepPlan.wakeTimes(at(22, 22, 0), 0)
        yes(l[1].nap()); no(l[2].nap())
        no(l[5].recommended()); yes(l[6].recommended()); yes(l[7].recommended())
    }
    fun nextIsTodayOrTomorrow() {
        same(at(22, 23, 0), SleepPlan.next(23, 0, at(22, 22, 0)))
        same(at(23, 6, 30), SleepPlan.next(6, 30, at(22, 22, 0)))
    }
    fun nextIsNeverThisVeryMoment() {
        same(at(23, 22, 0), SleepPlan.next(22, 0, at(22, 22, 0)))
        same(at(23, 22, 0), SleepPlan.next(22, 0, at(22, 22, 0) + 30_000))
    }
    fun lengthsInWords() {
        same("Chợp mắt 15 phút", SleepPlan.length(15))
        same("1 giờ 30 phút · 1 chu kỳ", SleepPlan.length(90))
        same("9 giờ · 6 chu kỳ", SleepPlan.length(540))
        speak("en")
        same("30-minute nap", SleepPlan.length(30))
        same("1 cycle · 1 h 30 min", SleepPlan.length(90))
        same("2 cycles · 3 h", SleepPlan.length(180))
    }
    fun sleepIsCountedWithoutFallingAsleep() {
        same(450, SleepPlan.asleep(at(22, 22, 0), 15, at(23, 5, 45)))
        same(0, SleepPlan.asleep(at(22, 22, 0), 15, at(22, 22, 10)))
    }
    fun everySuggestionIsWholeCyclesOrANap() {
        val bed = at(22, 22, 0) + 42_000
        for (c in SleepPlan.wakeTimes(bed, 15))
            yes(SleepPlan.verdict(SleepPlan.asleep(bed, 15, c.at)).startsWith(if (c.nap()) "Chợp mắt" else "Ngủ tròn ${c.minutes / 90} chu kỳ"))
    }
    fun verdicts() {
        same("Chưa kịp ngủ", SleepPlan.verdict(0))
        same("Chợp mắt 79 phút", SleepPlan.verdict(79))
        same("Ngủ tròn 1 chu kỳ", SleepPlan.verdict(80))
        same("Ngủ tròn 5 chu kỳ", SleepPlan.verdict(460))
        same("Dậy giữa chu kỳ thứ 6", SleepPlan.verdict(461))
        same("Dậy giữa chu kỳ thứ 5", SleepPlan.verdict(439))
    }
    fun todayOrTomorrow() {
        same("Hôm nay", SleepPlan.day(at(22, 23, 59), at(22, 20, 0)))
        same("Ngày mai", SleepPlan.day(at(23, 0, 0), at(22, 23, 59)))
        same("Ngày mai", SleepPlan.day(GregorianCalendar(2027, Calendar.JANUARY, 1, 6, 0).timeInMillis, at(31, 23, 0)))
    }
    fun timeLeftIsRounded() {
        same("chưa đầy 1 phút", SleepPlan.left(29_000, 0))
        same("1 phút", SleepPlan.left(31_000, 0))
        same("1 giờ", SleepPlan.left(60 * MIN - 10_000, 0))
        same("7 giờ 44 phút", SleepPlan.left(464 * MIN, 0))
        same("chưa đầy 1 phút", SleepPlan.left(0, 5 * MIN))
    }
}
