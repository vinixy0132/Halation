package com.vinixy.vista.core;

import java.util.Objects;

/** Everything the player wears, built once for a choice of cosmetics and colours. */
public final class Outfit {
    /** Width and height of the texture. The largest pieces of every kind have to fit on it together. */
    public static final int SIZE = 2048;
    public static final int HEIGHT = 2304;
    /** The white spot in the corner of the texture. */
    public static final Region WHITE = new Region() {
        @Override
        public float u(double amount) {
            return 2F / SIZE;
        }

        @Override
        public float v(double amount) {
            return 2F / HEIGHT;
        }
    };
    /** Moving pictures are repainted this many times a second, which looks right for pixel art. */
    private static final double FRAMES = 12;

    private record Choice(Object head, Object back, Object cape, Object tail, Object companion, Object neck, Object feet, Object picture, double wind,
                          Dye dye) {
    }

    private final Choice choice;
    private final Paper paper = new Paper();
    private final Piece head;
    private final Piece back;
    private final Piece cape;
    private final Piece tail;
    private final Piece companion;
    private final Piece neck;
    private final Piece feet;
    private long frame = -1;

    public Outfit(Visuals v) {
        choice = choice(v);
        Dye dye = choice.dye;
        head = v.head == Visuals.HeadCosmetic.NONE ? null : Headgear.make(v.head, dye, paper);
        back = v.back == Visuals.BackCosmetic.NONE ? null : Wings.make(v.back, dye, paper);
        cape = !caped(v) ? null : new Posters(v.cape, v.picture, dye, choice.wind, paper);
        tail = v.tail == Visuals.Tail.NONE ? null : Tails.make(v.tail, dye, paper);
        companion = v.companion == Visuals.Companion.NONE ? null : Companions.make(v.companion, dye, paper);
        neck = v.neck == Visuals.Neck.NONE ? null : Blocky.neck(dye, paper);
        feet = v.feet == Visuals.Feet.NONE ? null : Blocky.feet(v.feet, dye, paper);
    }

    private static Choice choice(Visuals v) {
        // The rainbow moves in steps, because each new colour means painting everything again.
        long step = System.currentTimeMillis() / 250 * 250;
        return new Choice(v.head, v.back, v.cape, v.tail, v.companion, v.neck, v.feet,
                v.cape == Visuals.Cape.MY_PICTURE ? v.picture : null, wind(v),
                new Dye(v.ownColors && !v.rainbow, v.ownColors && !v.rainbow ? 0 : v.cosmeticColor(step)));
    }

    /** Between wings there is not much room for a cape to wave. */
    private static double wind(Visuals v) {
        return !v.wavyCape || !caped(v) ? 0 : v.back == Visuals.BackCosmetic.NONE ? 1 : 0.3;
    }

    /** Whether there is a cape to wear. The player's own needs a picture. */
    public static boolean caped(Visuals v) {
        return v.cape != Visuals.Cape.NONE && (v.cape != Visuals.Cape.MY_PICTURE || v.picture != null);
    }

    /** Whether this is still what the settings ask for. */
    public boolean fits(Visuals v) {
        return Objects.equals(choice, choice(v));
    }

    public boolean hasHead() {
        return head != null;
    }

    public boolean hasBody() {
        return back != null || cape != null || tail != null || neck != null;
    }

    public boolean hasFeet() {
        return feet != null;
    }

    public boolean hasCompanion() {
        return companion != null;
    }

    /**
     * Repaints moving pictures. The result is the texture when it has to be uploaded again, otherwise null. Its last rows
     * are missing when nothing is on them.
     */
    public int[] repaint(double seconds) {
        long now = (long) (seconds * FRAMES);
        if (now != frame) {
            frame = now;
            for (Piece p : new Piece[] {head, back, cape, tail, companion}) {
                if (p != null) {
                    p.repaint(now / FRAMES, paper);
                }
            }
        }
        boolean changed = paper.changed;
        paper.changed = false;
        return changed ? paper.pixels : null;
    }

    int[] pixels() {
        return paper.pixels;
    }

    /** How many rows of the texture are taken. */
    int used() {
        return paper.used();
    }

    /** Head pieces: model space at the neck, where the top of the head is y = -0.5. */
    public void drawHead(Motion.Pose pose, Brush solid, Brush shine, Brush soft) {
        draw(head, pose, solid, shine, soft);
    }

    /** The game's elytra picture with the cape on it, see ElytraArt. Null without a cape. */
    public int[] elytra(int[] wing, int wingWidth) {
        return cape == null ? null : ElytraArt.paint(cape.picture().c, cape.picture().w, wing, wingWidth);
    }

    /** Pieces on the body: model space at the top of the body, whose back is at z = 0.125. Elytra hide wings and cape. */
    public void drawBody(Motion.Pose pose, boolean elytra, Brush solid, Brush shine, Brush soft) {
        // The tail goes first, because the cape lies on top of it.
        pose.caped = cape != null && !elytra;
        pose.bulk = null;
        draw(tail, pose, solid, shine, soft);
        draw(neck, pose, solid, shine, soft);
        if (!elytra) {
            double[][] free = pose.cape;
            if (back != null || choice.tail == Visuals.Tail.KITSUNE) {
                pose.cape = under(free);
            }
            if (pose.bulk != null) {
                pose.cape = over(pose.cape, pose.bulk);
            }
            if (pose.seat < 2) {
                pose.cape = seated(pose.cape, pose.seat);
            }
            draw(cape, pose, solid, shine, soft);
            pose.cape = free;
            draw(back, pose, solid, shine, soft);
        }
    }

    /** Lets a cape run out backwards in a soft bend instead of hanging through the saddle. Its parts keep their length. */
    static double[][] seated(double[][] cape, double seat) {
        double[][] out = new double[cape.length][];
        out[0] = cape[0];
        for (int i = 1; i < cape.length; i++) {
            double[] from = out[i - 1];
            double dx = cape[i][0] - cape[i - 1][0];
            double dy = cape[i][1] - cape[i - 1][1];
            double dz = cape[i][2] - cape[i - 1][2];
            double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
            // Close to the saddle it may only go down as far as there is room. Sitting, it hardly swings to the side.
            double room = Math.clamp((seat - 0.03 - from[1]) / 0.3, 0, 1);
            dx *= 0.35 * room;
            dy = Math.min(dy, length * room * 0.98);
            dz = Math.max(dz, Math.sqrt(Math.max(0, length * length - dx * dx - dy * dy)));
            double scale = length / Math.max(1e-9, Math.sqrt(dx * dx + dy * dy + dz * dz));
            out[i] = new double[] {from[0] + dx * scale, from[1] + dy * scale, from[2] + dz * scale};
        }
        return out;
    }

    /**
     * Lays a cape over a tail. Each part of it keeps its length and is lifted just far enough to get past the tail on
     * the outer side; below the tail it hangs down again.
     */
    static double[][] over(double[][] cape, double[][] tail) {
        double[][] out = new double[cape.length][];
        out[0] = cape[0];
        double before = 0;
        for (int i = 1; i < cape.length; i++) {
            double[] from = out[i - 1];
            double dx = cape[i][0] - cape[i - 1][0];
            double dy = cape[i][1] - cape[i - 1][1];
            double dz = cape[i][2] - cape[i - 1][2];
            double length = Math.hypot(dy, dz);
            // 0 hangs straight down, a quarter turn points straight back.
            double own = Math.atan2(dz, dy);
            double x = from[0] + dx;
            // Cloth does not fold sharply downwards again behind the thickest part.
            double low = Math.max(own, before - 0.3);
            double turn = low;
            double high = Math.max(low, 2.2);
            if (touches(from, x, low, length, tail)) {
                while (turn < high && touches(from, x, turn, length, tail)) {
                    low = turn;
                    turn += 0.1;
                }
                if (turn >= high) {
                    // The end of the tail has curled up behind the hem, which then stays in front of it.
                    low = Math.max(own, before - 0.3);
                    turn = low;
                    while (turn > -0.4 && touches(from, x, turn, length, tail)) {
                        low = turn;
                        turn -= 0.1;
                    }
                }
                for (int k = 0; k < 6; k++) {
                    double middle = (low + turn) / 2;
                    if (touches(from, x, middle, length, tail)) {
                        low = middle;
                    } else {
                        turn = middle;
                    }
                }
            }
            before = turn;
            out[i] = new double[] {x, from[1] + Math.cos(turn) * length, from[2] + Math.sin(turn) * length};
        }
        return out;
    }

    /** Whether a piece of cape that leaves this point at this angle ends inside the tail or beneath it. */
    private static boolean touches(double[] from, double x, double turn, double length, double[][] tail) {
        double y = from[1] + Math.cos(turn) * length;
        double z = from[2] + Math.sin(turn) * length;
        for (int i = 0; i < tail.length; i++) {
            double[] q = tail[i];
            // Where the tail has left the cape sideways it no longer holds it up.
            double beside = Math.clamp((0.5 - Math.abs(q[0] - x)) / 0.2, 0, 1);
            double r = q[3] * beside * (2 - beside);
            double ay = y - q[1];
            double az = z - q[2];
            if (r > 0.01 && ay * ay + az * az < r * r) {
                return true;
            }
        }
        return false;
    }

    /** Beneath wings a cape stays close to the back, so that they never cross. Below them it swings again. */
    static double[][] under(double[][] cape) {
        double[][] out = new double[cape.length][];
        out[0] = cape[0];
        for (int i = 1; i < cape.length; i++) {
            double dx = cape[i][0] - cape[i - 1][0];
            double dy = cape[i][1] - cape[i - 1][1];
            double dz = cape[i][2] - cape[i - 1][2];
            double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
            double free = 0.5 * Math.clamp((out[i - 1][1] - 0.7) / 0.25, 0, 1);
            dx *= 0.15 + free;
            dz = length * 0.03 + dz * free;
            out[i] = new double[] {out[i - 1][0] + dx,
                out[i - 1][1] + Math.sqrt(Math.max(0, length * length - dx * dx - dz * dz)), out[i - 1][2] + dz};
        }
        return out;
    }

    /** One foot: the space of its leg, which begins at the hip and is 0.75 long. */
    public void drawFoot(Motion.Pose pose, Brush solid, Brush shine, Brush soft) {
        draw(feet, pose, solid, shine, soft);
    }

    /** Same space as the body, but it does not lean with it. */
    public void drawCompanion(Motion.Pose pose, Brush solid, Brush shine, Brush soft) {
        draw(companion, pose, solid, shine, soft);
    }

    private static void draw(Piece piece, Motion.Pose pose, Brush solid, Brush shine, Brush soft) {
        if (piece != null) {
            piece.draw(pose, new Piece.Layers(solid, shine, soft));
        }
    }
}
