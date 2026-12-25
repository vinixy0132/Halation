package com.vinixy.vista.gametest;

import com.sun.net.httpserver.HttpServer;
import com.vinixy.vista.core.LyricStage;
import com.vinixy.vista.core.Music;
import com.vinixy.vista.core.VistaSettings;
import com.vinixy.vista.core.WorldTheme;
import com.vinixy.vista.fabric.VistaClient;
import java.io.IOException;
import java.lang.reflect.Method;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/**
 * Sings a made-up song under the compass. It needs a folder that is on the PATH and named in VISTA_SONGS for a pretend
 * playerctl. The words come from this test and not from the internet.
 */
public final class PlayTestLyrics implements FabricClientGameTest {
    private static final String WORDS = """
            lines:
            - text: Paper lanterns over the water
              start_ms: 20000
              end_ms: 23000
              words:
              - text: 'Paper '
                start_ms: 20000
              - text: 'lanterns '
                start_ms: 20500
              - text: 'over '
                start_ms: 21200
              - text: 'the '
                start_ms: 21700
              - text: water
                start_ms: 22000
            - text: Carry my wish to the other side of a river that is far too long for this little line
              start_ms: 23000
              end_ms: 29000
            """;

    private ClientGameTestContext context;
    private Path folder;

    @Override
    public void runTest(ClientGameTestContext game) {
        context = game;
        String songs = System.getenv("VISTA_SONGS");
        if (songs == null) {
            return;
        }
        folder = Path.of(songs);
        List<String> asked = new CopyOnWriteArrayList<>();
        VistaSettings s = VistaClient.settings();
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            HttpServer site = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            site.createContext("/", exchange -> {
                asked.add(URLDecoder.decode(exchange.getRequestURI().getRawQuery(), StandardCharsets.UTF_8));
                byte[] answer = ("[{\"trackName\":\"Paper Lanterns\",\"artistName\":\"Mira Voss\",\"duration\":214.0,\"hasWordSync\":true,"
                        + "\"lyricsfile\":\"" + WORDS.replace("\n", "\\n") + "\",\"syncedLyrics\":null}]").getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(200, answer.length);
                exchange.getResponseBody().write(answer);
                exchange.close();
            });
            site.start();
            System.setProperty("vista.lyrics", "http://127.0.0.1:" + site.getAddress().getPort() + "/");
            world.getConnection().waitForChunksRender();
            context.runOnClient(minecraft -> minecraft.options.guiScale().set(3));
            context.getInput().resizeWindow(1440, 810);
            Files.writeString(folder.resolve("art"), "\n");
            Path script = Files.writeString(folder.resolve("playerctl"), "#!/bin/sh\ncd '" + folder
                    + "'\ncase \"$*\" in\n*artUrl*) cat art ;;\n*) cat song ;;\nesac\n");
            check(script.toFile().setExecutable(true), "no permission for the pretend player");
            song(21_450);
            arrived(21_450);
            check(asked.isEmpty(), "songs are looked up although nobody wants lyrics");
            s.elements.stream().filter(e -> e.id.equals("lyrics")).forEach(e -> e.enabled = true);
            context.waitFor(minecraft -> !words().equals("none"), 200);
            check(asked.equals(List.of("track_name=Paper Lanterns&artist_name=Mira Voss")), "asked for " + asked);
            for (WorldTheme theme : WorldTheme.values()) {
                context.runOnClient(minecraft -> theme.apply(s));
                context.waitTicks(8);
                context.takeScreenshot("lyrics-" + theme.name().toLowerCase(Locale.ROOT));
            }
            context.runOnClient(minecraft -> WorldTheme.VOID_GARDEN.apply(s));
            for (int at : new int[] {19_500, 20_250, 22_600, 23_200, 26_000, 28_700, 35_000}) {
                song(at);
                arrived(at);
                context.takeScreenshot("lyrics-at-" + at);
            }
            world(world, s);
            check(asked.size() == 1, "the same song was looked up again: " + asked);
            site.stop(0);
        } catch (IOException e) {
            throw new AssertionError(e);
        }
    }

    /** Words in the sky, on uneven ground and in the air. */
    private void world(TestSingleplayerContext world, VistaSettings s) throws IOException {
        s.lyricBar(false);
        context.getInput().lookAt(0, 0);
        for (WorldTheme theme : new WorldTheme[] {WorldTheme.VOID_GARDEN, WorldTheme.BLOSSOM, WorldTheme.VANILLA}) {
            if (theme == WorldTheme.BLOSSOM) {
                world.getServer().runCommand("fill 1 -60 5 3 -60 8 stone");
                world.getServer().runCommand("setblock -3 -60 6 oak_slab");
            }
            context.runOnClient(minecraft -> theme.apply(s));
            for (LyricStage.Place place : LyricStage.Place.values()) {
                context.runOnClient(minecraft -> {
                    for (LyricStage.Place each : LyricStage.Place.values()) {
                        s.lyrics(each, each == place);
                    }
                    minecraft.player.setXRot(place == LyricStage.Place.FLOOR ? 24 : -6);
                });
                for (int at : new int[] {21_900, 27_500}) {
                    song(at);
                    arrived(at);
                    context.takeScreenshot("lyrics-" + theme.name().toLowerCase(Locale.ROOT) + "-"
                            + place.name().toLowerCase(Locale.ROOT) + "-" + at);
                }
            }
        }
        for (LyricStage.Place each : LyricStage.Place.values()) {
            s.lyrics(each, false);
        }
    }

    /** The song stands still, so that the pictures always show the same moment. */
    private void song(int millis) throws IOException {
        Path next = Files.writeString(folder.resolve("next"), String.join("\t", "spotify", "Paused", millis + "000", "214000000",
                "Paper Lanterns", "Mira Voss", "https://open.spotify.com/track/1") + "\n");
        Files.move(next, folder.resolve("song"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    }

    /** Waits until the player has told where the song is, and a line that left is gone. */
    private void arrived(int millis) {
        context.waitFor(minecraft -> music() != null && music().positionMillis() == millis, 200);
        context.waitTicks(20);
    }

    private static String words() {
        Music now = music();
        return now == null || now.lyrics().isEmpty() ? "none" : "some";
    }

    private static Music music() {
        try {
            Method m = Class.forName(VistaClient.class.getPackageName() + ".MusicPlayer").getDeclaredMethod("current");
            m.setAccessible(true);
            return (Music) m.invoke(null);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static void check(boolean right, String problem) {
        if (!right) {
            throw new AssertionError(problem);
        }
    }
}
