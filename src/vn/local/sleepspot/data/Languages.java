package vn.local.sleepspot.data;

import android.content.Context;
import android.os.LocaleList;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import vn.local.sleepspot.core.Lang;

/** The languages in assets/lang. A new file there is a new language, nothing else has to change. */
public final class Languages {
    private static final String DIR = "lang", END = ".properties";
    private static Map<String, String> names;       // id to its own name, "en" to "English"

    private Languages() {}

    /** Makes Lang speak the saved language. */
    public static void use(Context c) {
        String id = Prefs.LANGUAGE.get(c);
        if (id.equals(Lang.id())) return;
        Properties base = read(c, Lang.BASE);
        Lang.use(id, id.equals(Lang.BASE) ? base : read(c, id), base);
    }

    /** Id and own name of every language, sorted by name. */
    public static synchronized Map<String, String> all(Context c) {
        if (names != null) return names;
        Map<String, String> byName = new TreeMap<>(), out = new LinkedHashMap<>();
        try {
            for (String f : c.getAssets().list(DIR)) if (f.endsWith(END)) {
                String id = f.substring(0, f.length() - END.length());
                byName.put(read(c, id).getProperty("language", id), id);
            }
        } catch (IOException e) { throw new UncheckedIOException(e); }
        byName.forEach((name, id) -> out.put(id, name));
        return names = out;
    }

    /** The phone's own language where there is one. */
    public static String fromPhone(Context c) {
        LocaleList l = c.getResources().getConfiguration().getLocales();
        List<String> wanted = new ArrayList<>();
        for (int i = 0; i < l.size(); i++) wanted.add(l.get(i).toLanguageTag());
        return Lang.best(wanted, all(c).keySet());
    }

    /** "Tiếng Anh" for "en" while Vietnamese is spoken. */
    public static String translated(String id) {
        Locale now = Locale.forLanguageTag(Lang.id());
        String s = Locale.forLanguageTag(id).getDisplayName(now);
        return s.isEmpty() ? s : s.substring(0, 1).toUpperCase(now) + s.substring(1);
    }

    /** Empty if the file is not there, as when a language was taken out again: BASE is shown then. */
    private static Properties read(Context c, String id) {
        try (Reader r = new InputStreamReader(c.getAssets().open(DIR + "/" + id + END), StandardCharsets.UTF_8)) { return Lang.read(r); }
        catch (IOException e) { return new Properties(); }
    }
}
