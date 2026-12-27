package com.vinixy.vista.core;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

/**
 * Asks the computer what is playing, the same place the volume pop-up and media keys get it from. It works through a
 * small helper that keeps running in the background and only while the music element is on. Nothing goes online.
 */
public final class MusicReader {
    private static final long RETRY = 30_000;

    private Process process;
    private volatile MusicFeed feed;
    private long nextTry;

    /** Call regularly. Starts or stops the helper as needed; folder is where its script is kept. */
    public synchronized void run(boolean wanted, Path folder, long now) {
        boolean alive = process != null && process.isAlive();
        if (!wanted) {
            stop();
        } else if (!alive && now >= nextTry) {
            nextTry = now + RETRY;
            stop();
            try {
                start(System.getProperty("os.name", ""), folder);
            } catch (IOException missing) {
                // Without PowerShell or playerctl there is no music to show. It tries again later.
            }
        }
    }

    public synchronized void stop() {
        if (process != null) {
            process.descendants().forEach(ProcessHandle::destroy);
            process.destroy();
            process = null;
        }
        feed = null;
    }

    public Music music() {
        MusicFeed f = feed;
        return f == null ? null : f.music();
    }

    public byte[] cover() {
        MusicFeed f = feed;
        return f == null ? null : f.cover();
    }

    private void start(String system, Path folder) throws IOException {
        String name = system.toLowerCase(Locale.ROOT);
        if (name.startsWith("windows")) {
            launch(MusicFeed.Format.ENCODED, windows(folder, ProcessHandle.current().pid()));
        } else {
            boolean mac = name.startsWith("mac");
            Path script = script(mac ? "now-playing-mac.sh" : "now-playing-linux.sh", folder);
            launch(mac ? MusicFeed.Format.MILLIS : MusicFeed.Format.MICROS, List.of("sh", script.toString()));
        }
    }

    /** The helper for Windows, which ends together with the game of that number. */
    static List<String> windows(Path folder, long game) throws IOException {
        return List.of("powershell.exe", "-NoLogo", "-NoProfile", "-NonInteractive", "-ExecutionPolicy", "Bypass",
                "-File", script("now-playing.ps1", folder).toString(), Long.toString(game));
    }

    void launch(MusicFeed.Format format, List<String> command) throws IOException {
        Process started = new ProcessBuilder(command).redirectError(ProcessBuilder.Redirect.DISCARD).start();
        started.getOutputStream().close();
        MusicFeed own = new MusicFeed(format);
        process = started;
        feed = own;
        Thread.ofPlatform().daemon().name("Vista music").start(() -> {
            try (BufferedReader in = started.inputReader(StandardCharsets.UTF_8)) {
                for (String line = in.readLine(); line != null; line = in.readLine()) {
                    own.accept(line, System.currentTimeMillis());
                }
            } catch (IOException closed) {
                // The helper was stopped.
            }
            // An empty round, so an old song does not stay on screen.
            own.accept(".", System.currentTimeMillis());
        });
    }

    private static Path script(String name, Path folder) throws IOException {
        Files.createDirectories(folder);
        Path file = folder.resolve(name).toAbsolutePath();
        try (InputStream in = MusicReader.class.getResourceAsStream("/vista/" + name)) {
            if (in == null) {
                throw new IOException("Missing " + name);
            }
            Files.write(file, in.readAllBytes());
        }
        return file;
    }
}
