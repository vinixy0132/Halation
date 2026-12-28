package com.vinixy.vista.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.DataInputStream;
import java.io.IOException;
import java.net.StandardProtocolFamily;
import java.net.UnixDomainSocketAddress;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.Channels;
import java.nio.channels.ServerSocketChannel;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

class DiscordStatusTest {
    private static final DiscordStatus.Shown WORLD = new DiscordStatus.Shown("Minecraft 26.3", "In a world", "Halation", null);
    private static final DiscordStatus.Shown SERVER = new DiscordStatus.Shown("Minecraft 26.3", "On play.example.net",
            "Halation", "play.example.net:25566");

    /** Answers like the Discord app, and asks once in between whether the other side is still there. */
    private static final class Pretend implements AutoCloseable {
        final BlockingQueue<String> heard = new LinkedBlockingQueue<>();
        private final ServerSocketChannel server;
        private volatile SocketChannel now;

        Pretend(Path place) throws IOException {
            server = ServerSocketChannel.open(StandardProtocolFamily.UNIX);
            server.bind(UnixDomainSocketAddress.of(place));
            Thread.ofPlatform().daemon().start(() -> {
                while (server.isOpen()) {
                    try (SocketChannel one = server.accept()) {
                        now = one;
                        DataInputStream in = new DataInputStream(Channels.newInputStream(one));
                        while (true) {
                            int kind = Integer.reverseBytes(in.readInt());
                            heard.add(kind + new String(in.readNBytes(Integer.reverseBytes(in.readInt())), StandardCharsets.UTF_8));
                            if (kind == 4) {
                                continue;
                            }
                            answer(one, 3, "7");
                            answer(one, 1, "{\"user\":\"nobody\"}");
                        }
                    } catch (IOException left) {
                        heard.add("left");
                    }
                }
            });
        }

        private static void answer(SocketChannel to, int kind, String text) throws IOException {
            ByteBuffer out = ByteBuffer.allocate(8 + text.length()).order(ByteOrder.LITTLE_ENDIAN).putInt(kind)
                    .putInt(text.length()).put(text.getBytes(StandardCharsets.UTF_8)).flip();
            while (out.hasRemaining()) {
                to.write(out);
            }
        }

        String next() throws InterruptedException {
            String heard = this.heard.poll(5, TimeUnit.SECONDS);
            return heard != null && heard.startsWith("4") ? next() : heard;
        }

        void hangUp() throws IOException {
            now.close();
        }

        @Override
        public void close() throws IOException {
            server.close();
            now.close();
        }
    }

    private static Path place() throws IOException {
        // The path of such a line has to be short.
        Path place = Files.createTempFile("hal", "");
        Files.delete(place);
        place.toFile().deleteOnExit();
        return place;
    }

    @Test
    void saysHelloShowsAndTakesItOff() throws Exception {
        Path place = place();
        try (Pretend discord = new Pretend(place)) {
            DiscordStatus status = new DiscordStatus(List.of(place + "-not-there", place.toString()));
            status.turn(0);
            assertTrue(discord.heard.isEmpty(), "nothing is sent before there is something to show");
            status.show(WORLD);
            status.turn(0);
            assertTrue(discord.next().startsWith("0{\"v\":1,\"client_id\":\"1586576546800341084\"}"));
            assertTrue(discord.next().contains("\"details\":\"Minecraft 26.3\",\"state\":\"In a world\""));
            status.show(SERVER);
            status.turn(1_000);
            assertEquals(null, discord.heard.poll(200, TimeUnit.MILLISECONDS) instanceof String s && !s.startsWith("4") ? s : null,
                    "Discord takes only a few changes at a time");
            status.turn(4_500);
            assertTrue(discord.next().contains("On play.example.net"));
            status.show(null);
            status.turn(4_600);
            assertTrue(discord.next().contains("\"activity\":null"), "taking it off does not wait");
            assertEquals("left", discord.next());
        }
    }

    @Test
    void comesBackAfterDiscordWasRestarted() throws Exception {
        Path place = place();
        DiscordStatus status = new DiscordStatus(List.of(place.toString()));
        status.show(WORLD);
        status.turn(0);
        try (Pretend discord = new Pretend(place)) {
            status.turn(5_000);
            assertTrue(discord.heard.isEmpty(), "not asked all the time");
            status.turn(15_000);
            discord.next();
            assertTrue(discord.next().contains("In a world"));
            discord.hangUp();
            assertEquals("left", discord.next());
            status.turn(30_000);
            assertTrue(discord.heard.isEmpty());
            status.turn(76_000);
            status.turn(92_000);
            assertTrue(discord.next().startsWith("0"), "a new hello");
            assertTrue(discord.next().contains("In a world"));
        }
    }

    @Test
    void looksWhereDiscordListens() {
        assertEquals("\\\\.\\pipe\\discord-ipc-0", DiscordStatus.places("Windows 11", n -> null).getFirst());
        List<String> linux = DiscordStatus.places("Linux", n -> n.equals("XDG_RUNTIME_DIR") ? "/run/user/1000" : null);
        assertEquals(List.of("/run/user/1000/discord-ipc-0", "/run/user/1000/app/com.discordapp.Discord/discord-ipc-0",
                "/run/user/1000/snap.discord/discord-ipc-0", "/tmp/discord-ipc-0"), linux.subList(0, 4));
    }

    @Test
    void namesTheLookButNeverMore() {
        VistaSettings s = new VistaSettings();
        assertTrue(s.discord);
        s.weapons.enabled = false;
        assertEquals("Halation 1.0", DiscordStatus.about(s, "1.0"));
        s.weapons.enabled = true;
        s.weapons.knife = Knife.KARAMBIT;
        s.visuals.theme = WorldTheme.VOID_GARDEN;
        assertEquals("Halation 1.0, Void Garden, Karambit", DiscordStatus.about(s, "1.0"));
        String all = DiscordStatus.message(new DiscordStatus.Shown("a \"b\" \\", "c", "d", null), 5, 6);
        assertTrue(all.contains("\"a \\\"b\\\" \\\\\""));
        assertFalse(all.contains("null"));
        // Without it a launcher that was open before the game would stay on the profile.
        assertTrue(all.contains("\"created_at\":6,"));
    }

    @Test
    void showsTheServersPictureWithTheLogoInItsCorner() {
        String server = DiscordStatus.message(SERVER, 5, 6);
        assertTrue(server.contains("\"large_image\":\"https://api.mcsrvstat.us/icon/play.example.net:25566\""));
        assertTrue(server.contains("\"large_text\":\"play.example.net\",\"small_image\":\"https://raw."));
        assertTrue(server.contains("\"small_text\":\"Halation\"}"));
        String world = DiscordStatus.message(WORLD, 5, 6);
        assertTrue(world.contains("\"assets\":{\"large_image\":\"https://raw."));
        assertFalse(world.contains("small_image"));
    }

    @Test
    void namesOnlyServersThatAreForEverybody() {
        assertEquals("play.example.net", DiscordStatus.openServer(" Play.Example.net "));
        assertEquals("example.net:25566", DiscordStatus.openServer("example.net:25566"));
        for (String kept : new String[] {null, "", "localhost", "127.0.0.1", "93.184.216.34:25565", "[2001:db8::1]:25565",
                "2001:db8::1", "pc.local", "nas.lan:25565", "friends.aternos.me", "me.duckdns.org", "a.net/../x", "a\"b.net",
                "a.net:123456", "x".repeat(120) + ".net"}) {
            assertEquals(null, DiscordStatus.openServer(kept), kept);
        }
    }

    @Test
    void theSwitchIsKept() throws IOException {
        Path file = Files.createTempFile("vista", ".properties");
        VistaSettings s = new VistaSettings();
        assertTrue(s.discordServer);
        s.discord = false;
        s.discordServer = false;
        s.save(file);
        assertFalse(VistaSettings.load(file).discord);
        assertFalse(VistaSettings.load(file).discordServer);
        Files.delete(file);
    }
}
