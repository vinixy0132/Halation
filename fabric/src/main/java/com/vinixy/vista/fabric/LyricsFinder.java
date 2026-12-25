package com.vinixy.vista.fabric;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.vinixy.vista.core.Lyrics;
import com.vinixy.vista.core.Music;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Looks up the words of the song that is playing at LRCLIB, a free collection that needs no account. Nothing is sent but
 * the song's title and artist, and only while lyrics are switched on.
 */
final class LyricsFinder {
    private static final String PLACE = "https://lrclib.net/api/search";
    private static final int KEPT = 40;
    /** Skipping through a list of songs does not ask for each of them. */
    private static final long STEADY = 700;
    private static final long AGAIN = 60_000;

    private record Song(String title, String artist, long seconds) {
        static Song of(Music m) {
            return new Song(m.title(), m.artist(), m.lengthMillis() / 1000);
        }
    }

    /** Only used on the game's thread, apart from the lookups themselves. */
    private static final Map<Song, Lyrics> KNOWN = new LinkedHashMap<>();
    private static HttpClient client;
    private static Song seen;
    private static long since;
    private static volatile Song asking;
    private static long pause;

    private LyricsFinder() {
    }

    static Lyrics of(Music music) {
        return KNOWN.getOrDefault(Song.of(music), Lyrics.NONE);
    }

    static void tick(Music music) {
        long now = System.currentTimeMillis();
        Song song = music == null ? null : Song.of(music);
        if (song == null || !song.equals(seen)) {
            seen = song;
            since = now;
            return;
        }
        if (asking != null || now - since < STEADY || now < pause || KNOWN.containsKey(song)) {
            return;
        }
        asking = song;
        Thread.ofVirtual().name("Halation lyrics").start(() -> {
            Lyrics found = null;
            try {
                found = find(music);
            } catch (IOException | JsonParseException | IllegalStateException e) {
                VistaClient.LOGGER.warn("Could not look up lyrics: {}", e.toString());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            Lyrics result = found;
            net.minecraft.client.Minecraft.getInstance().execute(() -> {
                asking = null;
                if (result == null) {
                    pause = System.currentTimeMillis() + AGAIN;
                    return;
                }
                KNOWN.put(song, result);
                if (KNOWN.size() > KEPT) {
                    KNOWN.remove(KNOWN.keySet().iterator().next());
                }
            });
        });
    }

    private static Lyrics find(Music music) throws IOException, InterruptedException {
        String title = Lyrics.plainTitle(music.title());
        Lyrics found = music.artist().isBlank() ? Lyrics.NONE
                : Lyrics.choose(music, ask("track_name=" + code(title) + "&artist_name=" + code(music.artist())));
        // Videos carry the artist in their title, and the channel's name says nothing about the song.
        return found.isEmpty() ? Lyrics.choose(music, ask("q=" + code(title.contains(" - ") ? title
                : (title + " " + music.artist()).strip()))) : found;
    }

    private static String code(String text) {
        return URLEncoder.encode(text, StandardCharsets.UTF_8);
    }

    private static List<Lyrics.Found> ask(String query) throws IOException, InterruptedException {
        if (client == null) {
            client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).followRedirects(HttpClient.Redirect.NORMAL)
                    .build();
        }
        HttpResponse<String> answer = client.send(HttpRequest.newBuilder(URI.create(System.getProperty("vista.lyrics", PLACE) + "?" + query))
                .timeout(Duration.ofSeconds(15)).header("User-Agent", "Halation (Minecraft mod)").build(),
                HttpResponse.BodyHandlers.ofString());
        if (answer.statusCode() != 200) {
            throw new IOException("the site answered " + answer.statusCode());
        }
        List<Lyrics.Found> all = new ArrayList<>();
        JsonArray songs = JsonParser.parseString(answer.body()).getAsJsonArray();
        for (JsonElement each : songs) {
            JsonObject o = each.getAsJsonObject();
            JsonElement length = o.get("duration");
            all.add(new Lyrics.Found(text(o, "trackName"), text(o, "artistName"),
                    length == null || length.isJsonNull() ? 0 : length.getAsDouble(),
                    flag(o, "hasWordSync") ? text(o, "lyricsfile") : "", text(o, "syncedLyrics")));
        }
        return all;
    }

    private static boolean flag(JsonObject o, String name) {
        return o.has(name) && !o.get(name).isJsonNull() && o.get(name).getAsBoolean();
    }

    private static String text(JsonObject o, String name) {
        return o.has(name) && !o.get(name).isJsonNull() ? o.get(name).getAsString() : "";
    }
}
