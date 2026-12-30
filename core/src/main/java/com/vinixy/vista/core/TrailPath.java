package com.vinixy.vista.core;

import com.vinixy.vista.core.TrailEffects.Step;
import java.util.List;

/**
 * The way a player came, as one smooth line from the oldest place to where he is drawn now. Everything about a point
 * changes gradually with time, also when he starts, stops or gets faster, so whatever is painted along it never jumps.
 */
final class TrailPath {
    /** The player is drawn one tick behind the newest step, so the trail has to wait that long too. */
    static final double WAIT = 0.05 / TrailEffects.SECONDS;
    /** The oldest step is dropped when its age is 1. Ending a tick earlier hides that. */
    private static final double END = 1 - WAIT * 1.2;
    /** After a rest, a trail gets as wide as it should be over this many blocks. */
    private static final double START = 1.1;

    /**
     * One place on the way: age from 0 at the player to 1 at the end, wide from 0 to 1, the level direction across the way,
     * a number that goes up by 1 from one step to the next and always stays the same for a place, and how many blocks of
     * the way lie between here and the player.
     */
    record Point(double x, double y, double z, double age, double wide, double ax, double az, double number,
            double ahead) {
    }

    /** From the tail to the head. */
    final Point[] points;
    /** How much of a trail there is right behind the player: 0 while he stands, 1 when he has run a little. */
    double head;

    private final double[][] raw;
    private int count;

    /** fine is how many pieces lie between two steps. */
    TrailPath(List<Step> steps, int fine) {
        raw = new double[steps.size() * (fine + 1)][];
        for (int i = 0; i + 1 < steps.size(); i++) {
            Step before = steps.get(Math.max(0, i - 1));
            Step from = steps.get(i);
            Step to = steps.get(i + 1);
            // He left the place one tick before he was seen at the next one, however long he had been there.
            double left = Math.min(from.age(), to.age() + WAIT * 1.5);
            if (left < from.age()) {
                add(before, from, to, 0, from.age());
            }
            for (int k = 0; k < fine; k++) {
                double t = (double) k / fine;
                add(before, from, to, t, Scene.lerp(left, to.age(), t));
            }
        }
        if (!steps.isEmpty()) {
            Step last = steps.getLast();
            add(last, last, last, 0, last.age());
        }
        double[] wide = widths(steps);
        points = new Point[count];
        double ax = 0;
        double az = 0;
        double ahead = 0;
        for (int i = 1; i < count; i++) {
            ahead += distance(raw[i - 1], raw[i]);
        }
        for (int i = 0; i < count; i++) {
            double[] a = raw[Math.max(0, i - 1)];
            double[] b = raw[Math.min(count - 1, i + 1)];
            double dx = b[0] - a[0];
            double dz = b[2] - a[2];
            // A little of the last direction is kept, so it is steady where he only goes up or down.
            ax = -dz + ax * 0.03;
            az = dx + az * 0.03;
            double length = Math.hypot(ax, az);
            ax = length < 1e-9 ? 1 : ax / length;
            az = length < 1e-9 ? 0 : az / length;
            double[] p = raw[i];
            ahead -= i == 0 ? 0 : distance(raw[i - 1], p);
            points[i] = new Point(p[0], p[1], p[2], Math.clamp((p[3] - WAIT) / (END - WAIT), 0, 1), wide[i], ax, az,
                    p[4], Math.max(0, ahead));
        }
    }

    /** Adds a point and cuts the line where it is too old or not yet reached. */
    private void add(Step before, Step from, Step to, double t, double age) {
        double[] p = {curve(before, from, to, before.x(), from.x(), to.x(), t),
            curve(before, from, to, before.y(), from.y(), to.y(), t),
            curve(before, from, to, before.z(), from.z(), to.z(), t), age, Scene.lerp(from.id(), to.id(), t)};
        if (count > 0 && raw[count - 1][3] <= WAIT) {
            return;
        }
        if (count > 0 && raw[0][3] > END && age < END) {
            raw[0] = between(raw[0], p, END);
        }
        if (count > 0 && age < WAIT) {
            p = between(raw[count - 1], p, WAIT);
        }
        if (count == 1 && raw[0][3] > END) {
            count = 0;
        }
        if (count > 0 || age > WAIT) {
            raw[count++] = p;
        }
    }

    private static double[] between(double[] a, double[] b, double age) {
        double t = Math.clamp((a[3] - age) / Math.max(1e-9, a[3] - b[3]), 0, 1);
        double[] out = new double[5];
        for (int i = 0; i < 5; i++) {
            out[i] = Scene.lerp(a[i], b[i], t);
        }
        out[3] = age;
        return out;
    }

    /** A bend that depends only on places he has already been to, so it keeps its shape when a new step comes. */
    private static double curve(Step a, Step b, Step c, double pa, double pb, double pc, double t) {
        double first = length(a, b);
        double second = length(b, c);
        if (first < 1e-6 || second < 1e-6) {
            return Scene.lerp(pb, pc, t);
        }
        double slope = ((pb - pa) / first + (pc - pb) / second) / 2 * second;
        return pb + slope * t + (pc - pb - slope) * t * t;
    }

    private static double length(Step a, Step b) {
        double x = b.x() - a.x();
        double y = b.y() - a.y();
        double z = b.z() - a.z();
        return Math.sqrt(x * x + y * y + z * z);
    }

    private static double distance(double[] a, double[] b) {
        double x = b[0] - a[0];
        double y = b[1] - a[1];
        double z = b[2] - a[2];
        return Math.sqrt(x * x + y * y + z * z);
    }

    /** What a pause between two steps means: 0 for a tick or two, 1 for a real stop. */
    private static double rest(double gap) {
        return Scene.ease(gap, WAIT * 2.5, WAIT * 3);
    }

    private double[] widths(List<Step> steps) {
        double[] out = new double[count];
        if (count == 0) {
            return out;
        }
        // The trail of someone who has just started has no old end that could be hidden, so it grows from nothing.
        double rest = rest(1 - steps.getFirst().age());
        double low = 0;
        double since = 0;
        double start = Double.NEGATIVE_INFINITY;
        int next = 0;
        for (int i = 0; i < count; i++) {
            double[] p = raw[i];
            if (i > 0 && raw[i - 1][4] > start - 1e-9) {
                since += distance(raw[i - 1], p);
            }
            double full = Math.clamp((END - p[3]) / (END - WAIT), 0, 1);
            double missing = rest * (1 - Scene.ease(since, 0, START));
            out[i] = full * (1 - missing) + Math.min(full, low) * missing;
            while (next + 1 < steps.size() && steps.get(next + 1).id() <= p[4] + 1e-9) {
                next++;
            }
            double gap = next + 1 < steps.size() ? steps.get(next).age() - steps.get(next + 1).age() : 0;
            if (rest(gap) > 0 && p[4] >= steps.get(next).id()) {
                // He stood here: what comes next begins as thin as the old trail has become by now.
                double stood = rest(gap);
                double held = Math.clamp((END - steps.get(next).age()) / (END - WAIT), 0, 1);
                double here = Math.min(out[i], held);
                if (stood >= rest * (1 - Scene.ease(since, 0, START))) {
                    rest = stood;
                    low = here;
                    since = 0;
                    start = steps.get(next + 1).id();
                }
            }
        }
        head = (1 - rest(raw[count - 1][3])) * (1 - rest * (1 - Scene.ease(since, 0, START)));
        return out;
    }

    /** Whether something is tied to this place: true once for each step, or for each half of one when parts is 2. */
    boolean holds(int i, int parts) {
        double number = points[i].number * parts;
        // Where he stood there are two points for one step.
        return Math.abs(number - Math.rint(number)) < 1e-6 && (i == 0 || points[i - 1].number < points[i].number - 1e-6);
    }

    /** One strip of a band between two neighbouring points. Places are given across the way and upwards. */
    static void strip(Brush b, Point p, double a0, double y0, double a1, double y1, int pc, Point q, double b0, double z0,
            double b1, double z1, int qc) {
        b.point(b.plain, p.x + p.ax * a0, p.y + y0, p.z + p.az * a0, 0.5, 0.5, pc);
        b.point(b.plain, p.x + p.ax * a1, p.y + y1, p.z + p.az * a1, 0.5, 0.5, pc);
        b.point(b.plain, q.x + q.ax * b1, q.y + z1, q.z + q.az * b1, 0.5, 0.5, qc);
        b.point(b.plain, q.x + q.ax * b0, q.y + z0, q.z + q.az * b0, 0.5, 0.5, qc);
    }
}
