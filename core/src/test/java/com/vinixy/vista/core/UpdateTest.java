package com.vinixy.vista.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

class UpdateTest {
    private static final String FILE = "halation-mc1.21.11-0.7.1.jar";
    private static final String SUM = "sha256:" + "0a".repeat(32);

    @TempDir
    private Path folder;
    private Path mods;
    private Path old;
    private Path next;
    private Path target;
    private String sum;

    @BeforeEach
    void aModsFolder() throws Exception {
        mods = Files.createDirectories(folder.resolve("my game/mods"));
        old = Files.writeString(mods.resolve("halation-old.jar"), "old version");
        Files.writeString(mods.resolve("another-mod.jar"), "not ours");
        next = Files.writeString(folder.resolve(FILE), "new version");
        target = mods.resolve(FILE);
        sum = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest("new version".getBytes()));
    }

    private String swap(String checksum) {
        return UpdateSwap.swap(old, next, target, folder.resolve("backup"), checksum, 2);
    }

    private List<String> mods() throws IOException {
        try (Stream<Path> all = Files.list(mods)) {
            return all.map(p -> p.getFileName().toString()).sorted().toList();
        }
    }

    private void nothingChanged() throws IOException {
        assertEquals(List.of("another-mod.jar", "halation-old.jar"), mods());
        assertEquals("old version", Files.readString(old));
    }

    private static Update found(String tag, String address, long bytes, String digest) {
        return Update.of(Update.version(tag), FILE, address, bytes, digest, Update.PAGE);
    }

    @Test
    void onlyANewerVersionCounts() {
        String address = Update.PAGE + "v0.10.0/" + FILE;
        Update ten = found("v0.10.0", address, 5, SUM);
        assertTrue(ten.newerThan("0.9.9"));
        assertTrue(ten.newerThan("0.9"));
        assertFalse(ten.newerThan("0.10.0"));
        assertFalse(ten.newerThan("0.10"));
        assertFalse(ten.newerThan("0.10.1"));
        assertFalse(ten.newerThan("1.0"));
        assertFalse(ten.newerThan("a test"));
    }

    @Test
    void onlyFilesFromTheModsOwnPageAreTaken() {
        String good = Update.PAGE + "v0.7.1/" + FILE;
        assertNotNull(found("v0.7.1", good, 5, SUM));
        assertEquals("0a".repeat(32), found("v0.7.1", good, 5, SUM).sha256());
        for (String bad : new String[] {null, "http" + good.substring(5), "https://example.com/v0.7.1/" + FILE,
            "https://github.com/someone/Halation/releases/download/v0.7.1/" + FILE, Update.PAGE + "../../../x/" + FILE,
            Update.PAGE + "v0.7.1/other.jar"}) {
            assertNull(found("v0.7.1", bad, 5, SUM), bad);
        }
        for (String tag : new String[] {null, "", "0.7.1", "v", "v0.7.1-beta", "v../../x", "vv1.0"}) {
            assertNull(found(tag, good, 5, SUM), tag);
        }
        assertNull(found("v0.7.1", good, 5, null));
        assertNull(found("v0.7.1", good, 5, "md5:0a0a"));
        assertNull(found("v0.7.1", good, 0, SUM));
        assertNull(found("v0.7.1", good, 1L << 40, SUM));
    }

    @Test
    void theNewVersionTakesThePlaceOfTheOldOne() throws Exception {
        Files.createDirectories(folder.resolve("backup"));
        Files.writeString(folder.resolve("backup/halation-older.jar"), "older version");
        assertEquals("", swap(sum));
        assertEquals(List.of("another-mod.jar", FILE), mods());
        assertEquals("new version", Files.readString(target));
        assertEquals("not ours", Files.readString(mods.resolve("another-mod.jar")));
        assertEquals("old version", Files.readString(folder.resolve("backup/halation-old.jar")));
        assertFalse(Files.exists(folder.resolve("backup/halation-older.jar")));
        assertFalse(Files.exists(next));
    }

    @Test
    void theNameCanStayTheSame() throws Exception {
        target = old;
        assertEquals("", swap(sum));
        assertEquals(List.of("another-mod.jar", "halation-old.jar"), mods());
        assertEquals("new version", Files.readString(old));
    }

    @Test
    void aWrongFileIsNotPutIn() throws Exception {
        assertFalse(swap("0a".repeat(32)).isEmpty());
        nothingChanged();
    }

    @Test
    void nothingIsOverwrittenOrBroughtBack() throws Exception {
        Files.writeString(target, "someone else's");
        assertFalse(swap(sum).isEmpty());
        assertEquals("someone else's", Files.readString(target));
        Files.delete(target);
        Files.delete(old);
        assertFalse(swap(sum).isEmpty());
        assertEquals(List.of("another-mod.jar"), mods());
    }

    /** A second game can still be open in the same folder. */
    @Test
    @EnabledOnOs(OS.WINDOWS)
    void aFileInUseStays() throws Exception {
        try (RandomAccessFile open = new RandomAccessFile(old.toFile(), "r")) {
            assertEquals('o', open.read());
            assertEquals("the old file is still in use", swap(sum));
        }
        nothingChanged();
        assertTrue(Files.exists(next));
        assertEquals("", swap(sum));
    }

    /** A virus scanner can still be reading what was just fetched. */
    @Test
    @EnabledOnOs(OS.WINDOWS)
    void whatCanNotBeTidiedUpIsNoFailure() throws Exception {
        try (RandomAccessFile open = new RandomAccessFile(next.toFile(), "r")) {
            assertEquals('n', open.read());
            assertEquals("", swap(sum));
        }
        assertEquals(List.of("another-mod.jar", FILE), mods());
        assertEquals("new version", Files.readString(target));
    }

    @Test
    void itWorksAsAProgramOfItsOwn() throws Exception {
        String name = UpdateSwap.class.getName().replace('.', '/') + ".class";
        Path copy = folder.resolve("helper").resolve(name);
        Files.createDirectories(copy.getParent());
        Files.write(copy, UpdateSwap.class.getClassLoader().getResourceAsStream(name).readAllBytes());
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        Process game = new ProcessBuilder(java, "-version").start();
        Path note = folder.resolve("note.txt");
        Process helper = new ProcessBuilder(java, "-cp", folder.resolve("helper").toString(), UpdateSwap.class.getName(),
                "" + game.pid(), old.toString(), next.toString(), target.toString(), folder.resolve("backup").toString(), sum,
                note.toString()).inheritIO().start();
        assertEquals(0, helper.waitFor());
        assertEquals("", Files.readString(note));
        assertEquals("new version", Files.readString(target));
    }
}
