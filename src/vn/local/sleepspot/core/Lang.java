package vn.local.sleepspot.core;

/** The language of everything the user reads. Set from the saved choice, see Prefs.language(). */
public final class Lang {
    public static boolean EN;

    private Lang() {}
    public static String tr(String vi, String en) { return EN ? en : vi; }
}
