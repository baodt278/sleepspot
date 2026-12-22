package vn.local.sleepspot.core;

import java.util.*;

/** Hands out one of n pictures to each thing in a list, so that the same one never comes twice close together. */
public final class Deal {
    private Deal() {}

    /** Goes by the names, so everything keeps its picture. From the end, because new things are put in front. */
    public static int[] byName(List<String> names, int n) {
        int[] wish = new int[names.size()];
        for (int i = 0; i < wish.length; i++) wish[i] = Math.floorMod(names.get(i).hashCode() * 31 >> 3, n);
        return deal(wish, n);
    }
    public static int[] shuffled(int count, int n, Random r) {
        int[] wish = new int[count];
        for (int i = 0; i < count; i++) wish[i] = r.nextInt(n);
        return deal(wish, n);
    }
    /** Another one than now. */
    public static int other(int now, int n, Random r) { return (now + 1 + r.nextInt(n - 1)) % n; }

    private static int[] deal(int[] wish, int n) {
        int[] out = new int[wish.length];
        Deque<Integer> near = new ArrayDeque<>();
        for (int i = wish.length - 1; i >= 0; i--) {
            int k = wish[i];
            while (near.contains(k)) k = (k + 1) % n;
            out[i] = k;
            near.add(k);
            if (near.size() > n * 3 / 4 - 1) near.remove();
        }
        return out;
    }
}
