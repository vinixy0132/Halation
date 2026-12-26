package com.vinixy.vista.core;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Puts a new version in the place of the old one. Windows does not let go of a file while the game uses it, so this runs as
 * a small program of its own that waits until the game is closed. It is started without the rest of the mod and must not use
 * any other class of it.
 */
public final class UpdateSwap {
    private static final int MINUTES = 10;
    /** The game can hold on to its files for a moment after it is gone, and a virus scanner to new ones. */
    private static final int TRIES = 40;
    private static final int PAUSE = 250;

    private UpdateSwap() {
    }

    /** The game's process, the old file, the new one, where it belongs, the folder for the backup, the checksum, the note. */
    public static void main(String[] args) throws IOException, InterruptedException, ExecutionException {
        ProcessHandle game = ProcessHandle.of(Long.parseLong(args[0])).orElse(null);
        if (game != null) {
            try {
                game.onExit().get(MINUTES, TimeUnit.MINUTES);
            } catch (TimeoutException stillOpen) {
                return;
            }
        }
        String wrong = swap(Path.of(args[1]), Path.of(args[2]), Path.of(args[3]), Path.of(args[4]), args[5], TRIES);
        Files.writeString(Path.of(args[6]), wrong);
    }

    /** Returns what went wrong, or nothing. The old file is still there then. */
    static String swap(Path old, Path next, Path target, Path backups, String sha256, int tries) {
        Path half = target.resolveSibling(target.getFileName() + ".part");
        Path aside = old.resolveSibling(old.getFileName() + ".old");
        try {
            if (!Files.isRegularFile(old)) {
                return "the old file is gone";
            }
            if (!target.equals(old) && Files.exists(target)) {
                return "there already is a file " + target.getFileName();
            }
            if (!sum(next).equals(sha256)) {
                return "the new file is not the one that was checked";
            }
            Files.createDirectories(backups);
            Path backup = backups.resolve(old.getFileName());
            Files.copy(old, backup, StandardCopyOption.REPLACE_EXISTING);
            Files.copy(next, half, StandardCopyOption.REPLACE_EXISTING);
            if (!sum(backup).equals(sum(old)) || !sum(half).equals(sha256)) {
                return "a copy is damaged";
            }
            if (!moved(old, aside, tries)) {
                return "the old file is still in use";
            }
            if (!moved(half, target, tries)) {
                return moved(aside, old, tries) ? "the new file is in use" : "the mod is only in " + backup;
            }
        } catch (IOException | NoSuchAlgorithmException e) {
            return e.toString();
        } finally {
            remove(half, tries);
        }
        // The new version is in its place, and something that can not be tidied up does not change that.
        remove(aside, tries);
        remove(next, tries);
        tidy(backups, old.getFileName(), tries);
        return "";
    }

    /** Tries again for a while when something else has the file open. */
    public static boolean moved(Path from, Path to, int tries) {
        for (int i = 0; i < tries; i++) {
            try {
                Files.move(from, to, StandardCopyOption.REPLACE_EXISTING);
                return true;
            } catch (IOException inUse) {
                pause();
            }
        }
        return false;
    }

    public static void remove(Path file, int tries) {
        for (int i = 0; i < tries; i++) {
            try {
                Files.deleteIfExists(file);
                return;
            } catch (IOException inUse) {
                pause();
            }
        }
    }

    private static void pause() {
        try {
            Thread.sleep(PAUSE);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** Only the last version is kept. */
    private static void tidy(Path backups, Path keep, int tries) {
        try (DirectoryStream<Path> all = Files.newDirectoryStream(backups, "halation*.jar")) {
            for (Path file : all) {
                if (!file.getFileName().equals(keep)) {
                    remove(file, tries);
                }
            }
        } catch (IOException e) {
            System.err.println("Could not look through " + backups + ": " + e);
        }
    }

    private static String sum(Path file) throws IOException, NoSuchAlgorithmException {
        MessageDigest sum = MessageDigest.getInstance("SHA-256");
        try (InputStream in = new DigestInputStream(Files.newInputStream(file), sum)) {
            in.transferTo(OutputStream.nullOutputStream());
        }
        return HexFormat.of().formatHex(sum.digest());
    }
}
