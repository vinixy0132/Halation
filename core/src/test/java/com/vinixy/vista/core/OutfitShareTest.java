package com.vinixy.vista.core;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class OutfitShareTest {
    private static final UUID ANN = UUID.fromString("ab000000-0000-4000-8000-000000000001");
    private static final UUID BOB = UUID.fromString("0f000000-0000-4000-8000-000000000002");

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
                assertTrue(OutfitCode.fits(words), words);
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
        assertFalse(OutfitCode.fits("head=TOP_HAT\n"));
        assertFalse(OutfitCode.fits("head=<red>"));
        assertFalse(OutfitCode.fits("a".repeat(OutfitCode.LONGEST + 1)));
        assertEquals("", OutfitCode.write(OutfitCode.read("head=NEW_IN_2030 wheels=FOUR cape=MY_PICTURE")));
        assertEquals(Visuals.Tail.FOX, OutfitCode.read("wheels=FOUR tail=FOX color=nocolour").tail);
    }

    @Test
    void theAnswerOfTheServerIsRead() {
        String ann = ANN.toString().replace("-", "");
        String bob = BOB.toString().replace("-", "");
        assertEquals(Map.of(ANN, "tail=FOX", BOB, "head=CROWN still"), OutfitServer.read(ann + " tail=FOX\n" + bob + " head=CROWN still"));
        assertEquals(Map.of(), OutfitServer.read(""));
        assertEquals(Map.of(BOB, "tail=CAT"), OutfitServer.read("<html>\n" + ann + " tail=<b>\n" + ann + "\nshort tail=FOX\n" + bob + " tail=CAT"));
        assertEquals("ab", OutfitServer.start(ANN));
        assertEquals("0f", OutfitServer.start(BOB));
    }

    /** The server in the folder wardrobe reads these lines, see proof in its test. */
    @Test
    void theGreetingIsSignedWithTheKeyOfTheGame() throws GeneralSecurityException {
        KeyPairGenerator maker = KeyPairGenerator.getInstance("RSA");
        maker.initialize(2048);
        KeyPair own = maker.generateKeyPair();
        String hello = "hello.1798372800000.00ff";
        String[] lines = OutfitServer.proof(new UUID(0x0a00000000000001L, 2), Instant.ofEpochMilli(1798372800000L), own.getPublic(),
                new byte[] {1, 2}, own.getPrivate(), hello).split("\n");
        assertEquals(6, lines.length);
        assertEquals("0a000000000000010000000000000002", lines[0]);
        assertEquals("1798372800000", lines[1]);
        assertArrayEquals(own.getPublic().getEncoded(), Base64.getDecoder().decode(lines[2]));
        assertEquals("AQI=", lines[3]);
        assertEquals(hello, lines[4]);
        Signature sign = Signature.getInstance("SHA256withRSA");
        sign.initVerify(own.getPublic());
        sign.update(("halation wardrobe " + hello).getBytes(StandardCharsets.UTF_8));
        assertTrue(sign.verify(Base64.getDecoder().decode(lines[5])));
    }

    @Test
    void onlyAPassOfTheServerIsSentOn() {
        assertTrue(OutfitServer.fits("hello.1798372800000.00ff"));
        assertFalse(OutfitServer.fits("hello\r\nX: 1"));
        assertFalse(OutfitServer.fits(""));
    }

    /** Sharing over a Minecraft server, as in 0.8.0, is not taken as a yes to sharing over ours. */
    @Test
    void nobodySharesWithoutHavingSaidSo(@TempDir Path folder) throws IOException {
        Path file = folder.resolve("settings");
        Files.writeString(file, "share.mine=true\nshare.others=true\n");
        Share before = VistaSettings.load(file).share;
        assertFalse(before.mine || before.others || before.left);
        Files.writeString(file, "share.show=true\nshare.see=true\nshare.left=true\n");
        Share now = VistaSettings.load(file).share;
        assertTrue(now.mine && now.others && now.left);
    }

    /** The server decides who is seen with these, so it has to know the same pieces as the mod. */
    @Test
    void theServerKnowsThePiecesOfHalationPlus() throws IOException {
        String list = Files.readString(Path.of("../wardrobe/plus.js"));
        Matcher kinds = Pattern.compile("(\\w+): \\[([^]]+)]").matcher(list.substring(0, list.indexOf("};")));
        Map<String, Set<String>> server = new TreeMap<>();
        while (kinds.find()) {
            server.put(kinds.group(1), Set.of(kinds.group(2).replace("\"", "").split(", ")));
        }
        assertEquals(HalationPlus.words(), server);
    }

    @Test
    void whoIsNoMemberKeepsEverythingElseOn() {
        Visuals v = OutfitCode.read("head=ONI_MASK back=VOID_WINGS cape=EVENT_HORIZON tail=KITSUNE suit=KINTSUGI friend=SPIRIT_KOI neck=GOLD_CHAIN feet=SOUL_STEPS");
        assertEquals(5, HalationPlus.worn(v).size());
        assertTrue(HalationPlus.strip(v));
        assertEquals("back=VOID_WINGS tail=KITSUNE neck=GOLD_CHAIN", OutfitCode.write(v));
        assertFalse(HalationPlus.strip(v));
    }

    /** A saved slot may be from before the link, or from a friend. */
    @Test
    void aSlotDoesNotChangeWhoIsAMember(@TempDir Path folder) throws IOException {
        Path file = folder.resolve("settings");
        VistaSettings s = new VistaSettings();
        s.save(file);
        s.share.link = ANN.toString().replace("-", "");
        s.share.plus = true;
        Path own = folder.resolve("own");
        s.save(own);
        assertTrue(s.restore(file));
        assertTrue(s.share.plus && s.share.link.startsWith("ab00"));
        assertTrue(VistaSettings.load(own).share.plus);
        assertEquals(s.share.link, VistaSettings.load(own).share.link);
        Files.writeString(file, "share.link=somebody else\n");
        assertEquals("", VistaSettings.load(file).share.link);
    }
}
