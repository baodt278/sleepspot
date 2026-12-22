package vn.local.sleepspot;

import android.content.Context;
import java.util.*;
import org.json.*;

/** A named, ordered list of small records kept as JSON in the preferences. Records are found by "id". */
final class Store {
    static List<JSONObject> load(Context c, String key) {
        List<JSONObject> out = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(Alarms.prefs(c).getString(key, "[]"));
            for (int i = 0; i < a.length(); i++) out.add(a.getJSONObject(i));
        } catch (JSONException broken) { android.util.Log.w(AlarmService.TAG, "bad " + key, broken); }
        return out;
    }

    static boolean exists(Context c, String key) { return Alarms.prefs(c).contains(key); }
    static void save(Context c, String key, List<JSONObject> list) {
        Alarms.prefs(c).edit().putString(key, new JSONArray(list).toString()).apply();
    }

    static JSONObject item(Object... kv) {
        JSONObject o = new JSONObject();
        for (int i = 0; i < kv.length; i += 2) put(o, (String) kv[i], kv[i + 1]);
        return o;
    }
    static void put(JSONObject o, String k, Object v) {
        try { o.put(k, v); } catch (JSONException e) { throw new IllegalArgumentException(e); }
    }

    static JSONObject find(List<JSONObject> list, String id) {
        for (JSONObject o : list) if (id.equals(o.optString("id"))) return o;
        return null;
    }
    static void set(Context c, String key, String id, Object... kv) {
        List<JSONObject> l = load(c, key);
        JSONObject o = find(l, id);
        if (o == null) return;            // deleted meanwhile
        for (int i = 0; i < kv.length; i += 2) put(o, (String) kv[i], kv[i + 1]);
        save(c, key, l);
    }
    static void remove(Context c, String key, String id) {
        List<JSONObject> l = load(c, key);
        l.removeIf(o -> id.equals(o.optString("id")));
        save(c, key, l);
    }
}
