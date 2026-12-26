package com.vinixy.vista.fabric;

import com.vinixy.vista.core.OutfitCode;
import com.vinixy.vista.core.OutfitRelay;
import com.vinixy.vista.core.Visuals;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;

/** Other players whose outfits came in. Only the nearest are dressed, because every outfit takes room and time. */
final class Guests {
    private static final int MOST = 6;
    private static final double FAR = 48;
    /** Someone who is dressed stays so a little longer, or two at the edge would keep changing places. */
    private static final double LOYAL = 6;
    /** More than any server's list. */
    private static final int KNOWN_MOST = 1000;

    private static final Map<UUID, Visuals> KNOWN = new HashMap<>();
    /** By the number of the entity, which is all a picture of a player knows. */
    private static final Map<Integer, OutfitWear> DRESSED = new HashMap<>();
    private static final boolean[] TAKEN = new boolean[MOST];

    private Guests() {
    }

    static void news(OutfitRelay.News news) {
        if (news.words().isEmpty()) {
            KNOWN.remove(news.who());
        } else if (KNOWN.size() < KNOWN_MOST || KNOWN.containsKey(news.who())) {
            KNOWN.put(news.who(), OutfitCode.read(news.words()));
        }
    }

    static void clear() {
        KNOWN.clear();
        DRESSED.values().forEach(OutfitWear::close);
        DRESSED.clear();
        Arrays.fill(TAKEN, false);
    }

    /** What this player wears, or null. */
    static OutfitWear of(int entity) {
        return DRESSED.get(entity);
    }

    static void tick(Minecraft minecraft) {
        if (KNOWN.isEmpty() && DRESSED.isEmpty() || minecraft.level == null || minecraft.player == null) {
            return;
        }
        List<AbstractClientPlayer> near = new ArrayList<>();
        for (AbstractClientPlayer p : minecraft.level.players()) {
            if (p != minecraft.player && KNOWN.containsKey(p.getUUID()) && away(minecraft, p) < FAR) {
                near.add(p);
            }
        }
        near.sort(Comparator.comparingDouble(p -> away(minecraft, p) - (DRESSED.containsKey(p.getId()) ? LOYAL : 0)));
        List<AbstractClientPlayer> chosen = near.subList(0, Math.min(MOST, near.size()));
        for (Iterator<Map.Entry<Integer, OutfitWear>> i = DRESSED.entrySet().iterator(); i.hasNext();) {
            Map.Entry<Integer, OutfitWear> e = i.next();
            if (chosen.stream().noneMatch(p -> p.getId() == e.getKey())) {
                TAKEN[e.getValue().place] = false;
                e.getValue().close();
                i.remove();
            }
        }
        for (AbstractClientPlayer p : chosen) {
            DRESSED.computeIfAbsent(p.getId(), id -> new OutfitWear(place())).tick(p, KNOWN.get(p.getUUID()));
        }
    }

    private static double away(Minecraft minecraft, AbstractClientPlayer p) {
        return Math.sqrt(p.distanceToSqr(minecraft.player));
    }

    private static int place() {
        for (int i = 0; i < MOST; i++) {
            if (!TAKEN[i]) {
                TAKEN[i] = true;
                return i;
            }
        }
        throw new IllegalStateException("more guests than places");
    }
}
