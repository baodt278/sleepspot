package vn.local.sleepspot.core

/** What one try at turning Wi-Fi on says about the phone. Xiaomi's HyperOS wants a tap every time, useless while asleep. */
object WifiTry {
    const val ALONE = 0
    const val ASKS = 1
    const val UNCLEAR = 2
    private const val QUICK = 1000

    /** Before the first try: whether to count on a question. Finding out at night would leave it on top of the alarm, and it never closes by itself. */
    fun likelyAsks(maker: String, sdk: Int): Boolean = maker.equals("xiaomi", ignoreCase = true) && sdk >= 34

    /**
     * took: how long Android needed to answer, a question may hold it up. covered: something came over the app within a
     * second. soon, later: Wi-Fi was coming on after a second, and after four.
     */
    fun read(accepted: Boolean, took: Long, covered: Boolean, soon: Boolean, later: Boolean): Int = when {
        !accepted || took > QUICK -> ASKS
        soon -> ALONE
        later && !covered -> UNCLEAR     // coming on late can be a slow phone as well as a tap
        else -> ASKS
    }
}
