package vn.local.sleepspot.core;

import java.util.*;

/** The ready-made greetings of the alarm screen. The ids are saved on people's phones and name the texts hello.<id> and hello.<id>_note. */
public final class Greeting {
    /** Saved instead of an id: the user's own words, or a new one every time. */
    public static final String OWN = "", RANDOM = "random";
    /** Shown until something else is chosen. */
    public static final String USUAL = "time";
    private static final String[] IDS = {"time", "morning", "up", "water", "sun", "late", "can", "fine"};
    private static final List<String> MORNING = Arrays.asList("morning", "sun");      // wrong after an afternoon nap

    private Greeting() {}
    public static List<String> all() { return Arrays.asList(IDS); }

    /** Any greeting that suits the hour, but not the one shown last time. */
    public static String random(Random r, int hour, String last) {
        List<String> l = new ArrayList<>(all());
        l.remove(last);
        if (hour < 4 || hour >= 11) l.removeAll(MORNING);
        return l.get(r.nextInt(l.size()));
    }
}
