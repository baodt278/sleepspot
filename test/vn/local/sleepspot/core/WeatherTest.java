package vn.local.sleepspot.core;

import static vn.local.sleepspot.Check.*;

import java.util.*;

public class WeatherTest {
    private static final long START = 1_797_872_400;       // a full hour
    private static int[] all(int v) { int[] a = new int[24]; Arrays.fill(a, v); return a; }
    private static int[] with(int v, int hour, int other) { int[] a = all(v); a[hour] = other; return a; }
    private static Weather of(int[] temp, int[] code, int[] wet) { return new Weather(START, temp, code, wet, with(1, 0, 0)); }
    private static long hour(double n) { return Math.round((START + n * 3600) * 1000); }

    public void theHourItIsCounts() {
        Weather w = of(with(20, 3, 27), all(0), all(0));
        same(20, w.at(hour(2.99)).temp); same(27, w.at(hour(3)).temp); same(27, w.at(hour(3.99)).temp); same(20, w.at(hour(4)).temp);
        yes(w.at(hour(0)).night); no(w.at(hour(1)).night);
    }
    public void nothingIsKnownOutsideTheForecast() {
        Weather w = of(all(20), all(0), all(0));
        same(null, w.at(hour(-0.01))); same(null, w.at(hour(24))); yes(w.at(hour(23.9)) != null);
    }
    public void lowAndHighAreOfTheNextTwelveHours() {
        Weather w = of(with(20, 13, 33), all(0), all(0));
        same(20, w.at(hour(1)).high); same(33, w.at(hour(2)).high); same(20, w.at(hour(2)).low); same(20, w.at(hour(14)).high);
    }
    public void adviceNamesWhatMattersMost() {
        same("", of(all(25), all(3), all(49)).at(hour(0)).advice);
        same("umbrella", of(all(25), all(3), with(0, 11, 50)).at(hour(0)).advice);
        same("", of(all(25), all(3), with(0, 12, 50)).at(hour(0)).advice);
        same("storm", of(all(25), with(0, 5, 95), all(90)).at(hour(0)).advice);
        same("cold", of(with(20, 4, 15), all(0), all(0)).at(hour(0)).advice);
        same("hot", of(with(30, 4, 35), all(0), all(0)).at(hour(0)).advice);
        same("umbrella", of(all(10), all(61), all(80)).at(hour(0)).advice);
    }
    public void everyOfficialCodeHasItsSky() {
        String[][] want = {{"clear", "0 1"}, {"partly", "2"}, {"cloudy", "3"}, {"fog", "45 48"}, {"drizzle", "51 53 55 56 57"}, {"rain", "61 63 65 66 67 80 81 82"}, {"snow", "71 73 75 77 85 86"}, {"storm", "95 96 99"}};
        for (String[] x : want) for (String c : x[1].split(" ")) same(x[0], Weather.sky(Integer.parseInt(c)));
    }
    public void sceneFollowsTheSkyAndTheNight() {
        same("sun", Weather.scene("clear", false)); same("stars", Weather.scene("clear", true)); same("clouds", Weather.scene("partly", false));
        same("rain", Weather.scene("drizzle", true)); same("storm", Weather.scene("storm", false)); same("mist", Weather.scene("fog", false));
    }
    public void whatIsSavedComesBack() {
        Weather w = of(with(-3, 5, 12), with(3, 5, 61), with(0, 5, 70));
        String s = w.save();
        same(s, Weather.read(s).save()); same(12, Weather.read(s).at(hour(5)).temp); same(-3, Weather.read(s).at(hour(5)).low);
    }
    public void damagedDataIsNoWeather() {
        for (String s : new String[]{"", "x", "1|2|3", "1|1,2|1|1|1", "a|1|1|1|1", "1|1|1|1|", "1||||"}) same(null, Weather.read(s));
    }
    public void placesAreRounded() { same("21.03,105.85", Weather.near(21.0278, 105.8542)); same("-0.13,51.51", Weather.near(-0.1278, 51.5074)); }
    public void anAddressLosesItsFrontUntilAPlaceIsLeft() {
        same(Arrays.asList("12 Trần Duy Hưng, Cầu Giấy, Hà Nội", "Cầu Giấy, Hà Nội", "Hà Nội"), Weather.searches(" 12 Trần Duy Hưng, Cầu Giấy,  Hà Nội "));
        same(Arrays.asList("Quận Tân Bình", "Tân Bình"), Weather.searches("Quận Tân Bình"));
        same(Arrays.asList("TP.Vinh", "Vinh"), Weather.searches("TP.Vinh"));
        same(Arrays.asList("Quận 1, TP. Hồ Chí Minh", "1, TP. Hồ Chí Minh", "TP. Hồ Chí Minh", "Hồ Chí Minh"), Weather.searches("Quận 1, TP. Hồ Chí Minh"));
        same(Arrays.asList("Phú Quốc"), Weather.searches("Phú Quốc")); same(Collections.emptyList(), Weather.searches(" , 12"));
    }
}
