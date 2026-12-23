package vn.local.sleepspot.core

/**
 * Decides, once a second, what to do after Spotify was asked to play a playlist. It must never go on without end: a
 * player that is still loading is left alone, and a link is opened a few times at most.
 *
 * enough: seconds of playing that count as success.
 */
class Loading(private val enough: Int) {
    private var sec = 0
    private var idle = 0
    private var none = 0
    private var heard = 0
    private var again = 0

    fun seconds(): Int = sec

    /** mayOpen: false without a network, when only what is on the phone plays, and once the user is back in the app. */
    fun next(state: Int, mayOpen: Boolean): Int {
        sec++
        if (state == PLAYING) return if (++heard >= enough) DONE else WAIT
        if (sec >= LIMIT) return GIVE_UP
        if (state == ABSENT) {           // still starting, or it started and forgot the link meanwhile
            if (++none < LOST || !mayOpen || again == MORE) return WAIT
            again++
            none = 0
            return AGAIN
        }
        if (busy(state) || ++idle < PATIENCE) return WAIT
        if (!mayOpen || again == MORE) return GIVE_UP
        again++
        idle = 0
        return AGAIN
    }

    companion object {
        const val WAIT = 0
        /** It ignored the link, try once more. */
        const val AGAIN = 1
        const val DONE = 2
        const val GIVE_UP = 3

        // As in Android's PlaybackState; ABSENT when Spotify has nothing to watch yet
        const val ABSENT = -1
        const val PAUSED = 2
        const val PLAYING = 3

        private const val PATIENCE = 5   // seconds
        private const val MORE = 2       // times
        private const val LOST = 12      // seconds
        private const val LIMIT = 45     // seconds

        /** Buffering, connecting or skipping: it has understood, and needs time or a better network. */
        fun busy(state: Int): Boolean = state == 6 || state in 8..11
    }
}
