package vn.local.sleepspot.core

import java.io.Reader
import java.util.Properties

/** Everything the user reads, by key. Each language is one file, assets/lang/<id>.properties; data/Languages loads it. */
object Lang {
    /** Written first and always complete; a text that another language does not have yet is shown in this one. */
    const val BASE = "en"
    private var id = ""
    private var words = Properties()
    private var base = Properties()

    /** The language now spoken, "" before the first one is loaded. */
    fun id(): String = id
    fun use(id: String, words: Properties, base: Properties) { this.id = id; this.words = words; this.base = base }

    fun read(r: Reader): Properties = Properties().apply { load(r) }

    /** The text for a key, with {0}, {1}… replaced. If the first one is the number 1, "key.one" is used where a language has it. */
    fun tr(key: String, vararg args: Any?): String {
        val one = (args.firstOrNull() as? Number)?.toLong() == 1L
        val p = if (words.containsKey(key)) words else base
        val s = (if (one) p.getProperty("$key.one") else null) ?: p.getProperty(key, key)
        if (args.isEmpty()) return s
        return buildString {
            var i = 0
            while (i < s.length) {       // in one pass, so a {0} inside a playlist's name stays as it is
                val n = if (i + 2 < s.length && s[i] == '{' && s[i + 2] == '}') s[i + 1] - '0' else -1
                if (n in args.indices) { append(args[n]); i += 3 } else append(s[i++])
            }
        }
    }

    /** The first language the phone asks for that is there, else BASE. "pt-BR" also matches "pt". */
    fun best(wanted: List<String>, there: Collection<String>): String {
        for (w in wanted) {
            if (w in there) return w
            there.firstOrNull { it.substringBefore('-') == w.substringBefore('-') }?.let { return it }
        }
        return BASE
    }
}

/** See Lang.tr. */
fun tr(key: String, vararg args: Any?): String = Lang.tr(key, *args)
