package vn.local.sleepspot.data

import android.content.Intent

/** What the alarm is doing right now, shared by the service that rings and the screen that shows it. Main thread only. */
object Ringing {
    var on = false
    /** "title\nartist", or a single line of news. */
    var status = ""
    /** The random one of this alarm, see core/Greeting. */
    var greeting = ""
    /** The open alarm screen, or null. */
    var screen: Screen? = null
    /** It is what the user sees now. */
    var front = false
    /** Plays this instead of a random playlist, set only by TestReceiver. */
    var testUri: String? = null

    interface Screen {
        fun refresh()
        fun close()
        fun startActivity(i: Intent)
    }
}
