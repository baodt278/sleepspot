package vn.local.sleepspot.core

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import vn.local.sleepspot.*

class GaugeTest {
    fun arcRunsFromLeftOverTheTopToTheRight() {
        same(0, Gauge.arc(-1.0, 0.0, 0, 45)); same(45, Gauge.arc(1.0, 0.0, 0, 45)); same(20, Gauge.arc(0.0, -1.0, 0, 40))
        same(0, Gauge.arc(-1.0, 0.5, 0, 45)); same(45, Gauge.arc(1.0, 0.5, 0, 45))
    }
    fun everyMinuteOnTheArcCanBeReached() {
        for (v in 0..45) { val a = PI * (1 - v / 45.0); same(v, Gauge.arc(cos(a), -sin(a), 0, 45)) }
    }
    fun theNearestLineOfARulerCounts() {
        fun at(x: Double) = Gauge.ticks(x, 110.0, 5, 10, 120)
        same(10, at(0.0)); same(15, at(3.0)); same(10, at(2.0)); same(120, at(110.0)); same(120, at(300.0)); same(10, at(-9.0))
    }
    fun barsLightUpToTheFinger() {
        fun at(x: Double) = Gauge.bars(x, 100.0, 5, 10, 100)
        same(70, at(69.0)); same(75, at(71.0)); same(10, at(-20.0)); same(100, at(140.0))
    }
}
