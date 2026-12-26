package com.vinixy.vista.fabric;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.vinixy.vista.core.MenuStyle;
import com.vinixy.vista.core.Update;
import com.vinixy.vista.core.UpdateSwap;
import com.vinixy.vista.core.Updating;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.VersionParsingException;
import net.fabricmc.loader.api.metadata.ModOrigin;
import net.fabricmc.loader.api.metadata.version.VersionPredicate;
import net.minecraft.client.Minecraft;

/**
 * Looks for a newer version of the mod on its page, fetches it, and has it put into the mods folder once the game is closed.
 * Nothing about the player is sent, and no other file in the mods folder is touched.
 */
final class Updates {
    enum State {
        QUIET, LOOKING, NEWEST, FOUND, LOADING, READY, FAILED
    }

    private static final String MOD = "vista";
    private static final int TRIES = 20;

    /** Where to look. Only tests look elsewhere. */
    static String latest = Update.LATEST;
    static String page = Update.PAGE;

    private static String installed = "";
    /** The version of the game that this jar was made for. */
    private static String game = "";
    /** Some launchers have one config folder for all versions of the game, so each version has a folder of its own in it. */
    private static Path folder;
    /** The mod's own file, or null when it does not lie in a mods folder. */
    private static Path jar;
    private static volatile State state = State.QUIET;
    private static volatile Update update;
    private static volatile long bytes;
    /** False when updates were switched off while one was being fetched. */
    private static volatile boolean wanted;

    private Updates() {
    }

    static void register() {
        ModContainer mod = FabricLoader.getInstance().getModContainer(MOD).orElseThrow();
        installed = mod.getMetadata().getVersion().getFriendlyString();
        game = mod.getMetadata().getCustomValue("vista:game").getAsString();
        folder = FabricLoader.getInstance().getConfigDir().resolve("vista/updates").resolve(game);
        jar = file(mod.getOrigin());
        ClientLifecycleEvents.CLIENT_STARTED.register(minecraft -> {
            if (jar != null) {
                news();
                if (VistaClient.settings().updates != Updating.OFF) {
                    look();
                }
            }
        });
        Runtime.getRuntime().addShutdownHook(new Thread(Updates::install, "Halation update"));
    }

    private static Path file(ModOrigin origin) {
        if (origin.getKind() != ModOrigin.Kind.PATH || origin.getPaths().size() != 1) {
            return null;
        }
        Path file = origin.getPaths().getFirst().toAbsolutePath();
        // A launcher can choose a folder with another name.
        String chosen = System.getProperty("fabric.modsFolder");
        boolean mods = file.getParent().endsWith("mods")
                || chosen != null && file.getParent().equals(Path.of(chosen).toAbsolutePath().normalize());
        return mods && Files.isRegularFile(file) && file.toString().endsWith(".jar") ? file : null;
    }

    static State state() {
        return state;
    }

    static boolean possible() {
        return jar != null;
    }

    static String installed() {
        return installed;
    }

    /** The version that was found, if there is one. */
    static String found() {
        Update u = update;
        return u == null ? "" : u.version();
    }

    /** For a menu with room for a few words only. */
    static String brief() {
        return state == State.FOUND ? found() + " is out" : installed;
    }

    /** How much of it is here, from 0 to 1. */
    static double part() {
        Update u = update;
        return u == null ? 0 : Math.min(1, (double) bytes / u.bytes());
    }

    static void mode(Updating mode) {
        VistaClient.settings().updates = mode;
        wanted = mode != Updating.OFF;
        if (mode == Updating.OFF && state == State.READY) {
            UpdateSwap.remove(folder.resolve(update.file()), 1);
            state = State.FOUND;
        } else if (mode == Updating.AUTO && state == State.FOUND) {
            fetch();
        } else if (mode != Updating.OFF && state == State.QUIET && jar != null) {
            look();
        }
    }

    /** The button in the menu. */
    static void press() {
        switch (state) {
            case QUIET, NEWEST -> look();
            case FOUND -> fetch();
            case FAILED -> {
                if (update == null) {
                    look();
                } else {
                    fetch();
                }
            }
            case LOOKING, LOADING, READY -> {
            }
        }
    }

    private interface Work {
        void run() throws IOException, InterruptedException, NoSuchAlgorithmException;
    }

    private static void start(State during, Work work) {
        state = during;
        Thread.ofVirtual().name("Halation update").start(() -> {
            try {
                work.run();
            } catch (IOException | NoSuchAlgorithmException | RuntimeException e) {
                // What the page answers can be anything, and the menu must not wait for ever.
                VistaClient.LOGGER.warn("No update: {}", e.toString());
                state = State.FAILED;
            } catch (InterruptedException e) {
                state = State.FAILED;
                Thread.currentThread().interrupt();
            }
        });
    }

    private static void look() {
        update = null;
        start(State.LOOKING, () -> {
            Update newest = newest();
            if (newest == null || !newest.newerThan(installed)) {
                clear(null);
                state = State.NEWEST;
                return;
            }
            update = newest;
            if (VistaClient.settings().updates == Updating.AUTO || Files.exists(folder.resolve(newest.file()))) {
                fetch();
            } else {
                state = State.FOUND;
                String place = VistaClient.settings().menu == MenuStyle.STAGE ? "Themes" : "World";
                say("Halation " + newest.version() + " is out", "Get it in the menu under " + place + ", Updates");
            }
        });
    }

    private static Update newest() throws IOException, InterruptedException {
        try (HttpClient client = client()) {
            HttpResponse<String> answer = client.send(request(latest).header("Accept", "application/vnd.github+json").build(),
                    HttpResponse.BodyHandlers.ofString());
            if (answer.statusCode() == 404) {
                // Nothing has been published yet.
                return null;
            }
            if (answer.statusCode() != 200) {
                throw new IOException("the page answered " + answer.statusCode());
            }
            JsonObject release = JsonParser.parseString(answer.body()).getAsJsonObject();
            String version = Update.version(text(release, "tag_name"));
            String file = Update.file(game, version);
            for (JsonElement e : release.getAsJsonArray("assets")) {
                JsonObject asset = e.getAsJsonObject();
                if (file.equals(text(asset, "name"))) {
                    return Update.of(version, file, text(asset, "browser_download_url"), asset.get("size").getAsLong(),
                            text(asset, "digest"), page);
                }
            }
            return null;
        }
    }

    private static String text(JsonObject from, String name) {
        JsonElement value = from.get(name);
        return value == null || value.isJsonNull() ? null : value.getAsString();
    }

    private static HttpClient client() {
        return HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).followRedirects(HttpClient.Redirect.NORMAL).build();
    }

    private static HttpRequest.Builder request(String address) {
        return HttpRequest.newBuilder(URI.create(address)).timeout(Duration.ofSeconds(20))
                .header("User-Agent", "Halation (Minecraft mod)");
    }

    private static void fetch() {
        Update next = update;
        bytes = 0;
        wanted = true;
        start(State.LOADING, () -> {
            Files.createDirectories(folder);
            Path file = folder.resolve(next.file());
            clear(file);
            if (!Files.exists(file) || !sum(file).equals(next.sha256())) {
                download(next, file);
            }
            try {
                check(file, next.version());
            } catch (IOException | RuntimeException e) {
                // A file that lies there is taken for one that was asked for.
                UpdateSwap.remove(file, TRIES);
                throw e;
            }
            helper();
            if (!wanted) {
                UpdateSwap.remove(file, TRIES);
                state = State.FOUND;
                return;
            }
            state = State.READY;
            VistaClient.LOGGER.info("Halation {} is fetched and checked", next.version());
            say("Halation " + next.version() + " is ready", "It is put in when you close the game");
        });
    }

    private static void download(Update next, Path file) throws IOException, InterruptedException, NoSuchAlgorithmException {
        Path half = Files.createTempFile(folder, "halation", ".part");
        try (HttpClient client = client()) {
            HttpResponse<InputStream> answer = client.send(request(next.address()).build(),
                    HttpResponse.BodyHandlers.ofInputStream());
            MessageDigest sum = MessageDigest.getInstance("SHA-256");
            try (InputStream in = new DigestInputStream(answer.body(), sum); OutputStream out = Files.newOutputStream(half)) {
                if (answer.statusCode() != 200) {
                    throw new IOException("the page answered " + answer.statusCode());
                }
                byte[] some = new byte[1 << 16];
                for (int n = in.read(some); n >= 0; n = in.read(some)) {
                    bytes += n;
                    if (bytes > next.bytes()) {
                        throw new IOException("the file is too large");
                    }
                    out.write(some, 0, n);
                }
            }
            if (!HexFormat.of().formatHex(sum.digest()).equals(next.sha256())) {
                throw new IOException("the checksum is wrong");
            }
            if (!UpdateSwap.moved(half, file, TRIES)) {
                throw new IOException("the file is in use");
            }
        } finally {
            UpdateSwap.remove(half, TRIES);
        }
    }

    private static String sum(Path file) throws IOException, NoSuchAlgorithmException {
        MessageDigest sum = MessageDigest.getInstance("SHA-256");
        try (InputStream in = new DigestInputStream(Files.newInputStream(file), sum)) {
            in.transferTo(OutputStream.nullOutputStream());
        }
        return HexFormat.of().formatHex(sum.digest());
    }

    /** A version that needs another game, loader or Java would keep the game from starting. */
    private static void check(Path file, String version) throws IOException {
        JsonObject about;
        try (ZipFile zip = new ZipFile(file.toFile())) {
            ZipEntry entry = zip.getEntry("fabric.mod.json");
            if (entry == null) {
                throw new IOException("the file is not a mod");
            }
            about = JsonParser.parseString(new String(zip.getInputStream(entry).readAllBytes(), StandardCharsets.UTF_8))
                    .getAsJsonObject();
        }
        if (!about.get("id").getAsString().equals(MOD) || !about.get("version").getAsString().equals(version)) {
            throw new IOException("the file is another mod or version");
        }
        for (Map.Entry<String, JsonElement> need : about.getAsJsonObject("depends").entrySet()) {
            ModContainer there = FabricLoader.getInstance().getModContainer(need.getKey()).orElse(null);
            List<String> any = new ArrayList<>();
            if (need.getValue().isJsonArray()) {
                need.getValue().getAsJsonArray().forEach(e -> any.add(e.getAsString()));
            } else {
                any.add(need.getValue().getAsString());
            }
            try {
                if (there == null || VersionPredicate.parse(any).stream()
                        .noneMatch(p -> p.test(there.getMetadata().getVersion()))) {
                    throw new IOException("it needs " + need.getKey() + " " + String.join(" or ", any));
                }
            } catch (VersionParsingException e) {
                throw new IOException("it does not say what it needs", e);
            }
        }
    }

    /** Removes what was fetched for an earlier version. */
    private static void clear(Path keep) throws IOException {
        if (!Files.isDirectory(folder)) {
            return;
        }
        try (DirectoryStream<Path> all = Files.newDirectoryStream(folder, "halation*.{jar,part}")) {
            for (Path file : all) {
                if (!file.equals(keep)) {
                    UpdateSwap.remove(file, 1);
                }
            }
        }
    }

    /** The part that works after the game is closed can not run from the file that it replaces. */
    private static void helper() throws IOException {
        String name = UpdateSwap.class.getName().replace('.', '/') + ".class";
        Path copy = folder.resolve("helper").resolve(name);
        Files.createDirectories(copy.getParent());
        try (InputStream in = UpdateSwap.class.getClassLoader().getResourceAsStream(name)) {
            if (in == null) {
                throw new IOException("the helper is missing");
            }
            Files.copy(in, copy, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static void install() {
        Update ready = update;
        if (state != State.READY || ready == null) {
            return;
        }
        boolean windows = System.getProperty("os.name").toLowerCase(Locale.ROOT).startsWith("windows");
        // javaw opens no black window.
        String java = Path.of(System.getProperty("java.home"), "bin", windows ? "javaw.exe" : "java").toString();
        try {
            new ProcessBuilder(java, "-cp", folder.resolve("helper").toAbsolutePath().toString(), UpdateSwap.class.getName(),
                    Long.toString(ProcessHandle.current().pid()), jar.toString(),
                    folder.resolve(ready.file()).toAbsolutePath().toString(), jar.resolveSibling(ready.file()).toString(),
                    folder.resolve("backup").toAbsolutePath().toString(), ready.sha256(), note().toAbsolutePath().toString())
                    .directory(folder.toFile()).redirectOutput(ProcessBuilder.Redirect.DISCARD)
                    .redirectError(ProcessBuilder.Redirect.DISCARD).start();
        } catch (IOException e) {
            VistaClient.LOGGER.warn("Could not start the update", e);
        }
    }

    private static Path note() {
        return folder.resolve("last.txt");
    }

    /** Tells how the last update went, once. */
    private static void news() {
        Path note = note();
        if (!Files.exists(note)) {
            return;
        }
        try {
            String wrong = Files.readString(note);
            Files.delete(note);
            if (wrong.isEmpty()) {
                VistaClient.LOGGER.info("Halation was updated to {}", installed);
                say("Halation was updated", "You now have version " + installed);
            } else {
                VistaClient.LOGGER.warn("The update was not put in: {}", wrong);
                say("Halation was not updated", "The old version is still there");
            }
        } catch (IOException e) {
            VistaClient.LOGGER.warn("Could not read {}", note, e);
        }
    }

    private static void say(String title, String text) {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.execute(() -> {
            // The menu says it itself, and a notice would lie on top of the button.
            if (!VistaClient.ours(minecraft.gui.screen())) {
                MenuNotice.show(minecraft.gui.toastManager(), title, text);
            }
        });
    }
}
