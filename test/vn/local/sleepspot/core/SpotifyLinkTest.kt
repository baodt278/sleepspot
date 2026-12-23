package vn.local.sleepspot.core

import vn.local.sleepspot.*

class SpotifyLinkTest {
    fun sharedLinksAndAddresses() {
        val want = listOf("spotify:playlist:$ID")
        same(want, SpotifyLink.find("https://open.spotify.com/playlist/$ID?si=abc"))
        same(want, SpotifyLink.find("https://open.spotify.com/intl-vi/playlist/$ID"))
        same(want, SpotifyLink.find("Nghe thử nhé: spotify:playlist:$ID !"))
    }
    fun albumsArtistsAndSeveralLinks() =
        same(listOf("spotify:album:$ID", "spotify:artist:$ID"), SpotifyLink.find("open.spotify.com/album/$ID\nspotify:artist:$ID"))
    fun everythingElseIsIgnored() {
        for (s in listOf("", "https://open.spotify.com/track/$ID", "https://open.spotify.com/playlist/short")) same(emptyList<String>(), SpotifyLink.find(s))
    }
    fun webAddress() = same("https://open.spotify.com/playlist/$ID", SpotifyLink.web("spotify:playlist:$ID"))
    private companion object { const val ID = "37i9dQZF1DXcBWIGoYBM5M" }
}
