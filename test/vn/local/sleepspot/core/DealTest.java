package vn.local.sleepspot.core;

import static vn.local.sleepspot.Check.*;

import java.util.*;

public class DealTest {
    private static List<String> names(int from, int to) {
        List<String> l = new ArrayList<>();
        for (int i = from; i < to; i++) l.add("spotify:playlist:" + i * 7919);
        return l;
    }
    private static void apart(int[] d) {
        for (int i = 0; i + 12 <= d.length; i++) {
            Set<Integer> seen = new HashSet<>();
            for (int k = i; k < i + 12; k++) { seen.add(d[k]); same(true, d[k] >= 0 && d[k] < 16); }
            same(12, seen.size());
        }
    }
    public void twelveInARowAreAllDifferent() {
        for (int seed = 0; seed < 50; seed++) apart(Deal.shuffled(60, 16, new Random(seed)));
        apart(Deal.byName(names(0, 60), 16));
    }
    public void aNewOneInFrontChangesNoneOfTheOthers() {
        int[] before = Deal.byName(names(1, 20), 16), after = Deal.byName(names(0, 20), 16);
        for (int i = 0; i < before.length; i++) same(before[i], after[i + 1]);
    }
    public void anotherOneIsNeverTheSame() {
        Random r = new Random(1);
        for (int i = 0; i < 200; i++) { int k = Deal.other(i % 16, 16, r); same(true, k != i % 16 && k >= 0 && k < 16); }
    }
}
