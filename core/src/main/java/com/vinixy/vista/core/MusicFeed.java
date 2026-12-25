package com.vinixy.vista.core;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Understands what the small helper prints: one line for each program that plays something, then a line with a dot.
 * Fields are separated by tabs: program, playing, position, length, title, artist, hints, picture shape, picture.
 */
public final class MusicFeed {
    /** How a helper writes its lines. Windows encodes texts, because its console mangles other alphabets. */
    public enum Format {
        ENCODED(1), MILLIS(1), MICROS(1000);

        final long unit;

        Format(long unit) {
            this.unit = unit;
        }
    }

    private record Player(String app, boolean playing, long position, long length, String title, String artist,
                          String hints, double shape) {
    }

    private final Format format;
    private final List<Player> round = new ArrayList<>();
    private final Map<String, MusicService> known = new HashMap<>();
    private String coverSong = "";
    private int coverCount;
    private volatile byte[] cover;
    private volatile Music music;

    public MusicFeed(Format format) {
        this.format = format;
    }

    public Music music() {
        return music;
    }

    /** The picture that belongs to the current music as a PNG or JPEG file, or null. */
    public byte[] cover() {
        return cover;
    }

    public void accept(String line, long now) {
        if (line.equals(".")) {
            finish(now);
            return;
        }
        String[] f = line.split("\t", -1);
        if (f.length < 7) {
            return;
        }
        try {
            boolean playing = f[1].equals("1") || f[1].equalsIgnoreCase("playing");
            Player p = new Player(f[0], playing, number(f[2]), number(f[3]), text(f[4]), text(f[5]), text(f[6]),
                    f.length > 7 ? number(f[7]) / 100.0 : 0);
            if (!p.title.isBlank()) {
                round.add(p);
                if (f.length > 8 && !f[8].isEmpty()) {
                    cover = Base64.getDecoder().decode(f[8]);
                    coverSong = song(p);
                    coverCount++;
                }
            }
        } catch (IllegalArgumentException damaged) {
            // Half a line, for example while the helper is being stopped. The next round is complete again.
        }
    }

    private void finish(long now) {
        Player best = round.stream().filter(Player::playing).findFirst().orElse(round.isEmpty() ? null : round.getFirst());
        round.clear();
        if (best == null) {
            music = null;
            return;
        }
        MusicService service = MusicService.detect(best.app, best.title, best.hints, best.shape,
                known.getOrDefault(best.app, MusicService.OTHER));
        known.put(best.app, service);
        boolean video = service == MusicService.YOUTUBE || service == MusicService.YOUTUBE_MUSIC;
        music = new Music(video ? tidyTitle(best.title) : best.title, video ? tidyArtist(best.artist) : best.artist, service,
                best.playing, best.position, best.length, now, song(best).equals(coverSong) ? coverCount : 0);
    }

    private static String song(Player p) {
        return p.app + "\n" + p.title;
    }

    private String text(String field) {
        return format == Format.ENCODED ? new String(Base64.getDecoder().decode(field), StandardCharsets.UTF_8) : field;
    }

    private long number(String field) {
        if (field.isBlank()) {
            return 0;
        }
        return Math.max(0, (long) Double.parseDouble(field.replace(',', '.')) / format.unit);
    }

    /** Leaves out what video titles add to a song's name. */
    static String tidyTitle(String title) {
        String tidy = title.replaceAll("(?i)\\s*[(\\[][^)\\]]*(official|lyric|audio|video|visuali[sz]er|\\bhd\\b|\\b4k\\b)[^)\\]]*[)\\]]", "")
                .strip();
        return tidy.isEmpty() ? title : tidy;
    }

    static String tidyArtist(String artist) {
        return artist.replaceAll("( - Topic|VEVO)$", "").strip();
    }
}
