package com.vinixy.vista.core;

import java.util.Locale;

/** Where music comes from, recognised by the program's name, a web address or the title of a browser window. */
public enum MusicService {
    SPOTIFY("Spotify", 0x1ED760, "spotify"),
    // Before YouTube, because its name contains the other one.
    YOUTUBE_MUSIC("YouTube Music", 0xFF4E45, "youtube music", "music.youtube", "youtube-music", "youtubemusic", "ytmusic",
            "cinhimbnkkaeohfgghhklpknlkffjgod"),
    YOUTUBE("YouTube", 0xFF4E45, "youtube", "youtu.be"),
    AMAZON_MUSIC("Amazon Music", 0x25D1DA, "amazon music", "amazonmusic", "music.amazon"),
    SOUNDCLOUD("SoundCloud", 0xFF6A1F, "soundcloud"),
    APPLE_MUSIC("Apple Music", 0xFA586A, "apple music", "applemusic", "music.apple", "itunes"),
    DEEZER("Deezer", 0xA238FF, "deezer"),
    TIDAL("TIDAL", 0xE8F1F2, "tidal"),
    PANDORA("Pandora", 0x3A8BFF, "pandora"),
    BANDCAMP("Bandcamp", 0x1DA0C3, "bandcamp"),
    TWITCH("Twitch", 0xA970FF, "twitch"),
    VLC("VLC", 0xFF8800, "vlc", "videolan"),
    OTHER("Now playing", 0);

    public final String title;
    /** 0 means the theme's accent is used. */
    public final int color;
    private final String[] signs;

    MusicService(String title, int color, String... signs) {
        this.title = title;
        this.color = color;
        this.signs = signs;
    }

    /** The service named in a text, or OTHER. */
    static MusicService in(String text) {
        String lower = text.toLowerCase(Locale.ROOT);
        for (MusicService s : values()) {
            for (String sign : s.signs) {
                if (lower.contains(sign)) {
                    return s;
                }
            }
        }
        return OTHER;
    }

    /**
     * Browsers only say that something plays, not on which site. The titles of their windows usually tell, best of all
     * the one with the song in it. previous is what the same program played before, for songs changing in a hidden tab.
     */
    static MusicService detect(String app, String song, String hints, double coverShape, MusicService previous) {
        MusicService own = in(app);
        if (own != OTHER) {
            return own;
        }
        MusicService named = OTHER;
        String start = song.substring(0, Math.min(24, song.length())).toLowerCase(Locale.ROOT);
        for (String hint : hints.split("\n")) {
            MusicService s = in(hint);
            if (s != OTHER && !start.isBlank() && hint.toLowerCase(Locale.ROOT).contains(start)) {
                return s;
            }
            // Many windows mention YouTube, so without the song's name in it that proves little.
            if (s != OTHER && (named == OTHER || named == YOUTUBE)) {
                named = s;
            }
        }
        if (named != OTHER && named != YOUTUBE) {
            return named;
        }
        // Video sites hand out wide pictures, music sites square ones.
        if (coverShape > 1.5) {
            return YOUTUBE;
        }
        return previous != OTHER ? previous : named;
    }
}
