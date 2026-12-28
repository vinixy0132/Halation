package com.vinixy.vista.core;

import java.io.Closeable;
import java.io.DataInputStream;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.net.StandardProtocolFamily;
import java.net.UnixDomainSocketAddress;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.Channels;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.UnaryOperator;
import java.util.regex.Pattern;

/**
 * Shows on the player's Discord profile that they play with Halation. It only talks to the Discord app on the same computer,
 * and what that answers, which is about the account, is thrown away.
 */
public final class DiscordStatus {
    public static final String INVITE = "https://discord.gg/vzXRBbhazs";
    /** Halation in Discord's list of apps. The name and the button on a profile come with it, it is no secret. */
    private static final String APP = "1586576546800341084";
    private static final String LOGO = "https://raw.githubusercontent.com/vinixy0132/Halation/main/pictures/logo.png";
    private static final String BUTTONS = "[{\"label\":\"Get Halation\",\"url\":\"https://github.com/vinixy0132/Halation\"},"
            + "{\"label\":\"Join the Discord\",\"url\":\"" + INVITE + "\"}]";
    /** Discord fetches the picture of a server from here itself. The mod never asks this page for anything. */
    private static final String PICTURES = "https://api.mcsrvstat.us/icon/";
    private static final Pattern NAME = Pattern.compile("([a-z0-9-]+\\.)+[a-z][a-z0-9-]*(:\\d{1,5})?");
    /** Ends of names that only work in someone's home, or that belong to a server someone rents or runs for friends. */
    private static final List<String> PRIVATE = List.of(".local", ".localhost", ".lan", ".home", ".internal", ".arpa",
            ".aternos.me", ".exaroton.me", ".minehut.gg", ".ply.gg", ".playit.gg", ".ngrok.io", ".ngrok-free.app", ".e4mc.link",
            ".duckdns.org", ".ddns.net");
    private static final int LONGEST = 100;
    private static final int HELLO = 0;
    private static final int MESSAGE = 1;
    private static final int GOODBYE = 2;
    private static final int PING = 3;
    private static final int PONG = 4;
    private static final int MOST_BYTES = 1 << 20;
    /** Discord takes five changes in 20 seconds. */
    private static final long BETWEEN = 4_000;
    private static final long RETRY = 15_000;
    /** Says the same again now and then, which shows whether Discord was restarted. */
    private static final long AGAIN = 60_000;

    /**
     * What friends read: two lines, and one that appears when they point at the logo.
     *
     * @param server whose picture is shown with the logo in its corner, or null for the logo alone
     */
    public record Shown(String first, String second, String about, String server) {
    }

    private record Link(InputStream in, OutputStream out, Closeable end) {
    }

    private final List<String> places;
    private final long started = System.currentTimeMillis();
    private volatile Shown wanted;
    private Shown shown;
    private Link link;
    private long next;
    private long again;

    /** @param places where Discord may listen, the likely ones first */
    public DiscordStatus(List<String> places) {
        this.places = List.copyOf(places);
    }

    /** Null takes it off the profile. */
    public void show(Shown what) {
        wanted = what;
    }

    /** Waiting for Discord must not hold up the game, so this has a thread of its own that ends with the game. */
    public void start() {
        Thread.ofPlatform().daemon().name("Halation on Discord").start(() -> {
            try {
                while (true) {
                    turn(System.currentTimeMillis());
                    Thread.sleep(500);
                }
            } catch (InterruptedException e) {
                close();
            }
        });
    }

    /** Sends what has changed, if it is time for that. */
    void turn(long now) {
        Shown what = wanted;
        // Taking it off does not wait.
        if (Objects.equals(what, shown) && (what == null || now < again) || now < next && !(what == null && link != null)) {
            return;
        }
        try {
            if (link == null) {
                link = open();
                send(HELLO, "{\"v\":1,\"client_id\":\"" + APP + "\"}");
                listen();
            }
            send(MESSAGE, message(what, ProcessHandle.current().pid(), started));
            listen();
            shown = what;
            next = now + BETWEEN;
            again = now + AGAIN;
            if (what == null) {
                close();
            }
        } catch (IOException notThere) {
            // Discord is closed or was closed. It may be opened later.
            close();
            next = now + RETRY;
        }
    }

    private void close() {
        if (link != null) {
            try {
                link.end.close();
            } catch (IOException gone) {
                // Then it is closed already.
            }
        }
        link = null;
        shown = null;
    }

    private Link open() throws IOException {
        for (String place : places) {
            try {
                if (place.startsWith("\\\\")) {
                    RandomAccessFile pipe = new RandomAccessFile(place, "rw");
                    return new Link(new FileInputStream(pipe.getFD()), new FileOutputStream(pipe.getFD()), pipe);
                }
                if (Files.exists(Path.of(place))) {
                    SocketChannel socket = SocketChannel.open(StandardProtocolFamily.UNIX);
                    try {
                        socket.connect(UnixDomainSocketAddress.of(place));
                    } catch (IOException e) {
                        socket.close();
                        throw e;
                    }
                    return new Link(Channels.newInputStream(socket), Channels.newOutputStream(socket), socket);
                }
            } catch (IOException notHere) {
                // Discord uses the first free place, so it can be the next one.
            }
        }
        throw new IOException("Discord is not open");
    }

    /** Where Discord listens on this computer. */
    public static List<String> places(String system, UnaryOperator<String> environment) {
        List<String> folders = new ArrayList<>();
        if (system.toLowerCase(Locale.ROOT).startsWith("windows")) {
            folders.add("\\\\.\\pipe\\");
        } else {
            for (String name : new String[] {"XDG_RUNTIME_DIR", "TMPDIR", "TMP", "TEMP"}) {
                String folder = environment.apply(name);
                if (folder != null && !folder.isBlank()) {
                    folders.add(folder.endsWith("/") ? folder : folder + "/");
                    // Discord from Flatpak and Snap.
                    folders.add(folders.getLast() + "app/com.discordapp.Discord/");
                    folders.add(folders.get(folders.size() - 2) + "snap.discord/");
                }
            }
            folders.add("/tmp/");
        }
        List<String> out = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            for (String folder : folders) {
                out.add(folder + "discord-ipc-" + i);
            }
        }
        return out;
    }

    private void send(int kind, String text) throws IOException {
        byte[] words = text.getBytes(StandardCharsets.UTF_8);
        // In one piece, or Discord closes the line.
        link.out.write(ByteBuffer.allocate(8 + words.length).order(ByteOrder.LITTLE_ENDIAN).putInt(kind).putInt(words.length)
                .put(words).array());
        link.out.flush();
    }

    /** Waits for an answer. Only whether there is one matters. */
    private void listen() throws IOException {
        DataInputStream in = new DataInputStream(link.in);
        while (true) {
            int kind = Integer.reverseBytes(in.readInt());
            int length = Integer.reverseBytes(in.readInt());
            if (kind == GOODBYE || length < 0 || length > MOST_BYTES) {
                throw new IOException("Discord closed the line");
            }
            byte[] words = in.readNBytes(length);
            if (kind != PING) {
                return;
            }
            send(PONG, new String(words, StandardCharsets.UTF_8));
        }
    }

    /**
     * Discord shows one game only. Between several it takes the one with the latest created_at, and without any the one that
     * came first, which would always be the launcher the game was started from.
     */
    static String message(Shown what, long game, long started) {
        String activity = what == null ? "null" : "{\"details\":" + quoted(what.first) + ",\"state\":" + quoted(what.second)
                + ",\"created_at\":" + started + ",\"timestamps\":{\"start\":" + started + "},\"assets\":{" + pictures(what)
                + "},\"buttons\":" + BUTTONS + "}";
        return "{\"cmd\":\"SET_ACTIVITY\",\"args\":{\"pid\":" + game + ",\"activity\":" + activity + "},\"nonce\":\"" + started
                + "\"}";
    }

    private static String pictures(Shown what) {
        String logo = "_image\":\"" + LOGO + "\",";
        if (what.server == null) {
            return "\"large" + logo + "\"large_text\":" + quoted(what.about);
        }
        return "\"large_image\":" + quoted(PICTURES + what.server) + ",\"large_text\":" + quoted(withoutPort(what.server))
                + ",\"small" + logo + "\"small_text\":" + quoted(what.about);
    }

    /** The server as friends may read it, or null if its address is a number or looks like one that is not for everybody. */
    public static String openServer(String address) {
        String name = address == null ? "" : address.strip().toLowerCase(Locale.ROOT);
        if (name.length() > LONGEST || !NAME.matcher(name).matches()) {
            return null;
        }
        String bare = withoutPort(name);
        return PRIVATE.stream().anyMatch(end -> bare.endsWith(end)) ? null : name;
    }

    public static String withoutPort(String server) {
        int port = server.indexOf(':');
        return port < 0 ? server : server.substring(0, port);
    }

    private static String quoted(String text) {
        return '"' + text.replace("\\", "\\\\").replace("\"", "\\\"") + '"';
    }

    /** For the logo: which Halation it is and what the player has chosen. */
    public static String about(VistaSettings s, String version) {
        List<String> parts = new ArrayList<>();
        parts.add("Halation " + version);
        if (s.visuals.theme != WorldTheme.VANILLA) {
            parts.add(title(s.visuals.theme.name()));
        }
        if (s.weapons.enabled && s.weapons.knife != Knife.NONE) {
            parts.add(s.weapons.knife.title);
        }
        return String.join(", ", parts);
    }

    private static String title(String name) {
        StringBuilder out = new StringBuilder();
        for (String word : name.toLowerCase(Locale.ROOT).split("_")) {
            out.append(out.isEmpty() ? "" : " ").append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return out.toString();
    }
}
