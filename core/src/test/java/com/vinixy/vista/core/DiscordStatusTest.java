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
    private static final DiscordStatus.Shown WORLD = new DiscordStatus.Shown("In a world", "Golden Hour", "Halation");
    private static final DiscordStatus.Shown SERVER = new DiscordStatus.Shown("On a server", "Golden Hour", "Halation");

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
            assertTrue(discord.next().contains("\"details\":\"In a world\",\"state\":\"Golden Hour\""));
            status.show(SERVER);
            status.turn(1_000);
            assertEquals(null, discord.heard.poll(200, TimeUnit.MILLISECONDS) instanceof String s && !s.startsWith("4") ? s : null,
                    "Discord takes only a few changes at a time");
            status.turn(4_500);
            assertTrue(discord.next().contains("On a server"));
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
        assertEquals("Minecraft 26.3", DiscordStatus.look(s, "Minecraft 26.3"));
        s.weapons.enabled = true;
        s.weapons.knife = Knife.KARAMBIT;
        s.visuals.theme = WorldTheme.VOID_GARDEN;
        assertEquals("Void Garden, Karambit", DiscordStatus.look(s, "Minecraft 26.3"));
        String all = DiscordStatus.message(new DiscordStatus.Shown("a \"b\" \\", "c", "d"), 5, 6);
        assertTrue(all.contains("\"a \\\"b\\\" \\\\\""));
        assertFalse(all.contains("null"));
        // Without it a launcher that was open before the game would stay on the profile.
        assertTrue(all.contains("\"created_at\":6,"));
    }

    @Test
    void theSwitchIsKept() throws IOException {
        Path file = Files.createTempFile("vista", ".properties");
        VistaSettings s = new VistaSettings();
        s.discord = false;
        s.save(file);
        assertFalse(VistaSettings.load(file).discord);
        Files.delete(file);
    }
}
