package com.vinixy.vista.fabric;

import com.vinixy.vista.core.OutfitCode;
import com.vinixy.vista.core.OutfitServer;
import com.vinixy.vista.core.Share;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.GeneralSecurityException;
import java.time.Duration;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.ProfileKeyPair;
import net.minecraft.world.entity.player.ProfilePublicKey;

/**
 * Swaps outfits with other players over Halation's own server, on whatever Minecraft server they meet. The Minecraft
 * server hears nothing of it. Nothing is sent before the player switches it on, and nothing in a world for one.
 */
public final class OutfitShare {
    /** What the menu says about it. */
    enum State {
        CLOSED, RESTING, REACHED, AWAY, REFUSED
    }

    /** Time to click through a shelf without telling everyone about each piece. */
    private static final long PAUSE = 1000;
    private static final int EVERY = 5;
    /** How often to ask what the others wear, and how soon when somebody new is around. */
    private static final long AGAIN = 20_000;
    private static final long SOON = 3000;
    /** Longer after every failure, so that a server in trouble is left alone. */
    private static final long REST = 30_000;
    private static final int MOST_DOUBLED = 5;

    /** Where the server is. Only tests look elsewhere. */
    static String address = OutfitServer.ADDRESS;

    private static final ExecutorService LINE = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "Halation outfits");
        t.setDaemon(true);
        return t;
    });
    private static HttpClient client;

    private static State state = State.RESTING;
    private static boolean busy;
    private static int failures;
    private static long restUntil;
    /** The game has no key from Mojang, or the server does not take it. The others can be seen all the same. */
    private static boolean refused;
    private static long tellAfter;
    private static int ticks;
    /** Counts the worlds, so that an answer for the last one is not used in this one. */
    private static int world;

    /** The login, and whose it is: some players change their account while the game runs. */
    private static volatile String pass;
    private static UUID account;
    /** What the server was told last, or null when nothing was said yet since the game was started. */
    private static String told;
    private static String wanted = "";
    private static long wantedSince;
    private static boolean left;
    /** "left" was only set for the errand that is running, so nothing is there if Mojang says no. */
    private static boolean first;
    private static final Set<UUID> ASKED = new HashSet<>();
    private static long asked;

    /** Something to do away from the game's own thread. What it gives back is done there again. */
    interface Errand {
        Runnable run() throws IOException, InterruptedException, GeneralSecurityException;
    }

    /** The server is there but does not take what was sent. */
    private static final class Refused extends IOException {
        final int code;

        Refused(int code) {
            super("the cosmetics server answered " + code);
            this.code = code;
        }
    }

    private OutfitShare() {
    }

    static State state() {
        return address.isEmpty() ? State.CLOSED : refused && VistaClient.settings().share.mine ? State.REFUSED : state;
    }

    static void register() {
        ClientPlayConnectionEvents.JOIN.register((handler, sender, minecraft) -> minecraft.execute(OutfitShare::forget));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, minecraft) -> minecraft.execute(OutfitShare::forget));
        ClientTickEvents.END_CLIENT_TICK.register(OutfitShare::tick);
    }

    private static void forget() {
        world++;
        ASKED.clear();
        asked = Util.getMillis() - AGAIN;
        Guests.clear();
    }

    private static void tick(Minecraft minecraft) {
        if (address.isEmpty() || ++ticks % EVERY != 0) {
            return;
        }
        Share s = VistaClient.settings().share;
        // A saved slot that is put on may not know that something is still on the server.
        left |= s.left;
        s.left = left;
        if (!minecraft.getUser().getProfileId().equals(account)) {
            account = minecraft.getUser().getProfileId();
            pass = null;
            told = null;
            refused = false;
            tellAfter = 0;
        }
        boolean together = minecraft.level != null && minecraft.player != null
                && (!minecraft.hasSingleplayerServer() || minecraft.getSingleplayerServer().isPublished());
        if (!ASKED.isEmpty() && !s.others) {
            forget();
        }
        String now = s.mine ? OutfitCode.write(VistaClient.settings().visuals) : "";
        long time = Util.getMillis();
        if (!now.equals(wanted)) {
            wanted = now;
            wantedSince = time;
        }
        if (busy || Plus.next(minecraft, time) || time < restUntil) {
            return;
        }
        // Someone who shares nothing is not even mentioned to the server.
        boolean news = now.isEmpty() ? left : together && !now.equals(told);
        if (news && time - wantedSince >= PAUSE && time >= tellAfter) {
            tell(minecraft, now);
        } else if (s.others && together) {
            look(minecraft, time);
        }
    }

    private static void tell(Minecraft minecraft, String outfit) {
        UUID who = minecraft.getUser().getProfileId();
        if (!outfit.isEmpty() && !left) {
            first = true;
            left(true);
        }
        start(minecraft, () -> {
            fine(signed(minecraft, who, "PUT", "/mine", outfit), 204);
            return () -> {
                told = outfit;
                refused = false;
                first = false;
                failures = 0;
                if (outfit.isEmpty()) {
                    left(false);
                }
            };
        }, OutfitShare::refuse, OutfitShare::later);
    }

    /** Asks as this player, and logs in first where that is needed. */
    static HttpResponse<String> signed(Minecraft minecraft, UUID who, String method, String path, String text)
            throws IOException, InterruptedException, GeneralSecurityException {
        boolean fresh = pass == null;
        if (fresh) {
            pass = login(minecraft, who);
        }
        HttpResponse<String> answer = ask(method, path, text, pass);
        if (answer.statusCode() == 401 && !fresh) {
            pass = login(minecraft, who);
            answer = ask(method, path, text, pass);
        }
        return answer;
    }

    /** With the key that the game has from Mojang for the chat of Minecraft servers. */
    private static String login(Minecraft minecraft, UUID who) throws IOException, InterruptedException, GeneralSecurityException {
        ProfileKeyPair keys;
        try {
            keys = minecraft.submit(() -> minecraft.getProfileKeyPairManager().prepareKeyPair())
                    .thenCompose(Function.identity()).get(20, TimeUnit.SECONDS)
                    .orElseThrow(() -> new GeneralSecurityException("the game has no key"));
        } catch (ExecutionException | TimeoutException e) {
            throw new IOException("no key came", e);
        }
        String hello = fine(ask("GET", "/hello", null, null), 200);
        if (!OutfitServer.fits(hello)) {
            throw new IOException("no greeting");
        }
        ProfilePublicKey.Data known = keys.publicKey().data();
        String proof = OutfitServer.proof(who, known.expiresAt(), known.key(), known.keySignature(), keys.privateKey(), hello);
        String mine = fine(ask("POST", "/login", proof, null), 200);
        if (!OutfitServer.fits(mine)) {
            throw new IOException("no login");
        }
        return mine;
    }

    private static void look(Minecraft minecraft, long time) {
        List<UUID> near = minecraft.level.players().stream().filter(p -> p != minecraft.player)
                .sorted(Comparator.comparingDouble(p -> p.distanceToSqr(minecraft.player))).limit(OutfitServer.MOST)
                .map(AbstractClientPlayer::getUUID).toList();
        if (near.isEmpty() || time - asked < (ASKED.containsAll(near) ? AGAIN : SOON)) {
            return;
        }
        asked = time;
        int here = world;
        String starts = near.stream().map(OutfitServer::start).distinct().sorted().collect(Collectors.joining(" "));
        start(minecraft, () -> {
            Map<UUID, String> found = OutfitServer.read(fine(ask("POST", "/see", starts, null), 200));
            return () -> {
                failures = 0;
                if (here == world && VistaClient.settings().share.others) {
                    ASKED.addAll(near);
                    near.forEach(who -> Guests.news(who, found.getOrDefault(who, "")));
                }
            };
        }, OutfitShare::refuse, OutfitShare::later);
    }

    /** refused runs when Mojang or the server does not take the login, failed when nothing came of it. */
    static void start(Minecraft minecraft, Errand errand, Runnable refused, Runnable failed) {
        busy = true;
        LINE.execute(() -> {
            // Whatever goes wrong, the next errand has to be let through again.
            Runnable then = failed;
            try {
                then = errand.run();
            } catch (Refused e) {
                then = e.code == 403 ? refused : failed;
            } catch (GeneralSecurityException e) {
                then = refused;
            } catch (IOException e) {
                VistaClient.LOGGER.debug("The cosmetics server was not reached", e);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                Runnable after = then;
                minecraft.execute(() -> {
                    busy = false;
                    state = after == failed ? state : State.REACHED;
                    after.run();
                });
            }
        });
    }

    private static void left(boolean there) {
        left = VistaClient.settings().share.left = there;
        VistaClient.save();
    }

    private static void later() {
        // It may have arrived all the same.
        first = false;
        state = State.AWAY;
        restUntil = Util.getMillis() + (REST << Math.min(failures++, MOST_DOUBLED));
    }

    private static void refuse() {
        refused = true;
        if (first) {
            first = false;
            left(false);
        }
        tellAfter = Util.getMillis() + (REST << MOST_DOUBLED);
    }

    private static HttpResponse<String> ask(String method, String path, String text, String login)
            throws IOException, InterruptedException {
        if (client == null) {
            client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
        }
        HttpRequest.Builder question = HttpRequest.newBuilder(URI.create(address + path)).timeout(Duration.ofSeconds(15))
                .header("User-Agent", "Halation")
                .method(method, text == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(text));
        if (login != null) {
            question.header("Authorization", "Bearer " + login);
        }
        return client.send(question.build(), HttpResponse.BodyHandlers.ofString());
    }

    static String fine(HttpResponse<String> answer, int expected) throws Refused {
        if (answer.statusCode() != expected) {
            throw new Refused(answer.statusCode());
        }
        return answer.body();
    }
}
