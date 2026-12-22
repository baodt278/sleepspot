package vn.local.sleepspot.core;

import java.util.*;

/** A forecast hour by hour, small enough to keep, so that the alarm knows the weather even without internet. */
public final class Weather {
    /** The skies there are; they name the texts sky.<id>. */
    private static final String[] SKIES = {"clear", "partly", "cloudy", "fog", "drizzle", "rain", "snow", "storm"};
    /** What to think of before going out; they name the texts advice.<id>. */
    private static final String[] ADVICE = {"storm", "umbrella", "cold", "hot"};
    private static final int HOUR = 3600, AHEAD = 12;

    private final long start;                       // seconds since 1970, a full hour
    private final int[] temp, code, wet, day;       // °C, WMO code, chance of rain in %, 1 while the sun is up

    public Weather(long start, int[] temp, int[] code, int[] wet, int[] day) { this.start = start; this.temp = temp; this.code = code; this.wet = wet; this.day = day; }

    /** One hour, and what the hours after it bring. */
    public static final class Now {
        public final int temp, low, high;
        public final String sky, advice;            // advice "" = nothing special
        public final boolean night;
        Now(int temp, int low, int high, String sky, String advice, boolean night) { this.temp = temp; this.low = low; this.high = high; this.sky = sky; this.advice = advice; this.night = night; }
    }

    /** Null when the forecast does not reach that far. */
    public Now at(long millis) {
        long n = Math.floorDiv(millis / 1000 - start, (long) HOUR);
        if (n < 0 || n >= temp.length) return null;
        int i = (int) n, low = temp[i], high = temp[i], rain = 0;
        boolean storm = false;
        for (int k = i; k < Math.min(temp.length, i + AHEAD); k++) {
            low = Math.min(low, temp[k]); high = Math.max(high, temp[k]); rain = Math.max(rain, wet[k]);
            storm |= sky(code[k]).equals("storm");
        }
        String advice = storm ? "storm" : rain >= 50 ? "umbrella" : low <= 15 ? "cold" : high >= 35 ? "hot" : "";
        return new Now(temp[i], low, high, sky(code[i]), advice, day[i] == 0);
    }

    /** From the numbers of the World Meteorological Organization. */
    public static String sky(int code) {
        return code <= 1 ? "clear" : code == 2 ? "partly" : code <= 3 ? "cloudy" : code <= 48 ? "fog" : code <= 57 ? "drizzle"
                : code <= 67 || code >= 80 && code <= 82 ? "rain" : code <= 77 || code == 85 || code == 86 ? "snow" : "storm";
    }

    /** The moving picture that goes with a sky, see ui/widget/Motion. */
    public static String scene(String sky, boolean night) {
        switch (sky) {
            case "clear": return night ? "stars" : "sun";
            case "partly": return night ? "stars" : "clouds";
            case "cloudy": return "clouds";
            case "fog": return "mist";
            case "snow": case "storm": return sky;
            default: return "rain";
        }
    }

    public String save() { return start + "|" + join(temp) + "|" + join(code) + "|" + join(wet) + "|" + join(day); }
    /** Null for "" or anything that save() did not write. */
    public static Weather read(String s) {
        try {
            String[] p = s.split("\\|");
            if (p.length != 5) return null;
            int[][] v = new int[4][];
            for (int i = 0; i < 4; i++) v[i] = Arrays.stream(p[i + 1].split(",")).mapToInt(Integer::parseInt).toArray();
            for (int[] x : v) if (x.length != v[0].length) return null;
            return new Weather(Long.parseLong(p[0]), v[0], v[1], v[2], v[3]);
        } catch (NumberFormatException e) { return null; }
    }
    private static String join(int[] a) {
        StringJoiner s = new StringJoiner(",");
        for (int x : a) s.add("" + x);
        return s.toString();
    }

    /** About a kilometre exact: enough for the weather, and nobody learns the house. */
    public static String near(double lat, double lon) { return String.format(Locale.US, "%.2f,%.2f", lat, lon); }

    /**
     * What to look for, best first. Only places can be found, not streets, so an address loses its front part by part:
     * "12 Trần Duy Hưng, Cầu Giấy, Hà Nội", "Cầu Giấy, Hà Nội", "Hà Nội". "Quận Tân Bình" is also tried as "Tân Bình".
     */
    public static List<String> searches(String typed) {
        Set<String> out = new LinkedHashSet<>();
        for (String rest = typed.trim().replaceAll("\\s+", " "); !rest.isEmpty(); ) {
            String plain = rest.replaceFirst("(?iu)^(quận|huyện|phường|xã|thị xã|thị trấn|thành phố|tỉnh|tp\\.?|q\\.|p\\.)\\s*(?=\\S)", "");
            for (String s : new String[]{rest, plain}) if (s.replaceAll("[^\\p{L}]", "").length() >= 2) out.add(s);
            int i = rest.indexOf(',');
            rest = i < 0 ? "" : rest.substring(i + 1).trim();
        }
        return new ArrayList<>(out);
    }
}
