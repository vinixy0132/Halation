package com.vinixy.vista.core;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;
import java.time.Instant;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

/** What the mod and Halation's own cosmetics server have to agree on. The server is in the folder wardrobe. */
public final class OutfitServer {
    /** Where the server is. Nothing is sent anywhere while this is empty. */
    public static final String ADDRESS = "https://halation-wardrobe.halation-d59.workers.dev";
    /** Players asked about at once. More than can be dressed, so that someone who comes closer is known already. */
    public static final int MOST = 40;
    private static final Pattern PASS = Pattern.compile("[0-9a-z.]{1,200}");
    private static final Pattern ID = Pattern.compile("[0-9a-f]{32}");

    private OutfitServer() {
    }

    /**
     * Shows the server whose game this is. Mojang gives every game a key for a day or two and signs it together with the
     * id of the account, so that Minecraft servers can check who wrote a message. Here the key signs the server's greeting.
     * The login has no part in it, and the key itself stays here.
     */
    public static String proof(UUID who, Instant until, PublicKey key, byte[] mojang, PrivateKey own, String hello)
            throws GeneralSecurityException {
        Signature sign = Signature.getInstance("SHA256withRSA");
        sign.initSign(own);
        // The words in front keep it from counting for anything else that could be signed with this key.
        sign.update(("halation wardrobe " + hello).getBytes(StandardCharsets.UTF_8));
        Base64.Encoder text = Base64.getEncoder();
        return String.join("\n", who.toString().replace("-", ""), Long.toString(until.toEpochMilli()),
                text.encodeToString(key.getEncoded()), text.encodeToString(mojang), hello, text.encodeToString(sign.sign()));
    }

    /** Whether this can be a greeting or a login of the server. */
    public static boolean fits(String pass) {
        return PASS.matcher(pass).matches();
    }

    /** Players are asked for by the first two signs of their id, so the server does not learn who is around. */
    public static String start(UUID who) {
        return who.toString().substring(0, 2);
    }

    /** Lines with an id and an outfit. What makes no sense is left out. */
    public static Map<UUID, String> read(String answer) {
        Map<UUID, String> all = new HashMap<>();
        for (String line : answer.split("\n")) {
            int gap = line.indexOf(' ');
            if (gap == 32 && ID.matcher(line.substring(0, gap)).matches() && OutfitCode.fits(line.substring(gap + 1))) {
                BigInteger id = new BigInteger(line.substring(0, gap), 16);
                all.put(new UUID(id.shiftRight(64).longValue(), id.longValue()), line.substring(gap + 1));
            }
        }
        return all;
    }
}
