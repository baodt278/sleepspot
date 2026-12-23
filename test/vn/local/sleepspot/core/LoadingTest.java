package vn.local.sleepspot.core;

import static vn.local.sleepspot.Check.*;

import java.util.function.IntUnaryOperator;

public class LoadingTest {
    /** What comes out in two minutes: how often the link was opened again, and how it ended. */
    private static String run(boolean online, IntUnaryOperator state) {
        Loading l = new Loading(3);
        int again = 0;
        for (int s = 1; s <= 120; s++) {
            int d = l.next(state.applyAsInt(s), online);
            if (d == Loading.AGAIN) again++;
            if (d == Loading.DONE) return again + " done " + s;
            if (d == Loading.GIVE_UP) return again + " gave up " + s;
        }
        return again + " never ended";
    }
    public void playsAtOnce() { same("0 done 5", run(true, s -> s < 3 ? 8 : 3)); }
    public void aSlowNetworkIsLeftAlone() { same("0 done 27", run(true, s -> s < 25 ? 6 : 3)); }
    public void loadingForEverEnds() { same("0 gave up 45", run(true, s -> 6)); }
    public void opensTwiceMoreAtMost() { same("2 gave up 15", run(true, s -> 0)); same("2 gave up 15", run(true, s -> 2)); }
    public void theSecondTryCanWork() { same("1 done 10", run(true, s -> s < 8 ? 0 : 3)); }
    public void offlineItOpensOnlyOnce() { same("0 gave up 9", run(false, s -> s < 5 ? 8 : 0)); }
    public void musicKeptOnThePhonePlaysOffline() { same("0 done 4", run(false, s -> s < 2 ? 8 : 3)); }
    public void withoutSpotifyItEndsToo() { same("2 gave up 45", run(true, s -> Loading.ABSENT)); same("0 gave up 45", run(false, s -> Loading.ABSENT)); }
    /** After a reboot. */
    public void aLinkForgottenWhileStartingIsOpenedAgain() { same("1 done 16", run(true, s -> s < 14 ? Loading.ABSENT : 3)); }
    public void changingItsMindAllTheTimeEnds() { yes(run(true, s -> s % 3 == 0 ? 2 : 6).matches("[012] gave up 4\\d")); }
}
