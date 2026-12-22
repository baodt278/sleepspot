package vn.local.sleepspot.core;

import static vn.local.sleepspot.Check.*;

public class GaugeTest {
    public void arcRunsFromLeftOverTheTopToTheRight() {
        same(0, Gauge.arc(-1, 0, 0, 45)); same(45, Gauge.arc(1, 0, 0, 45)); same(20, Gauge.arc(0, -1, 0, 40));
        same(0, Gauge.arc(-1, 0.5, 0, 45)); same(45, Gauge.arc(1, 0.5, 0, 45));
    }
    public void everyMinuteOnTheArcCanBeReached() {
        for (int v = 0; v <= 45; v++) { double a = Math.PI * (1 - v / 45.0); same(v, Gauge.arc(Math.cos(a), -Math.sin(a), 0, 45)); }
    }
    public void theNearestLineOfARulerCounts() {
        same(10, Gauge.ticks(0, 110, 5, 10, 120)); same(15, Gauge.ticks(3, 110, 5, 10, 120)); same(10, Gauge.ticks(2, 110, 5, 10, 120));
        same(120, Gauge.ticks(110, 110, 5, 10, 120)); same(120, Gauge.ticks(300, 110, 5, 10, 120)); same(10, Gauge.ticks(-9, 110, 5, 10, 120));
    }
    public void barsLightUpToTheFinger() {
        same(70, Gauge.bars(69, 100, 5, 10, 100)); same(5 * 15, Gauge.bars(71, 100, 5, 10, 100));
        same(10, Gauge.bars(-20, 100, 5, 10, 100)); same(100, Gauge.bars(140, 100, 5, 10, 100));
    }
}
