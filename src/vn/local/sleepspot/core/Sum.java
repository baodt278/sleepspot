package vn.local.sleepspot.core;

import java.util.*;

/** A sum that is easy enough to do half asleep, but not without thinking. */
public final class Sum {
    public final String question;
    public final int answer;
    public final SortedSet<Integer> choices;      // four different numbers, the answer among them

    public Sum(Random r) {
        int a = 3 + r.nextInt(7), b = 3 + r.nextInt(7), c = 2 + r.nextInt(18);
        question = a + " × " + b + " + " + c + " = ?";
        answer = a * b + c;
        TreeSet<Integer> set = new TreeSet<>(Collections.singleton(answer));
        while (set.size() < 4) set.add(Math.max(1, answer + r.nextInt(21) - 10));
        choices = Collections.unmodifiableSortedSet(set);
    }
}
