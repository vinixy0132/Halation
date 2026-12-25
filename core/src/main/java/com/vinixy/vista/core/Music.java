package com.vinixy.vista.core;

/**
 * What is playing on this computer right now. cover counts up with each new picture; 0 means there is none. lyrics is
 * never null.
 */
public record Music(String title, String artist, MusicService service, boolean playing, long positionMillis,
                    long lengthMillis, long readAt, int cover, Lyrics lyrics) {

    public Music(String title, String artist, MusicService service, boolean playing, long positionMillis,
                 long lengthMillis, long readAt, int cover) {
        this(title, artist, service, playing, positionMillis, lengthMillis, readAt, cover, Lyrics.NONE);
    }

    public Music with(Lyrics words) {
        return new Music(title, artist, service, playing, positionMillis, lengthMillis, readAt, cover, words);
    }

    /** Where the song is now, going on from the last report. */
    public long position(long now) {
        long at = playing ? positionMillis + Math.max(0, now - readAt) : positionMillis;
        return lengthMillis > 0 ? Math.min(lengthMillis, at) : at;
    }
}
