package com.vinixy.vista.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class OutfitShareTest {
    private static final UUID ANN = new UUID(1, 2);
    private static final UUID BOB = new UUID(3, 4);

    private final List<String> post = new ArrayList<>();
    private final OutfitRelay<String> relay = new OutfitRelay<>((to, message) -> {
        OutfitRelay.News news = OutfitRelay.News.read(message);
        post.add(to + " " + (news.who().equals(ANN) ? "ann" : "bob") + " " + news.words());
    });

    private static byte[] words(String s) {
        return s.getBytes(StandardCharsets.US_ASCII);
    }

    @Test
    void everyPieceComesOutAsItWentIn() {
        Visuals v = new Visuals();
        assertEquals("", OutfitCode.write(v));
        for (Visuals.HeadCosmetic head : Visuals.HeadCosmetic.values()) {
            for (Visuals.Cape cape : Visuals.Cape.values()) {
                v.head = head;
                v.cape = cape;
                v.back = Visuals.BackCosmetic.values()[cape.ordinal() % Visuals.BackCosmetic.values().length];
                v.tail = Visuals.Tail.KITSUNE;
                v.suit = Visuals.Suit.RUNES;
                v.companion = Visuals.Companion.MINI_DRAGON;
                v.rainbow = cape.ordinal() % 3 == 0;
                v.ownColors = cape.ordinal() % 2 == 0;
                v.wavyCape = cape.ordinal() % 5 != 0;
                v.cosmeticColor = 0xFF0A20F0;
                String words = OutfitCode.write(v);
                assertTrue(OutfitRelay.fits(words), words);
                Visuals back = OutfitCode.read(words);
                assertEquals(words, OutfitCode.write(back));
                assertEquals(head, back.head);
                assertEquals(cape == Visuals.Cape.MY_PICTURE ? Visuals.Cape.NONE : cape, back.cape, "pictures stay at home");
                assertEquals(v.back, back.back);
            }
        }
    }

    @Test
    void nonsenseIsLeftOut() {
        assertFalse(OutfitRelay.fits("head=TOP_HAT\n"));
        assertFalse(OutfitRelay.fits("head=<red>"));
        assertFalse(OutfitRelay.fits("a".repeat(OutfitRelay.LONGEST + 1)));
        assertEquals("", OutfitCode.write(OutfitCode.read("head=NEW_IN_2030 wheels=FOUR cape=MY_PICTURE")));
        assertEquals(Visuals.Tail.FOX, OutfitCode.read("wheels=FOUR tail=FOX color=nocolour").tail);
        assertNull(OutfitRelay.News.read(new byte[15]));
        assertNull(OutfitRelay.News.read(new byte[OutfitRelay.LONGEST + 17]));
    }

    @Test
    void theRelayTellsOnlyWhoAsked() {
        relay.wear(ANN, words("tail=FOX"), 0);
        assertEquals(List.of(), post);
        relay.show(BOB, "to bob:");
        assertEquals(List.of("to bob: ann tail=FOX"), post);
        relay.show(ANN, "to ann:");
        relay.wear(BOB, words("tail=CAT"), 0);
        relay.wear(BOB, words("tail=CAT"), 10);
        assertEquals("to ann: bob tail=CAT", post.get(1));
        assertEquals(2, post.size(), "the same again is no news");
        relay.hide(ANN);
        relay.wear(BOB, words("tail=DRAGON"), 20);
        assertEquals(2, post.size());
        relay.again(BOB, ANN);
        relay.again(ANN, BOB);
        assertEquals("to bob: ann tail=FOX", post.get(2));
        assertEquals(3, post.size());
        relay.leave(ANN);
        assertEquals("to bob: ann ", post.get(3));
    }

    @Test
    void theRelayStaysCalm() {
        relay.show(BOB, "to bob:");
        for (int i = 0; i < 100; i++) {
            relay.wear(ANN, words(i % 2 == 0 ? "tail=FOX" : "tail=CAT"), 0);
        }
        assertEquals(6, post.size());
        relay.wear(ANN, words("tail=<b>"), 5000);
        assertEquals(6, post.size());
        relay.wear(ANN, words("tail=DRAGON"), 9000);
        assertEquals("to bob: ann tail=DRAGON", post.get(6));
    }
}
