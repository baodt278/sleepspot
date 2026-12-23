package vn.local.sleepspot.core

/**
 * Decides, once a second, whether to open the playlist's link while the alarm rings and nothing plays yet. After a
 * reboot Spotify starts slowly and forgets its first link, and a phone may silently refuse to open another app from the
 * background. Neither tells us, so the link is opened again, first of all when the alarm screen is there to do it.
 */
class Calling {
    private var opens = 0
    private var last = 0
    private var seen = false             // the last time was from the alarm screen, which no phone refuses

    /** screen: the alarm screen is in front. there: Spotify shows signs of life, so silence is not a lost link. */
    fun next(sec: Int, screen: Boolean, there: Boolean): Boolean {
        val go = when {
            opens == 0 -> sec >= 1 && (screen || sec >= BLIND)
            opens >= MOST -> false
            else -> screen && !seen && sec - last >= 2 || !there && sec - last >= (if (opens < QUICK) AGAIN else SLOW)
        }
        if (go) opened(sec, screen)
        return go
    }

    /** Opened for another reason. */
    fun opened(sec: Int, screen: Boolean) { opens++; last = sec; seen = screen }

    private companion object {
        const val BLIND = 4              // seconds
        const val AGAIN = 10             // seconds
        const val SLOW = 30              // seconds
        const val QUICK = 4              // times
        const val MOST = 8               // times
    }
}
