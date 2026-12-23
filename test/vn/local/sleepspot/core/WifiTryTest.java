package vn.local.sleepspot.core;

import static vn.local.sleepspot.Check.*;

public class WifiTryTest {
    public void comesOnByItself() { same(WifiTry.ALONE, WifiTry.read(true, 20, false, true, true)); }
    public void aQuestionHoldsUpTheAnswer() { same(WifiTry.ASKS, WifiTry.read(true, 4000, false, true, true)); }
    public void aQuestionNobodyAnswers() { same(WifiTry.ASKS, WifiTry.read(true, 20, true, false, false)); }
    public void aQuestionAnsweredQuickly() { same(WifiTry.ASKS, WifiTry.read(true, 20, true, false, true)); }
    public void hyperOsIsExpectedToAsk() {
        yes(WifiTry.likelyAsks("Xiaomi", 34)); yes(WifiTry.likelyAsks("Xiaomi", 35));
        no(WifiTry.likelyAsks("Xiaomi", 33)); no(WifiTry.likelyAsks("blackshark", 29)); no(WifiTry.likelyAsks("Google", 34));
    }
    public void refused() { same(WifiTry.ASKS, WifiTry.read(false, 20, false, false, false)); }
    public void aSlowPhoneIsNotBlamed() { same(WifiTry.UNCLEAR, WifiTry.read(true, 20, false, false, true)); }
}
