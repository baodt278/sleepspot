package vn.local.sleepspot.data;

import static vn.local.sleepspot.Check.*;

import android.content.SharedPreferences;
import java.lang.reflect.*;
import java.util.*;

public class PrefsTest {
    /**
     * What is on people's phones. A line here may be added, never changed: a renamed key loses that setting on update,
     * and a changed default changes the app for everyone who never touched it.
     */
    private static final String SAVED = "at=0 autoUpdate=true backupName= backupOwn=false cardMotion= clicks=true clock=0 fall=14 fallback=30 helloLast= lang=vi loadAt=0 loadState=0 loadUri= missed=0 pattern=1 picker=0 "
            + "place= placeGps=false placeLooked=0 placeName= placePage=false preload=true press=0 quietFrom=-1 raise=true ringBack=0 ringClock=-1 ringHello= ringMotion= ringNote= "
            + "ringPattern=0 ringSize=125 ringSong=true ringText= snooze=10 sound=gear src= stop=0 theme=night updAt=0 updName= updNotes= vol=70 weather=false "
            + "weatherAt=0 weatherData= welcome=false wh=7 wifi=false wifiAsks=false wm=0";

    private static List<Prefs.Key<?>> all() throws IllegalAccessException {
        List<Prefs.Key<?>> l = new ArrayList<>();
        for (Field f : Prefs.class.getDeclaredFields()) if (f.getType() == Prefs.Key.class) l.add((Prefs.Key<?>) f.get(null));
        return l;
    }

    public void namesAndDefaultsStayAsTheyAreOnPhones() throws Exception {
        TreeSet<String> now = new TreeSet<>();
        for (Prefs.Key<?> k : all()) now.add(k.name + "=" + k.normal);
        same(SAVED, String.join(" ", now));
    }
    public void namesAreUnique() throws Exception {
        Set<String> seen = new HashSet<>();
        for (Prefs.Key<?> k : all()) yes(seen.add(k.name));
    }
    public void emptyStorageGivesTheDefaults() throws Exception {
        SharedPreferences p = new Memory().prefs;
        for (Prefs.Key<?> k : all()) same(k.normal, k.get(p));
    }
    public void whatIsPutComesBack() {
        Memory m = new Memory();
        Prefs.VOLUME.put(m.editor, 45); Prefs.WIFI.put(m.editor, true); Prefs.AT.put(m.editor, 1_800_000_000_000L); Prefs.LANGUAGE.put(m.editor, "en");
        same(45, Prefs.VOLUME.get(m.prefs)); same(true, Prefs.WIFI.get(m.prefs)); same(1_800_000_000_000L, Prefs.AT.get(m.prefs)); same("en", Prefs.LANGUAGE.get(m.prefs));
    }
    public void foldedCardsHaveTheirOwnKeys() {
        same("open_volume", Prefs.open("volume", false).name);
        same("p_abc", Prefs.oldSwitch("abc", true).name);
    }

    /** SharedPreferences in memory. */
    private static final class Memory {
        final Map<String, Object> map = new HashMap<>();
        final SharedPreferences prefs = fake(SharedPreferences.class);
        final SharedPreferences.Editor editor = fake(SharedPreferences.Editor.class);

        private <T> T fake(Class<T> type) {
            return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (self, m, a) -> {
                if (m.getName().startsWith("put")) { map.put((String) a[0], a[1]); return self; }
                if (m.getName().startsWith("get")) return map.getOrDefault((String) a[0], a[1]);
                throw new UnsupportedOperationException(m.getName());
            }));
        }
    }
}
