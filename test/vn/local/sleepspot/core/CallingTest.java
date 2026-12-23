package vn.local.sleepspot.core;

import static vn.local.sleepspot.Check.*;

import java.util.function.IntPredicate;

public class CallingTest {
    /** The seconds at which the link is opened. */
    private static String run(int until, IntPredicate screen, IntPredicate there) {
        Calling c = new Calling();
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < until; i++) if (c.next(i, screen.test(i), there.test(i))) s.append(i).append(' ');
        return s.toString().trim();
    }
    public void opensOnceWhenSpotifyAnswers() { same("1", run(120, s -> s == 1, s -> s > 3)); }
    public void aSilentSpotifyIsCalledAgain() { same("1 11 21 31", run(60, s -> true, s -> false)); }
    public void itStopsInTheEnd() { same("1 11 21 31 61 91 121 151", run(1200, s -> true, s -> false)); }
    public void waitsForTheAlarmScreen() { same("3", run(60, s -> s == 3, s -> s > 5)); }
    public void withoutTheScreenItTriesAnyway() { same("4 14", run(20, s -> false, s -> false)); }
    /** The phone refused the first one; the user taps the notification and the alarm screen opens. */
    public void opensAsSoonAsTheScreenIsThere() { same("4 9 19", run(20, s -> s >= 9, s -> false)); same("4 9", run(20, s -> s >= 9, s -> true)); }
    public void anotherLinkStartsTheWaitAnew() {
        Calling c = new Calling();
        yes(c.next(1, true, false)); c.opened(8, true);
        no(c.next(11, true, false)); yes(c.next(18, true, false));
    }
}
