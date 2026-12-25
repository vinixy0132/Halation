package com.vinixy.vista.core;

import java.time.LocalTime;
import java.util.Arrays;
import java.util.List;

/** Read-only snapshot of what the HUD shows. It only holds facts about the local player. */
public record GameView(
        int fps, double x, double y, double z, float yaw, int pingMillis,
        Keys keys, int leftCps, int rightCps,
        List<Gear> gear, List<Effect> effects,
        long sessionMillis, LocalTime time, Combat combat, Music music, Body body) {

    public GameView(int fps, double x, double y, double z, float yaw, int pingMillis,
                    Keys keys, int leftCps, int rightCps, List<Gear> gear, List<Effect> effects,
                    long sessionMillis, LocalTime time, Combat combat, Music music) {
        this(fps, x, y, z, yaw, pingMillis, keys, leftCps, rightCps, gear, effects, sessionMillis, time, combat, music,
                Body.NONE);
    }

    /**
     * speed is in blocks a second. movement says which key is held for you, or is empty. saturation is the hidden part of
     * the hunger bar. server is empty when playing alone. armorWarning is the percent below which armour is about to break.
     */
    public record Body(double speed, String movement, List<Cooldown> cooldowns, double saturation, String server,
                       long day, int memoryPercent, int armorWarning) {
        public static final Body NONE = new Body(0, "", List.of(), 0, "", 0, 0, 0);
    }

    /** An item of yours that cannot be used yet. part is what is left of the wait, from 1 down to 0. */
    public record Cooldown(String name, double part, double seconds) {
    }

    /**
     * stock counts what the player carries. charge is how ready the next hit is, from 0 to 1. reach is negative when
     * there was no hit lately. fall is how many blocks you have fallen with a mace in your hand and smash the damage this
     * adds to a hit, both 0 without a mace. draw is how far your bow, crossbow or trident is drawn, or negative.
     */
    public record Combat(List<Integer> stock, double charge, int combo, double reach, double fall, double smash, double draw) {
        public Combat(List<Integer> stock, double charge, int combo, double reach) {
            this(stock, charge, combo, reach, 0, 0, -1);
        }
    }

    public record Keys(boolean forward, boolean left, boolean back, boolean right,
                       boolean jump, boolean attack, boolean use) {
    }

    /** maxDurability is 0 for an item that cannot break. */
    public record Gear(int durabilityLeft, int maxDurability) {
    }

    /** ticksLeft is negative for an endless effect. color is the potion's own colour. */
    public record Effect(String name, int level, int ticksLeft, int color) {
    }

    /** What a mace adds to a hit after falling so many blocks, with this level of Density. Short falls add nothing. */
    public static double smash(double fall, int density) {
        if (fall <= 1.5) {
            return 0;
        }
        double bonus = fall <= 3 ? 4 * fall : fall <= 8 ? 12 + 2 * (fall - 3) : 22 + fall - 8;
        return bonus + 0.5 * density * fall;
    }

    /** Placeholder data for the HUD editor, so every element has something to show. */
    public static GameView sample(Pvp pvp) {
        int[] some = {3, 64, 12, 16, 128, 32, 48, 41, 57, 6, 64, 37, 14, 64, 21};
        List<Integer> stock = Arrays.stream(Supply.values()).map(s -> pvp.supplies.contains(s) ? some[s.ordinal()] : 0).toList();
        return new GameView(144, 128.5, 71, -342.2, 180, 24,
                new Keys(true, false, false, true, false, true, false), 7, 2,
                List.of(new Gear(340, 363), new Gear(210, 528),
                        new Gear(90, 495), new Gear(429, 429)),
                List.of(new Effect("Speed", 2, 1640, 0xFF33EBFF),
                        new Effect("Night Vision", 1, -1, 0xFFC2FF66)),
                754_000, LocalTime.of(18, 42), new Combat(stock, 0.65, 4, 2.87, 7.4, smash(7.4, 0), 0.7),
                new Music("Midnight Harbor", "The Paper Lanterns", MusicService.SPOTIFY, false, 83_000, 214_000, 0, 0,
                        Lyrics.lines("[01:21.50]Lanterns drift across the bay")),
                new Body(5.61, "Sprint on", List.of(new Cooldown("Ender pearl", 0.6, 0.6), new Cooldown("Shield", 0.35, 1.8)),
                        8.4, "play.example.net", 128, 46, 20));
    }
}
