package vn.local.sleepspot.core;

import static vn.local.sleepspot.Check.*;

import java.util.*;

public class GreetingTest {
    private static Set<String> seen(int hour, String last) {
        Set<String> s = new TreeSet<>();
        Random r = new Random(1);
        for (int i = 0; i < 500; i++) s.add(Greeting.random(r, hour, last));
        return s;
    }
    public void everyGreetingTurnsUpInTheMorning() { same(new TreeSet<>(Greeting.all()), seen(6, "")); }
    public void neverTheSameTwiceInARow() { for (String id : Greeting.all()) no(seen(6, id).contains(id)); }
    public void noGoodMorningAfterANap() {
        for (int h : new int[]{0, 3, 11, 14, 23}) { no(seen(h, "").contains("morning")); no(seen(h, "").contains("sun")); }
        yes(seen(4, "").contains("morning")); yes(seen(10, "").contains("sun"));
    }
}
