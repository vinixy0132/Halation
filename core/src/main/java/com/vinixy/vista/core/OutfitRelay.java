package com.vinixy.vista.core;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.regex.Pattern;

/**
 * The part of a server, which the plugin takes without the rest of the mod, so nothing else from here may be used: it tells every player who asked for it what the others wear. Nothing is written down, and who a
 * message is from is known from the connection, so nobody can dress someone else.
 */
public final class OutfitRelay<P> {
    /** The name both sides use for these messages. */
    public static final String SPACE = "halation";
    public static final String NAME = "outfit";
    /** The longest outfit in words, see OutfitCode. */
    static final int LONGEST = 240;
    private static final Pattern WORDS = Pattern.compile("([a-z]+(=[A-Za-z0-9_]+)?( [a-z]+(=[A-Za-z0-9_]+)?)*)?");
    /** So many changes at once, and then one more every second. */
    private static final int BURST = 6;
    private static final long REST = 1000;

    /** Who wears what. The words are empty for someone who took everything off or left. */
    public record News(UUID who, String words) {
        public byte[] bytes() {
            byte[] text = words.getBytes(StandardCharsets.US_ASCII);
            return ByteBuffer.allocate(16 + text.length).putLong(who.getMostSignificantBits())
                    .putLong(who.getLeastSignificantBits()).put(text).array();
        }

        /** Null when it makes no sense. */
        public static News read(byte[] message) {
            if (message.length < 16 || message.length > 16 + LONGEST) {
                return null;
            }
            ByteBuffer in = ByteBuffer.wrap(message);
            UUID who = new UUID(in.getLong(), in.getLong());
            String words = new String(message, 16, message.length - 16, StandardCharsets.US_ASCII);
            return fits(words) ? new News(who, words) : null;
        }
    }

    private static final class Patience {
        private double left = BURST;
        private long seen;
    }

    private final BiConsumer<P, byte[]> post;
    private final Map<UUID, P> readers = new HashMap<>();
    private final Map<UUID, String> outfits = new HashMap<>();
    private final Map<UUID, Patience> patience = new HashMap<>();

    public OutfitRelay(BiConsumer<P, byte[]> post) {
        this.post = post;
    }

    /** Whether this could be an outfit at all. Nothing else is passed on. */
    static boolean fits(String words) {
        return words.length() <= LONGEST && WORDS.matcher(words).matches();
    }

    /** This player wants to see the others from now on. */
    public void show(UUID who, P player) {
        readers.put(who, player);
        outfits.forEach((other, words) -> {
            if (!other.equals(who)) {
                post.accept(player, new News(other, words).bytes());
            }
        });
    }

    /** Tells one player again what another one wears, for someone who was hidden from them until now. */
    public void again(UUID reader, UUID who) {
        if (readers.containsKey(reader) && outfits.containsKey(who)) {
            post.accept(readers.get(reader), new News(who, outfits.get(who)).bytes());
        }
    }

    public void hide(UUID who) {
        readers.remove(who);
    }

    /** What a player's mod says they wear. */
    public void wear(UUID who, byte[] message, long now) {
        Patience p = patience.computeIfAbsent(who, w -> new Patience());
        p.left = Math.min(BURST, p.left + (now - p.seen) / (double) REST);
        p.seen = now;
        if (p.left < 1 || message.length > LONGEST) {
            return;
        }
        p.left--;
        String words = new String(message, StandardCharsets.US_ASCII);
        if (fits(words)) {
            set(who, words);
        }
    }

    public void leave(UUID who) {
        readers.remove(who);
        patience.remove(who);
        set(who, "");
    }

    private void set(UUID who, String words) {
        String before = words.isEmpty() ? outfits.remove(who) : outfits.put(who, words);
        if (words.equals(before) || words.isEmpty() && before == null) {
            return;
        }
        byte[] news = new News(who, words).bytes();
        readers.forEach((other, player) -> {
            if (!other.equals(who)) {
                post.accept(player, Arrays.copyOf(news, news.length));
            }
        });
    }

    public void clear() {
        readers.clear();
        outfits.clear();
        patience.clear();
    }
}
