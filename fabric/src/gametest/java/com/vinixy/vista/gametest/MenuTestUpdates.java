package com.vinixy.vista.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.vinixy.vista.core.MenuStyle;
import com.vinixy.vista.core.Updating;
import com.vinixy.vista.core.VistaSettings;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Random;
import java.util.concurrent.Executors;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** Updates from a page on this computer, with everything that can be wrong with one. Nothing is fetched from the internet. */
public final class MenuTestUpdates extends MenuTestMouse {
    private static final String NEW = "99.0.1";
    private static final int PAGE = 0;
    private static final int TAB = 3;
    private static final int PART = 1 << 14;

    private Path folder;
    private volatile byte[] answer = {};
    private volatile int status = 200;
    private volatile byte[] file = {};
    private volatile int pause;
    private String address;
    private String game;
    private String installed;

    @Override
    void use(VistaSettings s) {
        context.getInput().resizeWindow(1920, 1080);
        context.runOnClient(minecraft -> minecraft.options.guiScale().set(4));
        context.waitTicks(20);
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
            server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
            server.createContext("/latest", e -> send(e, answer));
            server.createContext("/files/", e -> send(e, file));
            server.start();
            Path mods = Files.createDirectories(Files.createTempDirectory("halation-test").resolve("mods"));
            Path jar = Files.writeString(mods.resolve("halation.jar"), "the installed version");
            Object[] before = {get("latest"), get("page"), get("jar")};
            try {
                address = "http://127.0.0.1:" + server.getAddress().getPort() + "/files/";
                game = (String) get("game");
                folder = (Path) get("folder");
                installed = (String) get("installed");
                set("latest", address.replace("files/", "latest"));
                set("page", address);
                set("jar", jar);
                page(PAGE);
                tab(TAB);
                all(s);
                check(Files.readString(jar).equals("the installed version"), "the file was changed while the game runs");
            } finally {
                set("latest", before[0]);
                set("page", before[1]);
                set("jar", before[2]);
                state("QUIET");
                s.updates = Updating.OFF;
                server.stop(0);
                Files.delete(jar);
                Files.delete(mods);
                Files.delete(mods.getParent());
            }
        } catch (IOException e) {
            throw new AssertionError(e);
        }
    }

    private void all(VistaSettings s) throws IOException {
        s.updates = Updating.ASK;
        state("QUIET");
        page(installed, mod("vista", installed, game));
        look("NEWEST");
        row("Version");
        picture("updates-newest");
        page("0.0.1", mod("vista", "0.0.1", game));
        look("NEWEST");
        // Versions that are still being tried out are not for everybody.
        page("100.0-beta", mod("vista", "100.0-beta", game));
        look("NEWEST");
        status = 404;
        look("NEWEST");
        status = 403;
        look("FAILED");
        status = 200;
        for (String broken : List.of("", "{}", "[]", "<html>", "{\"tag_name\": \"v" + NEW + "\", \"assets\": [{}]}")) {
            answer = broken.getBytes(StandardCharsets.UTF_8);
            look(broken.endsWith("[{}]}") ? "NEWEST" : "FAILED");
        }
        picture("updates-failed");

        // What was fetched is not what it should be.
        String other = game.equals("1.21.11") ? "26.3" : "1.21.11";
        bad("for another game", mod("vista", NEW, other));
        bad("another mod", mod("sodium", NEW, game));
        bad("another version", mod("vista", "1.0", game));
        bad("not a mod", "just text".getBytes(StandardCharsets.UTF_8));
        page(NEW, mod("vista", NEW, game));
        byte[] right = file;
        look("FOUND");
        file = right.clone();
        file[file.length / 2] ^= 1;
        press("FAILED", "a damaged file");
        file = new byte[right.length + PART];
        press("FAILED", "a file that is too large");
        check(jars().isEmpty(), "a wrong file stayed: " + jars());

        // An update with a question first.
        page(NEW, mod("vista", NEW, game));
        look("FOUND");
        context.waitTicks(20);
        picture("updates-found");
        check(jars().isEmpty(), "it was fetched without a question");
        pause = 60;
        button();
        until("LOADING");
        context.waitTicks(6);
        context.takeScreenshot("menu-updates-loading");
        until("READY");
        pause = 0;
        context.waitTicks(20);
        picture("updates-ready");
        check(jars().equals(List.of("halation-mc" + game + "-" + NEW + ".jar")), "in the folder: " + jars());
        check(Files.exists(folder.resolve("helper/com/vinixy/vista/core/UpdateSwap.class")), "the helper is missing");
        // One that could not be put in is tried again, without a second download.
        right = file;
        file = new byte[0];
        look("READY");
        file = right;
        chip("Get new versions", "Off");
        check(state().equals("FOUND") && s.updates == Updating.OFF && jars().isEmpty(), "off, but " + state() + jars());
        pause = 60;
        button();
        until("LOADING");
        chip("Get new versions", "Off");
        until("FOUND");
        check(jars().isEmpty(), "switched off during the download, but there is " + jars());
        pause = 0;

        chip("Get new versions", "By itself");
        until("READY");
        check(s.updates == Updating.AUTO, "not by itself");
        row("Get new versions");
        picture("updates-auto");
        page(installed, mod("vista", installed, game));
        state("QUIET");
        look("NEWEST");
        check(jars().isEmpty(), "an old file stayed: " + jars());

        notices(s);
        reopen(s, MenuStyle.WINDOW, "Window");
        type("updates");
        press("Feature:Updates");
        picture("updates-window");
        press("back");
        s.menu = MenuStyle.STAGE;
    }

    /** What is said in the corner while no menu is open. */
    private void notices(VistaSettings s) throws IOException {
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitForScreen(null);
        page(NEW, mod("vista", NEW, game));
        s.updates = Updating.ASK;
        run("look");
        until("FOUND");
        context.waitTicks(20);
        picture("updates-notice-out");
        run("press");
        until("READY");
        context.waitTicks(20);
        picture("updates-notice-ready");
        Files.writeString(folder.resolve("last.txt"), "");
        run("news");
        context.waitTicks(20);
        picture("updates-notice-done");
        Files.writeString(folder.resolve("last.txt"), "the old file is still in use");
        run("news");
        context.waitTicks(20);
        picture("updates-notice-not");
        check(!Files.exists(folder.resolve("last.txt")), "it would say so every time");
        s.updates = Updating.OFF;
        page(installed, mod("vista", installed, game));
        run("look");
        until("NEWEST");
    }

    private void bad(String what, byte[] jar) throws IOException {
        page(NEW, jar);
        look("FOUND");
        press("FAILED", what);
        check(jars().isEmpty(), what + " stayed: " + jars());
    }

    private void look(String expected) {
        set("update", null);
        state("QUIET");
        press(expected, new String(answer, StandardCharsets.UTF_8));
    }

    private void press(String expected, String why) {
        button();
        String now = until("NEWEST", "FOUND", "READY", "FAILED");
        check(now.equals(expected), now + " instead of " + expected + " for " + why);
    }

    private void button() {
        int[] at = row("Version");
        click(at[0] + at[2] - 30, at[1] + 17);
    }

    private String until(String... any) {
        long end = System.nanoTime() + 20_000_000_000L;
        while (System.nanoTime() < end) {
            String now = state();
            if (List.of(any).contains(now)) {
                return now;
            }
            context.waitTick();
        }
        throw new AssertionError("still " + state() + " instead of " + String.join(" or ", any));
    }

    private List<String> jars() throws IOException {
        if (!Files.exists(folder)) {
            return List.of();
        }
        try (Stream<Path> files = Files.list(folder)) {
            return files.map(p -> p.getFileName().toString()).filter(n -> n.startsWith("halation")).toList();
        }
    }

    // The page

    private void page(String version, byte[] jar) {
        String name = "halation-mc" + game + "-" + version + ".jar";
        file = jar;
        answer = """
                {"tag_name": "v%1$s", "assets": [{"name": "notes.txt", "digest": null}, {"name": "%2$s", "size": %3$d,
                "digest": "sha256:%4$s", "browser_download_url": "%5$sv%1$s/%2$s"}]}
                """.formatted(version, name, jar.length, sum(jar), address).getBytes(StandardCharsets.UTF_8);
    }

    private void send(HttpExchange e, byte[] body) throws IOException {
        e.sendResponseHeaders(status, body.length == 0 ? -1 : body.length);
        try (OutputStream out = e.getResponseBody()) {
            for (int i = 0; i < body.length; i += PART) {
                out.write(body, i, Math.min(PART, body.length - i));
                out.flush();
                Thread.sleep(pause);
            }
        } catch (InterruptedException stopped) {
            Thread.currentThread().interrupt();
        }
    }

    private static byte[] mod(String id, String version, String game) throws IOException {
        ByteArrayOutputStream all = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(all)) {
            zip.putNextEntry(new ZipEntry("fabric.mod.json"));
            zip.write("""
                    {"id": "%s", "version": "%s", "depends": {"minecraft": "~%s", "java": [">=21"], "fabric-api": "*"}}
                    """.formatted(id, version, game).getBytes(StandardCharsets.UTF_8));
            // Something that does not get smaller, so that there is something to fetch.
            byte[] rest = new byte[40 * PART];
            new Random(7).nextBytes(rest);
            zip.putNextEntry(new ZipEntry("rest"));
            zip.write(rest);
        }
        return all.toByteArray();
    }

    private static String sum(byte[] of) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(of));
        } catch (NoSuchAlgorithmException e) {
            throw new AssertionError(e);
        }
    }

    // The parts of the mod that are not public

    private static Field field(String name) throws ReflectiveOperationException {
        Field f = Class.forName("com.vinixy.vista.fabric.Updates").getDeclaredField(name);
        f.setAccessible(true);
        return f;
    }

    private static Object get(String name) {
        try {
            return field(name).get(null);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static void set(String name, Object value) {
        try {
            field(name).set(null, value);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private void run(String name) {
        context.runOnClient(minecraft -> {
            try {
                Method m = Class.forName("com.vinixy.vista.fabric.Updates").getDeclaredMethod(name);
                m.setAccessible(true);
                m.invoke(null);
            } catch (ReflectiveOperationException e) {
                throw new AssertionError(e);
            }
        });
    }

    private static String state() {
        return get("state").toString();
    }

    private static void state(String name) {
        try {
            for (Object value : field("state").getType().getEnumConstants()) {
                if (value.toString().equals(name)) {
                    set("state", value);
                }
            }
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }
}
