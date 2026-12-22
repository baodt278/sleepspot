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
    private static List<Item> all;

    private Languages() {}

    /** Makes Lang speak the saved language. */
    public static void use(Context c) {
        String id = Prefs.LANGUAGE.get(c);
        if (id.equals(Lang.id())) return;
        Properties base = read(c, Lang.BASE);
        Lang.use(id, id.equals(Lang.BASE) ? base : read(c, id), base);
    }

    /** A language that can be chosen, described in its own words. */
    public static final class Item {
        public final String id, name, hello;
        Item(String id, Properties p) { this.id = id; name = p.getProperty("language", id); hello = p.getProperty("hello", name); }
    }

    /** Every language, sorted by name. */
    public static synchronized List<Item> all(Context c) {
        if (all != null) return all;
        List<Item> out = new ArrayList<>();
        try {
            for (String f : c.getAssets().list(DIR)) if (f.endsWith(END)) {
                String id = f.substring(0, f.length() - END.length());
                out.add(new Item(id, read(c, id)));
            }
        } catch (IOException e) { throw new UncheckedIOException(e); }
        out.sort(Comparator.comparing(i -> i.name));
        return all = out;
    }

    /** The phone's own language where there is one. */
    public static String fromPhone(Context c) {
        LocaleList l = c.getResources().getConfiguration().getLocales();
        List<String> wanted = new ArrayList<>();
        for (int i = 0; i < l.size(); i++) wanted.add(l.get(i).toLanguageTag());
        List<String> there = new ArrayList<>();
        for (Item i : all(c)) there.add(i.id);
        return Lang.best(wanted, there);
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
