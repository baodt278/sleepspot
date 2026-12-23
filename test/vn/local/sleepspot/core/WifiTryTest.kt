package vn.local.sleepspot.core

import vn.local.sleepspot.*

class WifiTryTest {
    fun comesOnByItself() = same(WifiTry.ALONE, WifiTry.read(true, 20, false, true, true))
    fun aQuestionHoldsUpTheAnswer() = same(WifiTry.ASKS, WifiTry.read(true, 4000, false, true, true))
    fun aQuestionNobodyAnswers() = same(WifiTry.ASKS, WifiTry.read(true, 20, true, false, false))
    fun aQuestionAnsweredQuickly() = same(WifiTry.ASKS, WifiTry.read(true, 20, true, false, true))
    fun hyperOsIsExpectedToAsk() {
        yes(WifiTry.likelyAsks("Xiaomi", 34)); yes(WifiTry.likelyAsks("Xiaomi", 35))
        no(WifiTry.likelyAsks("Xiaomi", 33)); no(WifiTry.likelyAsks("blackshark", 29)); no(WifiTry.likelyAsks("Google", 34))
    }
    fun refused() = same(WifiTry.ASKS, WifiTry.read(false, 20, false, false, false))
    fun aSlowPhoneIsNotBlamed() = same(WifiTry.UNCLEAR, WifiTry.read(true, 20, false, false, true))
}
