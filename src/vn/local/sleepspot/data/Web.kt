package vn.local.sleepspot.data

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Plain downloads. Everything here blocks, so never on the main thread. */
object Web {
    /** The server answered, but not with what was asked for. */
    class Refused(val code: Int) : IOException("HTTP $code")

    fun connect(url: String): HttpURLConnection = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 10_000
        readTimeout = 20_000
        setRequestProperty("User-Agent", Parts.TAG)
    }

    /** The whole answer, which must not be longer than most bytes. */
    fun get(url: String, most: Int): ByteArray {
        val h = connect(url)
        try {
            if (h.responseCode != 200) throw Refused(h.responseCode)
            val out = ByteArrayOutputStream()
            val b = ByteArray(16384)
            h.inputStream.use { i ->
                while (true) {
                    val n = i.read(b)
                    if (n <= 0) break
                    out.write(b, 0, n)
                    if (out.size() > most) throw IOException("too large")
                }
            }
            return out.toByteArray()
        } finally { h.disconnect() }
    }
}
