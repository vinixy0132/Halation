package com.vinixy.vista.fabric;

import com.vinixy.vista.core.HalationPlus;
import com.vinixy.vista.core.Share;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Util;

/**
 * Who has Halation Plus. The role on Discord decides, and the cosmetics server knows which Minecraft account belongs to
 * whom. Nothing is asked before the player presses "Link".
 */
final class Plus {
    enum State {
        ALONE, WAITING, CODE, LINKED, MEMBER, AWAY, REFUSED
    }

    private enum Task {
        CHECK, CODE, UNLINK
    }

    /** How long a code works. The server says the same. */
    private static final long CODE_LASTS = 10 * 60_000;
    /** How often to ask while a code is on the screen, and how often otherwise. */
    private static final long QUICK = 5000;
    private static final long SLOW = 10 * 60_000;
    private static final long REST = 30_000;
    private static final int MOST_DOUBLED = 5;

    private static Task task;
    /** The player pressed something and waits for it. */
    private static boolean pressed;
    /** What went wrong last, or null. */
    private static State trouble;
    private static int failures;
    private static long checkAt;
    private static String code = "";
    private static long codeUntil;
    /** Whose code that is. */
    private static UUID codeFor;

    private Plus() {
    }

    private static UUID account() {
        return Minecraft.getInstance().getUser().getProfileId();
    }

    private static String id(UUID who) {
        return who.toString().replace("-", "");
    }

    private static Share share() {
        return VistaClient.settings().share;
    }

    static boolean linked() {
        return share().link.equals(id(account()));
    }

    /** What the server said last. It counts until the server says something else, so it holds without the internet too. */
    static boolean member() {
        return share().plus && linked();
    }

    /** Whether this player can put it on. */
    static boolean may(Object piece) {
        return !HalationPlus.has(piece) || member();
    }

    /** The code to type into Discord, or nothing. */
    static String code() {
        if (!code.isEmpty() && (Util.getMillis() >= codeUntil || !account().equals(codeFor))) {
            code = "";
        }
        return code;
    }

    static int minutes() {
        return (int) Math.max(1, (codeUntil - Util.getMillis() + 59_999) / 60_000);
    }

    static State state() {
        if (pressed) {
            return State.WAITING;
        }
        if (member()) {
            return State.MEMBER;
        }
        if (!code().isEmpty()) {
            return State.CODE;
        }
        return trouble != null ? trouble : linked() ? State.LINKED : State.ALONE;
    }

    static void link() {
        press(Task.CODE);
    }

    static void check() {
        press(linked() ? Task.CHECK : Task.CODE);
    }

    static void unlink() {
        press(Task.UNLINK);
    }

    private static void press(Task next) {
        if (!OutfitShare.address.isEmpty()) {
            task = next;
            pressed = true;
            trouble = null;
        }
    }

    /** Takes off what may not be worn, wherever it came from: a slot, a theme or another account's settings. */
    static void tick() {
        if (!member()) {
            HalationPlus.strip(VistaClient.settings().visuals);
        }
    }

    /** Does the next errand if there is one. Returns whether the line is busy with it now. */
    static boolean next(Minecraft minecraft, long time) {
        if (task == null && time >= checkAt && (linked() || !code().isEmpty())) {
            task = Task.CHECK;
        }
        if (task == null) {
            return false;
        }
        Task now = task;
        UUID who = account();
        task = null;
        OutfitShare.start(minecraft, () -> {
            String answer = switch (now) {
                case CHECK -> OutfitShare.fine(OutfitShare.signed(minecraft, who, "GET", "/plus", null), 200);
                case CODE -> OutfitShare.fine(OutfitShare.signed(minecraft, who, "POST", "/code", null), 200);
                case UNLINK -> OutfitShare.fine(OutfitShare.signed(minecraft, who, "DELETE", "/link", null), 204);
            };
            return () -> {
                pressed = false;
                trouble = null;
                failures = 0;
                if (who.equals(account())) {
                    done(now, who, answer.strip());
                }
            };
        }, () -> wrong(State.REFUSED, REST << MOST_DOUBLED), () -> wrong(State.AWAY, REST << Math.min(failures++, MOST_DOUBLED)));
        return true;
    }

    private static void done(Task task, UUID who, String answer) {
        long now = Util.getMillis();
        switch (task) {
            case CODE -> {
                code = answer;
                codeFor = who;
                codeUntil = now + CODE_LASTS;
            }
            case UNLINK -> {
                code = "";
                know(who, "none");
            }
            case CHECK -> know(who, answer);
        }
        checkAt = now + (code().isEmpty() ? SLOW : QUICK);
    }

    private static void know(UUID who, String answer) {
        Share s = share();
        boolean linked = !answer.equals("none");
        boolean plus = answer.equals("plus");
        boolean before = member();
        if (linked) {
            code = "";
        }
        String link = linked ? id(who) : "";
        if (!link.equals(s.link) || plus != s.plus) {
            s.link = link;
            s.plus = plus;
            VistaClient.save();
        }
        if (plus && !before) {
            // What was only tried on until now can stay on.
            TryOn.keep();
        }
    }

    private static void wrong(State what, long rest) {
        // A check nobody waits for fails quietly.
        if (pressed) {
            trouble = what;
        }
        pressed = false;
        checkAt = Util.getMillis() + (code().isEmpty() ? rest : QUICK * 2);
    }
}
