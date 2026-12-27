package com.vinixy.vista.core;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

class MusicTest {
    @TempDir
    Path dir;

    private static MusicService detect(String app, String song, String hints, double shape) {
        return MusicService.detect(app, song, hints, shape, MusicService.OTHER);
    }

    @Test
    void programsAreRecognisedByName() {
        assertEquals(MusicService.SPOTIFY, detect("Spotify.exe", "a", "", 1));
        assertEquals(MusicService.SPOTIFY, detect("SpotifyAB.SpotifyMusic_zpdnekdrzrea0!Spotify", "a", "", 1));
        assertEquals(MusicService.AMAZON_MUSIC, detect("AmazonMobileLLC.AmazonMusic_kc6t79cpj4tp0!App", "a", "", 1));
        assertEquals(MusicService.AMAZON_MUSIC, detect("Amazon Music.exe", "a", "", 1));
        assertEquals(MusicService.APPLE_MUSIC, detect("AppleInc.AppleMusicWin_nzyj5cx40ttqa!App", "a", "", 1));
        assertEquals(MusicService.YOUTUBE_MUSIC, detect("com.github.th-ch.youtube-music", "a", "", 1));
    }

    @Test
    void sitesInABrowserAreRecognised() {
        assertEquals(MusicService.YOUTUBE, detect("Chrome", "Night Drive", "Night Drive - YouTube - Google Chrome", 1.77));
        assertEquals(MusicService.YOUTUBE_MUSIC,
                detect("MSEdge", "Night Drive", "Night Drive - YouTube Music - Microsoft Edge", 1));
        assertEquals(MusicService.AMAZON_MUSIC, detect("firefox", "x", "https://music.amazon.com/albums/B0", 0));
        assertEquals(MusicService.SOUNDCLOUD, detect("firefox", "x", "https://soundcloud.com/someone/x", 0));
        // A video page is open in front while the music comes from somewhere else.
        assertEquals(MusicService.SOUNDCLOUD, detect("Chrome", "Night Drive",
                "Cats - YouTube - Google Chrome\nStream Night Drive by Someone | Listen online on SoundCloud", 1));
        // The tab with the music is hidden: a wide picture gives a video away, otherwise the last answer counts.
        assertEquals(MusicService.YOUTUBE, detect("Chrome", "Night Drive", "Inbox - Google Chrome", 1.77));
        assertEquals(MusicService.SOUNDCLOUD,
                MusicService.detect("Chrome", "Next Song", "Inbox - Google Chrome", 1, MusicService.SOUNDCLOUD));
        assertEquals(MusicService.OTHER, detect("Chrome", "Night Drive", "Inbox - Google Chrome", 1));
    }

    private static String encoded(String text) {
        return Base64.getEncoder().encodeToString(text.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void theProgramThatIsPlayingWins() {
        MusicFeed feed = new MusicFeed(MusicFeed.Format.ENCODED);
        String paused = String.join("\t", "Spotify.exe", "0", "1000", "200000", encoded("Old"), encoded("Someone"), "", "100", "");
        String playing = String.join("\t", "Chrome", "1", "5000", "0", encoded("Söng (Official Video) [4K]"),
                encoded("Bänd - Topic"), encoded("Söng (Official Video) [4K] - YouTube"), "178", encoded("picture"));
        feed.accept(paused, 0);
        feed.accept(playing, 0);
        assertNull(feed.music(), "nothing before the round is over");
        feed.accept(".", 0);
        Music m = feed.music();
        assertEquals("Söng", m.title());
        assertEquals("Bänd", m.artist());
        assertEquals(MusicService.YOUTUBE, m.service());
        assertEquals(1, m.cover());
        assertArrayEquals("picture".getBytes(StandardCharsets.UTF_8), feed.cover());
        assertEquals(7000, m.position(2000));
        feed.accept(paused, 0);
        feed.accept("Chr", 0);
        feed.accept("Chrome\t1\tx\ty\t%%%\t\t\t\t", 0);
        feed.accept(".", 0);
        assertEquals("Old", feed.music().title());
        assertEquals(1000, feed.music().position(9000), "a paused song stands still");
        assertEquals(0, feed.music().cover(), "another song's picture is not shown");
        feed.accept(".", 0);
        assertNull(feed.music());
    }

    @Test
    void namesThatOnlyLookLikeVideoExtrasStay() {
        assertEquals("Intro (Live)", MusicFeed.tidyTitle("Intro (Live)"));
        assertEquals("(Official Video)", MusicFeed.tidyTitle("(Official Video)"));
        assertEquals("Adele", MusicFeed.tidyArtist("AdeleVEVO"));
    }

    /** A game that crashes cannot stop its helper, and nobody would see that it still runs. */
    @Test
    @EnabledOnOs(OS.WINDOWS)
    void windowsHelperEndsWithTheGame() throws Exception {
        Process game = new ProcessBuilder("cmd.exe", "/c", "pause").start();
        Process helper = null;
        try {
            helper = new ProcessBuilder(MusicReader.windows(dir, game.pid()))
                    .redirectError(ProcessBuilder.Redirect.DISCARD).start();
            String first = helper.inputReader(StandardCharsets.UTF_8).readLine();
            org.junit.jupiter.api.Assumptions.assumeTrue(first != null, "This computer has no list of what plays");
            assertTrue(helper.isAlive());
            // From here on nobody reads its lines, as after a crash.
            game.descendants().forEach(ProcessHandle::destroyForcibly);
            game.destroyForcibly();
            assertTrue(helper.waitFor(15, TimeUnit.SECONDS), "The helper outlived the game");
        } finally {
            game.destroyForcibly();
            if (helper != null) {
                helper.destroyForcibly();
            }
        }
    }

    /** Runs the real Linux helper against a pretend playerctl. */
    @Test
    void linuxHelperReportsSongAndPicture() throws Exception {
        org.junit.jupiter.api.Assumptions.assumeTrue(Files.isExecutable(Path.of("/bin/sh")));
        Path art = Files.writeString(dir.resolve("my cover.png"), "picture");
        Path fake = Files.writeString(dir.resolve("playerctl"), "#!/bin/sh\ncase \"$*\" in\n*artUrl*) echo 'file://"
                + art.toString().replace(" ", "%20") + "';;\n*) printf 'firefox\\tPlaying\\t61000000\\t200000000\\tSong\\tBand\\t"
                + "https://soundcloud.com/band/song\\n';;\nesac\n");
        assertTrue(fake.toFile().setExecutable(true));
        Path script = dir.resolve("helper.sh");
        try (var in = MusicReader.class.getResourceAsStream("/vista/now-playing-linux.sh")) {
            Files.write(script, in.readAllBytes());
        }
        MusicReader reader = new MusicReader();
        reader.launch(MusicFeed.Format.MICROS, List.of("sh", "-c", "PATH=" + dir + ":$PATH exec sh " + script));
        try {
            for (int i = 0; i < 80 && (reader.music() == null || reader.music().cover() == 0); i++) {
                Thread.sleep(50);
            }
            Music m = reader.music();
            assertEquals("Song", m.title());
            assertEquals(MusicService.SOUNDCLOUD, m.service());
            assertEquals(61_000, m.positionMillis());
            assertEquals(200_000, m.lengthMillis());
            assertArrayEquals("picture".getBytes(StandardCharsets.UTF_8), reader.cover());
        } finally {
            reader.stop();
        }
        assertNull(reader.music());
    }
}
