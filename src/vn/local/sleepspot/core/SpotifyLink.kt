package vn.local.sleepspot.core

/** Finds Spotify playlists, albums and artists in whatever text was pasted. */
object SpotifyLink {
    private val LINK = Regex("(playlist|album|artist)[/:]([A-Za-z0-9]{22})")

    /** As "spotify:playlist:…" addresses, in the order they appear. */
    fun find(text: String): List<String> = LINK.findAll(text).map { "spotify:${it.groupValues[1]}:${it.groupValues[2]}" }.toList()

    /** "spotify:playlist:x" as "https://open.spotify.com/playlist/x" */
    fun web(uri: String): String {
        val p = uri.split(':')
        return "https://open.spotify.com/${p[1]}/${p[2]}"
    }
}
