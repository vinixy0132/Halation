package com.vinixy.vista.core;

/** Follows how the player moves, so that everything worn can answer to it. */
public final class Motion {
    /** The state between two ticks that shapes are drawn from. All amounts go from 0 to 1 unless noted. */
    public static final class Pose {
        /** Seconds, for anything that keeps moving by itself. */
        double time;
        /** Wing beats so far, in radians. It runs faster in the air. */
        double beat;
        /**
         * Seconds spent running so far, less for walking. Waves that get faster with the player add this to the time. With
         * the time multiplied by the speed instead, every change of speed would throw them somewhere else.
         */
        double run;
        double air;
        double fall;
        double speed;
        double crouch;
        /** Swaying of loose things on the head, in blocks: to the side and to the back. */
        double swayX;
        double swayZ;
        double swayY;
        /** How far the head is bent down, in radians. */
        double nod;
        double[][] cape;
        double[][] tail;
        /** How far below the shoulders a rider sits, in blocks. Capes lie on the saddle from there. Endless on foot. */
        double seat = Double.MAX_VALUE;
        /** Whether a cape hangs over the tail. */
        boolean caped;
        /** Where the tail is, for the cape on top of it: points of x, y, z and how thick it is there. Null without one. */
        double[][] bulk;
        double[][] flop;
        /** How far wings are spread, from the shoulder to the tip: 0 at rest, 1 open. It overshoots a little. */
        final double[] open = new double[OPEN];

        /** saddle is how far below the shoulders a rider sits, in blocks. */
        public void sit(boolean riding, double saddle) {
            seat = riding ? saddle : Double.MAX_VALUE;
        }

        /** down is how far the head is bent down, in radians. */
        public void look(double down) {
            nod = down;
        }
    }

    /** Places along a wing that open one after the other. */
    static final int OPEN = 4;

    private static final double DEGREES = Math.PI / 180;

    private final Chain cape = new Chain(line(13, 0, 0.0, 0.15, 0, 1.2, 0.1), 0, 0.022, 0.06, 0.146);
    private final Chain tail = new Chain(tailRest(), 0.11, 0.001, 0.12, 0.19);
    /** Long soft things standing on the head: rabbit ears, the end of a pointed hat. */
    private final Chain flop = new Chain(line(7, 0, -0.5, 0.02, 0, -0.62, 0.0), 0.2, 0.004, 0.14, -9);
    private final double[] now = new double[9];
    private final double[] before = new double[9];
    private final Pose pose = new Pose();
    private double x;
    private double y;
    private double z;
    private double yaw;
    private boolean started;
    private long ticks;
    private final double[] open = new double[OPEN];
    private final double[] openBefore = new double[OPEN];
    private final double[] openSpeed = new double[OPEN];

    public Motion() {
        // Lets everything settle, so nothing drops into place the first time it is seen.
        for (int i = 0; i < 80; i++) {
            tick(0, 0, 0, 0, true, false);
        }
    }

    private static double[][] line(int joints, double x, double y, double z, double dx, double dy, double dz) {
        double[][] out = new double[joints][];
        for (int i = 0; i < joints; i++) {
            double t = (double) i / (joints - 1);
            out[i] = new double[] {x + dx * t, y + dy * t, z + dz * t};
        }
        return out;
    }

    /** Hangs down and out, then sweeps to the left and up at the tip, so that its shape shows from behind. */
    private static double[][] tailRest() {
        double[] down = {42, 56, 58, 50, 30, 2, -28, -55, -74, -76};
        double[] left = {0, 8, 24, 42, 55, 58, 53, 38, 6, -45};
        double[][] out = new double[down.length + 1][];
        out[0] = new double[] {0, 0.62, 0.12};
        for (int i = 0; i < down.length; i++) {
            double fall = down[i] * DEGREES;
            double turn = left[i] * DEGREES;
            double[] p = out[i];
            out[i + 1] = new double[] {p[0] + Math.cos(fall) * Math.sin(turn) * 0.1, p[1] + Math.sin(fall) * 0.1,
                p[2] + Math.cos(fall) * Math.cos(turn) * 0.1};
        }
        return out;
    }

    /** One game tick. bodyYaw is in degrees the way the game counts it. */
    public void tick(double px, double py, double pz, double bodyYaw, boolean onGround, boolean crouching) {
        double dx = px - x;
        double dy = py - y;
        double dz = pz - z;
        double turned = Math.IEEEremainder(bodyYaw - yaw, 360);
        if (!started || dx * dx + dy * dy + dz * dz > 16) {
            dx = dy = dz = turned = 0;
            started = true;
        }
        x = px;
        y = py;
        z = pz;
        yaw = bodyYaw;
        ticks++;
        double angle = bodyYaw * DEGREES;
        double forward = -Math.sin(angle) * dx + Math.cos(angle) * dz;
        double left = Math.cos(angle) * dx + Math.sin(angle) * dz;
        System.arraycopy(now, 0, before, 0, now.length);
        ease(0, onGround ? 0 : 1, 0.35);
        ease(1, onGround ? 0 : Math.clamp(-dy * 1.6 - 0.1, 0, 1), 0.2);
        ease(2, Math.clamp(Math.hypot(dx, dz) / 0.28, 0, 1), 0.25);
        ease(3, crouching ? 1 : 0, 0.35);
        // The model faces -z with its left at +x and y down; wind is what the player runs into.
        double breeze = 0.012 * Math.sin(ticks * 0.11) + 0.008 * Math.sin(ticks * 0.047 + 1);
        double side = -left - turned * DEGREES * 0.55;
        spring(4, side * 0.55 + breeze * 0.4);
        spring(5, forward * 0.6 + 0.01 * Math.sin(ticks * 0.09));
        spring(6, dy * 0.35);
        now[7] = before[7] + 0.075 + 0.5 * now[0] * (1 - 0.75 * now[1]) + 0.12 * now[2];
        now[8] = before[8] + 0.05 * now[2];
        for (int i = 0; i < OPEN; i++) {
            openBefore[i] = open[i];
            double goal = i == 0 ? now[0] : (now[0] + openBefore[i - 1]) / 2;
            openSpeed[i] = openSpeed[i] * 0.55 + (goal - open[i]) * 0.38;
            open[i] = Math.clamp(open[i] + openSpeed[i], -0.2, 1.25);
        }
        // Air pushes back with the square of the speed: a cape hangs away at a walk and streams out at a sprint.
        double back = Math.min(0.8, Math.max(0, forward) * forward * 4.3) + Math.min(0, forward) * 0.05 + 0.012 + breeze;
        cape.tick(side * 1.5 + breeze, dy * 1.25, back + Math.abs(dy) * 0.35);
        tail.tick(side * 1.6 + 0.055 * Math.sin(ticks * 0.13) * (1 + now[2]), dy * 0.8, forward * 0.7);
        flop.tick(side * 1.2 + breeze, dy * 0.8, forward * 1.1);
    }

    private void ease(int i, double goal, double part) {
        now[i] += (goal - now[i]) * part;
    }

    private final double[] speed = new double[8];

    /** Overshoots a little before it comes to rest. */
    private void spring(int i, double goal) {
        speed[i] = speed[i] * 0.72 + (goal - now[i]) * 0.24;
        now[i] = Math.clamp(now[i] + speed[i], -0.35, 0.35);
    }

    public Pose pose(double part, long millis) {
        double p = Math.clamp(part, 0, 1);
        pose.time = millis % 3_600_000L / 1000.0;
        pose.air = at(0, p);
        pose.fall = at(1, p);
        pose.speed = at(2, p);
        pose.crouch = at(3, p);
        pose.swayX = at(4, p);
        pose.swayZ = at(5, p);
        pose.swayY = at(6, p);
        pose.beat = at(7, p);
        pose.run = at(8, p);
        for (int i = 0; i < OPEN; i++) {
            pose.open[i] = openBefore[i] + (open[i] - openBefore[i]) * p;
        }
        pose.cape = cape.at(p);
        pose.tail = tail.at(p);
        pose.flop = flop.at(p);
        return pose;
    }

    private double at(int i, double p) {
        return before[i] + (now[i] - before[i]) * p;
    }
}
