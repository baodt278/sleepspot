package vn.local.sleepspot;

import java.lang.reflect.*;
import java.util.*;

/** A very small test runner, so the project needs no downloads. Every public method of the classes below is one test. */
public final class Check {
    private static final Class<?>[] TESTS = {vn.local.sleepspot.core.SleepPlanTest.class, vn.local.sleepspot.core.ReleaseTest.class,
            vn.local.sleepspot.core.SpotifyLinkTest.class, vn.local.sleepspot.core.SumTest.class, vn.local.sleepspot.data.PrefsTest.class};

    public static void main(String[] args) throws Exception {
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));
        int ok = 0, bad = 0;
        for (Class<?> t : TESTS) for (Method m : t.getDeclaredMethods()) {
            if (!Modifier.isPublic(m.getModifiers())) continue;
            vn.local.sleepspot.core.Lang.EN = false;
            try { m.invoke(t.getConstructor().newInstance()); ok++; }
            catch (InvocationTargetException e) { bad++; System.out.println("FAIL " + t.getSimpleName() + "." + m.getName() + ": " + e.getCause()); }
        }
        System.out.println(ok + " tests passed, " + bad + " failed");
        if (bad > 0 || ok == 0) System.exit(1);
    }

    public static void same(Object want, Object got) {
        if (!Objects.equals(want, got)) throw new AssertionError("wanted <" + want + "> but got <" + got + ">");
    }
    public static void yes(boolean b) { same(true, b); }
    public static void no(boolean b) { same(false, b); }
}
