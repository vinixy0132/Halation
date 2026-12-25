package com.vinixy.vista.fabric;

import com.vinixy.vista.core.TexturePack;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.repository.PackRepository;

/** Fetches texture packs from Modrinth and switches them on and off. One of them is on at a time. */
final class TexturePacks {
    enum State {
        MISSING, LOADING, FAILED, READY, ON
    }

    private static final class Load {
        volatile long bytes;
        volatile boolean failed;
    }

    private static final Map<TexturePack, Load> LOADS = new ConcurrentHashMap<>();
    /** The one that was asked for last is switched on when it is there. */
    private static TexturePack wanted;

    private TexturePacks() {
    }

    private static String id(TexturePack pack) {
        return "file/" + pack.file();
    }

    static State state(TexturePack pack) {
        Load load = LOADS.get(pack);
        if (load != null) {
            return load.failed ? State.FAILED : State.LOADING;
        }
        PackRepository all = Minecraft.getInstance().getResourcePackRepository();
        return all.getSelectedIds().contains(id(pack)) ? State.ON : all.isAvailable(id(pack)) ? State.READY : State.MISSING;
    }

    /** How much of it is here, from 0 to 1. */
    static double part(TexturePack pack) {
        Load load = LOADS.get(pack);
        return load == null ? 0 : Math.min(1, (double) load.bytes / pack.bytes);
    }

    static void press(TexturePack pack) {
        switch (state(pack)) {
            case ON -> {
                wanted = null;
                select(null);
            }
            case READY -> {
                // Someone may have tidied up the folder since the game looked into it.
                if (Files.exists(Minecraft.getInstance().getResourcePackDirectory().resolve(pack.file()))) {
                    wanted = pack;
                    select(pack);
                } else {
                    fetch(pack);
                }
            }
            case LOADING -> wanted = pack;
            case MISSING, FAILED -> fetch(pack);
        }
    }

    private static void fetch(TexturePack pack) {
        Minecraft minecraft = Minecraft.getInstance();
        Path folder = minecraft.getResourcePackDirectory();
        Load load = new Load();
        LOADS.put(pack, load);
        wanted = pack;
        Thread.ofVirtual().name("Halation texture pack").start(() -> {
            try {
                Files.createDirectories(folder);
                download(pack, folder, load);
                minecraft.execute(() -> {
                    LOADS.remove(pack);
                    minecraft.getResourcePackRepository().reload();
                    if (wanted == pack) {
                        select(pack);
                    }
                });
            } catch (IOException | NoSuchAlgorithmException e) {
                VistaClient.LOGGER.warn("Could not fetch {}: {}", pack.title, e.toString());
                load.failed = true;
            } catch (InterruptedException e) {
                load.failed = true;
                Thread.currentThread().interrupt();
            }
        });
    }

    private static void download(TexturePack pack, Path folder, Load load)
            throws IOException, InterruptedException, NoSuchAlgorithmException {
        Path half = Files.createTempFile(folder, "halation", ".part");
        try (HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10))
                .followRedirects(HttpClient.Redirect.NORMAL).build()) {
            HttpResponse<InputStream> answer = client.send(HttpRequest.newBuilder(pack.address())
                    .header("User-Agent", "Halation (Minecraft mod)").build(), HttpResponse.BodyHandlers.ofInputStream());
            MessageDigest sum = MessageDigest.getInstance("SHA-512");
            try (InputStream in = new DigestInputStream(answer.body(), sum); OutputStream out = Files.newOutputStream(half)) {
                if (answer.statusCode() != 200) {
                    throw new IOException("the site answered " + answer.statusCode());
                }
                byte[] some = new byte[1 << 16];
                for (int n = in.read(some); n >= 0; n = in.read(some)) {
                    load.bytes += n;
                    if (load.bytes > pack.bytes) {
                        throw new IOException("the file is too large");
                    }
                    out.write(some, 0, n);
                }
            }
            if (!HexFormat.of().formatHex(sum.digest()).equals(pack.sha512)) {
                throw new IOException("this is not the file that was tried");
            }
            Files.move(half, folder.resolve(pack.file()), StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(half);
        }
    }

    /** Your other packs stay as they are. The new one lies on top of them. */
    private static void select(TexturePack pack) {
        Minecraft minecraft = Minecraft.getInstance();
        PackRepository all = minecraft.getResourcePackRepository();
        List<String> ours = Arrays.stream(TexturePack.values()).map(TexturePacks::id).toList();
        List<String> ids = new ArrayList<>(all.getSelectedIds());
        ids.removeAll(ours);
        if (pack != null) {
            ids.add(id(pack));
        }
        all.setSelected(ids);
        // This saves the choice and loads everything again.
        minecraft.options.updateResourcePacks(all);
    }
}
