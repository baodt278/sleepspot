package vn.local.sleepspot.core;

import static vn.local.sleepspot.Check.*;

import java.util.*;

public class SpotifyLinkTest {
    private static final String ID = "37i9dQZF1DXcBWIGoYBM5M";

    public void sharedLinksAndAddresses() {
        List<String> want = Collections.singletonList("spotify:playlist:" + ID);
        same(want, SpotifyLink.find("https://open.spotify.com/playlist/" + ID + "?si=abc"));
        same(want, SpotifyLink.find("https://open.spotify.com/intl-vi/playlist/" + ID));
        same(want, SpotifyLink.find("Nghe thử nhé: spotify:playlist:" + ID + " !"));
    }
    public void albumsArtistsAndSeveralLinks() {
        same(Arrays.asList("spotify:album:" + ID, "spotify:artist:" + ID), SpotifyLink.find("open.spotify.com/album/" + ID + "\nspotify:artist:" + ID));
    }
    public void everythingElseIsIgnored() {
        same(Collections.emptyList(), SpotifyLink.find(""));
        same(Collections.emptyList(), SpotifyLink.find("https://open.spotify.com/track/" + ID));
        same(Collections.emptyList(), SpotifyLink.find("https://open.spotify.com/playlist/short"));
    }
    public void webAddress() { same("https://open.spotify.com/playlist/" + ID, SpotifyLink.web("spotify:playlist:" + ID)); }
}
