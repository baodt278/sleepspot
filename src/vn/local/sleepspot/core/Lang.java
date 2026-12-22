package vn.local.sleepspot.core;

import java.io.*;
import java.util.*;

/** Everything the user reads, by key. Each language is one file, assets/lang/<id>.properties; data/Languages loads it. */
public final class Lang {
    /** Written first and always complete; a text that another language does not have yet is shown in this one. */
    public static final String BASE = "en";
    private static String id = "";
    private static Properties words = new Properties(), base = new Properties();

    private Lang() {}

    /** The language now spoken, "" before the first one is loaded. */
    public static String id() { return id; }
    public static void use(String id, Properties words, Properties base) { Lang.id = id; Lang.words = words; Lang.base = base; }

    public static Properties read(Reader r) throws IOException {
        Properties p = new Properties();
        p.load(r);
        return p;
    }

    /** The text for a key, with {0}, {1}… replaced. If the first one is the number 1, "key.one" is used where a language has it. */
    public static String tr(String key, Object... args) {
        boolean one = args.length > 0 && args[0] instanceof Number && ((Number) args[0]).longValue() == 1;
        Properties p = words.containsKey(key) ? words : base;
        String s = one ? p.getProperty(key + ".one", p.getProperty(key, key)) : p.getProperty(key, key);
        if (args.length == 0) return s;
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {          // in one pass, so a {0} inside a playlist's name stays as it is
            int n = i + 2 < s.length() && s.charAt(i) == '{' && s.charAt(i + 2) == '}' ? s.charAt(i + 1) - '0' : -1;
            if (n >= 0 && n < args.length) { out.append(args[n]); i += 2; } else out.append(s.charAt(i));
        }
        return out.toString();
    }

    /** The first language the phone asks for that is there, else BASE. "pt-BR" also matches "pt". */
    public static String best(List<String> wanted, Collection<String> there) {
        for (String w : wanted) {
            if (there.contains(w)) return w;
            for (String t : there) if (t.split("-")[0].equals(w.split("-")[0])) return t;
        }
        return BASE;
    }
}
