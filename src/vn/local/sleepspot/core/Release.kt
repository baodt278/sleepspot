package vn.local.sleepspot.core

import java.security.MessageDigest

/** Reads what a GitHub release says about itself. */
object Release {
    /** Whether version a is higher than b, number by number: 2.10 is newer than 2.9. */
    fun newer(a: String, b: String): Boolean {
        val x = a.split('.')
        val y = b.split('.')
        for (i in 0 until maxOf(x.size, y.size)) {
            val d = part(x, i) - part(y, i)
            if (d != 0) return d > 0
        }
        return false
    }
    private fun part(v: List<String>, i: Int): Int {
        val s = v.getOrElse(i) { "" }.takeWhile { it in '0'..'9' }
        return if (s.isEmpty() || s.length > 8) 0 else s.toInt()
    }

    /** The version in ".../releases/tag/v2.4", where GitHub sends whoever asks for the latest release; "" if there is none. */
    fun tag(address: String?): String =
        address.orEmpty().substringAfter("/releases/tag/", "").removePrefix("v").takeWhile { it !in "/?#" }

    /** Release notes hold Vietnamese, then a line with ---, then English, which every other language gets. Markdown marks are taken out. */
    fun notes(body: String, language: String): String {
        val s = body.replace("\r", "").split(Regex("\n---+\n"))
        return s[if (language != "vi" && s.size > 1) 1 else 0].replace(Regex("(?m)^#+ *"), "").replace(Regex("(?m)^[-*] "), "• ")
            .replace("**", "").replace("`", "").trim()
    }

    /** GitHub's "sha256:…" digest against the bytes that arrived. Releases without a digest pass; the signing key is checked anyway. */
    fun intact(digest: String, file: ByteArray): Boolean =
        !digest.startsWith("sha256:") || digest.equals("sha256:" + sha256(file), ignoreCase = true)

    private fun sha256(b: ByteArray): String = MessageDigest.getInstance("SHA-256").digest(b).joinToString("") { "%02x".format(it) }
}
