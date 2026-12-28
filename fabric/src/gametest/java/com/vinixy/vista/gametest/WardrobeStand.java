package com.vinixy.vista.gametest;

import com.sun.net.httpserver.HttpServer;
import com.vinixy.vista.core.Share;
import com.vinixy.vista.fabric.OutfitShare;
import com.vinixy.vista.fabric.VistaClient;
import java.io.IOException;
import java.lang.reflect.Field;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;

/** Stands in for the cosmetics server in tests. The player counts as logged in, because Mojang knows no test player. */
final class WardrobeStand implements AutoCloseable {
    static final String PASS = "test.1.0";
    final Map<UUID, String> outfits = new ConcurrentHashMap<>();
    /** Every question that came, such as "PUT /mine head=CROWN". */
    final List<String> heard = new CopyOnWriteArrayList<>();
    /** What it says about Halation Plus: "none", "linked" or "plus". */
    volatile String plus = "none";
    static final String CODE = "HK7WQ2MX";
    /** What it answers instead of doing its work, or 0. */
    volatile int broken;
    private final HttpServer server;

    WardrobeStand(ClientGameTestContext context) throws IOException {
        UUID me = context.computeOnClient(mc -> mc.getUser().getProfileId());
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", q -> {
            String text = new String(q.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            String path = q.getRequestURI().getPath();
            heard.add(q.getRequestMethod() + " " + path + " " + text);
            byte[] answer = {};
            int code = broken != 0 ? broken : 404;
            if (broken == 0 && path.equals("/see")) {
                code = 200;
                StringBuilder all = new StringBuilder();
                outfits.forEach((who, words) -> {
                    if (List.of(text.split(" ")).contains(who.toString().substring(0, 2))) {
                        all.append(who.toString().replace("-", "")).append(' ').append(words).append('\n');
                    }
                });
                answer = all.toString().getBytes(StandardCharsets.UTF_8);
            } else if (broken == 0 && path.equals("/mine")) {
                boolean known = ("Bearer " + PASS).equals(q.getRequestHeaders().getFirst("Authorization"));
                code = known ? 204 : 401;
                if (known && text.isEmpty()) {
                    outfits.remove(me);
                } else if (known) {
                    outfits.put(me, text);
                }
            }
            if (broken == 0 && List.of("/plus", "/code", "/link").contains(path)) {
                code = !("Bearer " + PASS).equals(q.getRequestHeaders().getFirst("Authorization")) ? 401 : path.equals("/link") ? 204 : 200;
                plus = path.equals("/link") ? "none" : plus;
                answer = (path.equals("/plus") ? plus : path.equals("/code") ? CODE : "").getBytes(StandardCharsets.UTF_8);
            }
            q.sendResponseHeaders(code, answer.length == 0 ? -1 : answer.length);
            q.getResponseBody().write(answer);
            q.close();
        });
        server.start();
        context.runOnClient(mc -> {
            set("account", me);
            set("pass", PASS);
            set("address", "http://127.0.0.1:" + server.getAddress().getPort());
        });
    }

    /** Makes the player a member without asking anybody. */
    static void join(Minecraft mc, boolean member) {
        Share share = VistaClient.settings().share;
        share.link = member ? mc.getUser().getProfileId().toString().replace("-", "") : "";
        share.plus = member;
    }

    /** The game takes its world for one that friends can join. No port is opened, or Windows would ask about it. */
    static void open(Minecraft mc) {
        try {
            for (Field f : IntegratedServer.class.getDeclaredFields()) {
                f.setAccessible(true);
                if (f.getName().equals("multiplayerScope")) {
                    Object[] scopes = f.getType().getEnumConstants();
                    f.set(mc.getSingleplayerServer(), scopes[scopes.length - 1]);
                } else if (f.getName().equals("publishedPort")) {
                    f.set(mc.getSingleplayerServer(), 1);
                }
            }
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
        if (!mc.getSingleplayerServer().isPublished()) {
            throw new AssertionError("the world is still closed");
        }
    }

    static void set(String name, Object value) {
        try {
            Field f = OutfitShare.class.getDeclaredField(name);
            f.setAccessible(true);
            f.set(null, value);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    static Object get(String name) {
        try {
            Field f = OutfitShare.class.getDeclaredField(name);
            f.setAccessible(true);
            return f.get(null);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    @Override
    public void close() {
        set("address", "");
        server.stop(0);
    }
}
