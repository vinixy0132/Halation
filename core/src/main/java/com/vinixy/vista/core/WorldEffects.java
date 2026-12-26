package com.vinixy.vista.core;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** Short-lived shapes in the world: jump marks, hits, kills, totem rings and the trail behind the player. */
public final class WorldEffects {
    private static final int LIMIT = 48;
    private static final double POP = 1.1;
    private static final double WAVE = 0.85;

    /** One running effect. what is a jump style, a hit effect, a kill effect or null for a totem ring. */
    private record Run(Object what, double x, double y, double z, double width, double height, long born, Room room) {
        double seconds() {
            return switch (what) {
                case HitEffect h -> h.seconds;
                case KillEffect k -> k.seconds;
                case Visuals.JumpStyle j -> JumpEffects.SECONDS;
                case Wave w -> WAVE;
                case null, default -> POP;
            };
        }
    }

    private record Step(double x, double y, double z, long time, int id) {
    }

    private final Deque<Run> runs = new ArrayDeque<>();
    private final Deque<Step> steps = new ArrayDeque<>();
    private boolean wasOnGround;
    private double groundX;
    private double groundY;
    private double groundZ;
    private int nextStep;
    /** Where the shape of the world is looked up. */
    public Ground ground = Ground.LEVEL;
    /** Kill effects get out of the way of someone who stands in them. */
    public boolean keepsViewClear;

    /** Call once per game tick. upSpeed tells a jump apart from walking off an edge. */
    public void tick(Visuals v, double x, double y, double z, boolean onGround, double upSpeed, long now) {
        if (wasOnGround && !onGround && upSpeed > 0.1 && v.jump != Visuals.JumpStyle.NONE) {
            add(new Run(v.jump, groundX, groundY, groundZ, 0.3, 1.8, now,
                    new Room(ground, groundX, groundY, groundZ, 2.5, false, false)));
        }
        if (onGround) {
            groundX = x;
            groundY = y;
            groundZ = z;
        }
        wasOnGround = onGround;
        Step last = steps.peekLast();
        // A long gap is a teleport or respawn, so the trail starts again instead of crossing the map.
        if (v.trail == Visuals.Trail.NONE || last != null && distance(last, x, y, z) > 8) {
            steps.clear();
            last = null;
        }
        if (v.trail != Visuals.Trail.NONE && (last == null || distance(last, x, y, z) > 0.05)) {
            steps.add(new Step(x, y, z, now, nextStep++));
        }
    }

    /** The place is the middle of the target. The effect that was picked is returned, for its sounds. */
    public HitEffect hit(HitEffect effect, double x, double y, double z, double width, double height, long now) {
        HitEffect played = effect == HitEffect.RANDOM ? random(HitEffect.values()) : effect;
        if (played != HitEffect.NONE) {
            add(new Run(played, x, y, z, width, height, now, null));
        }
        return played;
    }

    /** The place is the floor under the target. */
    public KillEffect kill(KillEffect effect, double x, double y, double z, double width, double height, long now) {
        KillEffect played = effect == KillEffect.RANDOM ? random(KillEffect.values()) : effect;
        if (played != KillEffect.NONE) {
            add(new Run(played, x, y, z, width, height, now, new Room(ground, x, y, z, 5, true, played.falls())));
        }
        return played;
    }

    /** A totem saved someone standing here. */
    public void pop(double x, double y, double z, long now) {
        add(new Run(null, x, y, z, 0.3, 1.8, now, new Room(ground, x, y, z, 3, true, false)));
    }

    private record Wave(double power) {
    }

    /** A mace came down here with this much power, from 0 to 1. */
    public void wave(double x, double y, double z, double power, long now) {
        add(new Run(new Wave(power), x, y, z, 0.3, 1.8, now, new Room(ground, x, y, z, 2 + 3 * power, true, false)));
    }

    /** Any but the first two, which are "none" and "random". */
    private static <E> E random(E[] all) {
        return all[ThreadLocalRandom.current().nextInt(2, all.length)];
    }

    public void clear() {
        runs.clear();
        steps.clear();
        wasOnGround = false;
    }

    /** Removes finished effects and says whether anything is left to draw. */
    public boolean expire(long now) {
        runs.removeIf(r -> now - r.born >= r.seconds() * 1000);
        while (!steps.isEmpty() && now - steps.peek().time >= TrailEffects.SECONDS * 1000) {
            steps.remove();
        }
        return !runs.isEmpty() || steps.size() > 1;
    }

    /** Draws relative to the camera, which keeps precision far away from the world's centre. */
    public void draw(Visuals v, long now, boolean showTrail, double camX, double camY, double camZ, double[] player,
                     Brush solid, Brush glow) {
        int color = v.effectColor(now);
        for (Run r : runs) {
            double x = r.x - camX;
            double y = r.y - camY;
            double z = r.z - camZ;
            double size = keepsViewClear && r.what instanceof KillEffect ? beside(x, y, z) : 1;
            Brush matter = solid.moved(x, y, z, size);
            Brush light = glow.moved(x, y, z, size);
            if (r.room != null) {
                matter = r.room.fit(matter);
                light = r.room.fit(light);
                size *= r.room.scale;
            }
            double[] viewer = {(player[0] - x) / size, (player[1] - y) / size, (player[2] - z) / size};
            Scene s = new Scene(matter, light, r.width, r.height, viewer, color, r.born);
            draw(r.what, s, (now - r.born) / 1000.0);
        }
        if (showTrail && v.trail != Visuals.Trail.NONE && steps.size() > 1) {
            List<TrailEffects.Step> seen = new ArrayList<>();
            for (Step s : steps) {
                seen.add(new TrailEffects.Step(s.x - camX, s.y - camY, s.z - camZ,
                        Math.clamp((now - s.time) / 1000.0 / TrailEffects.SECONDS, 0, 1), s.id));
            }
            TrailEffects.draw(v.trail, seen, now % 3_600_000 / 1000.0, color, solid, glow);
        }
    }

    /** The size of a kill effect whose place is x, y, z away from the eyes: full from a sword's reach on. */
    static double beside(double x, double y, double z) {
        double above = Math.max(0, Math.max(-y - 2.4, y));
        return Scene.lerp(0.22, 1, Scene.ease(Math.sqrt(x * x + z * z + above * above), 0.6, 2.2));
    }

    /** Draws an aura around feet that stand at this place in the world. amount is how firmly they stand, from 0 to 1. */
    public void aura(Visuals.Aura aura, long now, double x, double y, double z, double amount, int color, Brush brush) {
        Room room = new Room(amount > 0 ? ground : Ground.LEVEL, x, y, z, 1.8, false, false);
        room.amount = amount;
        Motes.aura(aura, now, 0, 0, 0, color, room.fit(brush));
    }

    static void draw(Object what, Scene s, double t) {
        switch (what) {
            case HitEffect h -> HitEffects.draw(h, s, t);
            case KillEffect k -> KillEffects.draw(k, s, t);
            case Visuals.JumpStyle j -> JumpEffects.draw(j, s, t);
            case Wave w -> wave(s, t / WAVE, w.power);
            case null, default -> pop(s, t / POP);
        }
    }

    private void add(Run run) {
        runs.add(run);
        if (runs.size() > LIMIT) {
            runs.remove();
        }
    }

    private static double distance(Step s, double x, double y, double z) {
        return Math.sqrt((s.x - x) * (s.x - x) + (s.y - y) * (s.y - y) + (s.z - z) * (s.z - z));
    }

    /** One sharp ring races outwards and throws up sparks that fall back. */
    private static void wave(Scene s, double t, double power) {
        double far = 1.6 + 2.6 * power;
        int hot = Colors.mix(s.color, Colors.WHITE, 0.55);
        double out = 1 - Math.pow(1 - t, 3);
        double left = 1 - t;
        s.glow.ground(Atlas.Sprite.RING, 0, 0.03, 0, far * out, 0, Colors.fade(hot, left * left));
        s.glow.ground(Atlas.Sprite.DOUBLE_RING, 0, 0.04, 0, far * 0.72 * out, out * 0.8, Colors.fade(s.color, 0.8 * left * left));
        s.glow.ground(Atlas.Sprite.GLOW, 0, 0.03, 0, far * 0.8, 0, Colors.fade(s.color, 0.75 * left * left * left));
        int sparks = (int) (18 + 26 * power);
        for (int i = 0; i < sparks; i++) {
            double own = Math.clamp(t * (1.1 + 0.5 * s.rnd(i, 41)), 0, 1);
            double angle = i * 2.399963 + s.rnd(i, 42);
            double r = far * (0.25 + 0.75 * s.rnd(i, 43)) * (1 - Math.pow(1 - own, 2));
            double high = (0.5 + 1.1 * s.rnd(i, 44)) * power * 4 * own * (1 - own);
            s.light(Atlas.Sprite.SPARK, Math.cos(angle) * r, 0.06 + high, Math.sin(angle) * r, 0.05 + 0.09 * (1 - own), angle,
                    Colors.fade(i % 4 == 0 ? Colors.WHITE : hot, 1 - own * own));
        }
    }

    /** Two rings run outwards on the ground while sparks spiral up. */
    private static void pop(Scene s, double t) {
        int hot = Colors.mix(s.color, Colors.WHITE, 0.6);
        for (int ring = 0; ring < 2; ring++) {
            double own = Math.clamp(t * 1.35 - ring * 0.3, 0, 1);
            double out = 1 - Math.pow(1 - own, 3);
            if (own > 0) {
                s.glow.ground(ring == 0 ? Atlas.Sprite.DOUBLE_RING : Atlas.Sprite.RING, 0, 0.03 + ring * 0.01, 0, 0.3 + 2 * out,
                        out * 1.4, Colors.fade(ring == 0 ? s.color : hot, 1 - own * own));
            }
        }
        s.glow.ground(Atlas.Sprite.GLOW, 0, 0.03, 0, 2.2, 0, Colors.fade(s.color, 0.6 * (1 - t)));
        for (int i = 0; i < 36; i++) {
            double own = Math.clamp((t - s.rnd(i, 21) * 0.4) / 0.6, 0, 1);
            double angle = i * 2.399963 + own * 3.2;
            double r = 0.55 + 0.35 * s.rnd(i, 22);
            double shine = Math.sin(own * Math.PI);
            s.light(Atlas.Sprite.SPARK, Math.cos(angle) * r, own * (1.5 + s.rnd(i, 23)), Math.sin(angle) * r, 0.15 * shine, angle,
                    Colors.fade(i % 3 == 0 ? Colors.WHITE : hot, shine));
        }
    }
}
