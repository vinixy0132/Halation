package com.vinixy.vista.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LyricsTest {
    private static final String LINES = "[ar:Nobody]\n[00:10.50] Paper lanterns over the water\n[00:14.00]Carry my wish\n[00:16.00]\n"
            + "[00:40.00][01:20.00] Home again\n";
    private static final String WORDS = """
            version: '1.0'
            metadata:
              title: Lanterns
            lines:
            - text: I don't know
              start_ms: 1000
              end_ms: 3000
              words:
              - text: 'I '
                start_ms: 1000
              - text: 'don''t '
                start_ms: 1500
              - text: know
                start_ms: 2000
            - text: "Say \\"hi\\": now"
              start_ms: 3000
              end_ms: 5000
            plain: |-
              I don't know
            """;

    private static Music song(String title, String artist, double seconds) {
        return new Music(title, artist, MusicService.SPOTIFY, true, 0, (long) (seconds * 1000), 0, 0);
    }

    @Test
    void linesComeAtTheirTimeAndLeaveInPauses() {
        Lyrics l = Lyrics.lines(LINES);
        assertNull(l.at(5000));
        assertEquals("Paper lanterns over the water", l.at(10_000).text());
        assertEquals("Paper lanterns over the water", l.at(13_900).text());
        assertEquals("Carry my wish", l.at(14_100).text());
        assertNull(l.at(25_000));
        assertEquals("Home again", l.at(40_100).text());
        assertEquals("Home again", l.at(80_100).text());
    }

    @Test
    void wordsFillOneAfterTheOther() {
        Lyrics.Line line = Lyrics.lines(LINES).at(11_000);
        assertEquals(0, line.sung(10_000));
        double before = 0;
        for (long t = 10_500; t < 14_000; t += 50) {
            double now = line.sung(t);
            assertTrue(now >= before, "it went back at " + t);
            before = now;
        }
        assertEquals(line.text().length(), before, 0.01);
    }

    @Test
    void exactTimesOfWordsAreUsed() {
        Lyrics l = Lyrics.words(WORDS);
        Lyrics.Line line = l.at(1600);
        assertEquals("I don't know", line.text());
        assertEquals(1, line.sung(1499), 0.01);
        assertEquals(4.5, line.sung(1750), 0.01);
        assertEquals(12, line.sung(3000), 0.01);
        assertEquals("Say \"hi\": now", l.at(3500).text());
    }

    @Test
    void onlyTheSameRecordingFits() {
        List<Lyrics.Found> all = List.of(new Lyrics.Found("Lanterns", "Someone Else", 200, "", LINES),
                new Lyrics.Found("Lanterns", "Mira Voss", 260, "", LINES), new Lyrics.Found("Lanterns", "Mira Voss", 201, "", LINES),
                new Lyrics.Found("Lanterns (Remastered 2011)", "Mira Voss", 202, WORDS, LINES));
        assertEquals("I don't know", Lyrics.choose(song("Lanterns - 2011 Remaster", "Mira Voss", 201), all).at(1600).text());
        assertEquals("I don't know", Lyrics.choose(song("Mira Voss - Lanterns (Official Video)", "MiraMusic", 201), all).at(1600).text());
        assertTrue(Lyrics.choose(song("Lanterns", "Mira Voss", 120), all).isEmpty());
        assertTrue(Lyrics.choose(song("Lanterns", "Nobody", 201), all).isEmpty());
        assertTrue(Lyrics.choose(song("Something", "Mira Voss", 201), all).isEmpty());
    }

    @Test
    void damagedFilesAreIgnored() {
        assertTrue(Lyrics.words("lines:\n- text\n  start_ms: x\n- text: a\n").isEmpty());
        assertTrue(Lyrics.lines("[00:xx] a\nb\n").isEmpty());
        assertTrue(Lyrics.words("").isEmpty());
    }

    @Test
    void theyAreOffUntilWanted(@TempDir Path dir) throws IOException {
        VistaSettings s = new VistaSettings();
        assertFalse(s.lyrics());
        for (Preset preset : Preset.values()) {
            s.preset(preset);
            assertFalse(s.lyrics(), preset + " looks songs up");
        }
        s.lyricsLate(-0.4);
        s.save(dir.resolve("s.properties"));
        assertEquals(-0.4, VistaSettings.load(dir.resolve("s.properties")).lyricsLate(), 1e-9);
    }
}
