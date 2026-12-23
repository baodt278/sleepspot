package vn.local.sleepspot;

import java.io.*;
import java.lang.reflect.*;
import java.nio.file.*;
import java.util.*;
import vn.local.sleepspot.core.Lang;

/** A very small test runner, so the project needs no downloads. Every public method of the classes below is one test. */
public final class Check {
    private static final Class<?>[] TESTS = {vn.local.sleepspot.core.SleepPlanTest.class, vn.local.sleepspot.core.ReleaseTest.class,
            vn.local.sleepspot.core.SpotifyLinkTest.class, vn.local.sleepspot.core.SumTest.class, vn.local.sleepspot.core.TimeEntryTest.class, vn.local.sleepspot.core.GaugeTest.class, vn.local.sleepspot.core.DealTest.class, vn.local.sleepspot.core.LoadingTest.class, vn.local.sleepspot.core.CallingTest.class, vn.local.sleepspot.core.WifiTryTest.class,
            vn.local.sleepspot.core.LangTest.class, vn.local.sleepspot.core.GreetingTest.class, vn.local.sleepspot.core.WeatherTest.class, vn.local.sleepspot.data.PrefsTest.class};

    public static void main(String[] args) throws Exception {
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));
        int ok = 0, bad = 0;
        for (Class<?> t : TESTS) for (Method m : t.getDeclaredMethods()) {
            if (!Modifier.isPublic(m.getModifiers())) continue;
            speak("vi");
            try { m.invoke(t.getConstructor().newInstance()); ok++; }
            catch (InvocationTargetException e) { bad++; System.out.println("FAIL " + t.getSimpleName() + "." + m.getName() + ": " + e.getCause()); }
        }
        System.out.println(ok + " tests passed, " + bad + " failed");
        if (bad > 0 || ok == 0) System.exit(1);
    }

    /** The real texts of a language. */
    public static void speak(String id) throws IOException { Lang.use(id, texts(id), texts(Lang.BASE)); }
    private static Properties texts(String id) throws IOException {
        try (Reader r = Files.newBufferedReader(Paths.get("assets/lang", id + ".properties"))) { return Lang.read(r); }
    }

    public static void same(Object want, Object got) {
        if (!Objects.equals(want, got)) throw new AssertionError("wanted <" + want + "> but got <" + got + ">");
    }
    public static void yes(boolean b) { same(true, b); }
    public static void no(boolean b) { same(false, b); }
}
