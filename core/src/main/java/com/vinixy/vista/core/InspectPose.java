package com.vinixy.vista.core;

/**
 * Where a weapon is while it is looked at, compared to how the hand usually holds it: moved in blocks and turned in
 * degrees. All zeros is the resting pose. yaw decides which side of the blade faces you, pitch leans it and roll turns it
 * on the screen, in this order. Written for the right hand.
 */
public record InspectPose(double x, double y, double z, double yaw, double pitch, double roll) {
    public static final InspectPose REST = new InspectPose(0, 0, 0, 0, 0, 0);

    public InspectPose plus(InspectPose o, double amount) {
        return new InspectPose(x + o.x * amount, y + o.y * amount, z + o.z * amount, yaw + o.yaw * amount,
                pitch + o.pitch * amount, roll + o.roll * amount);
    }

    /** The same pose without whole turns, so that the way back from it is short. */
    InspectPose unwound() {
        return new InspectPose(x, y, z, unwound(yaw), unwound(pitch), unwound(roll));
    }

    private static double unwound(double degrees) {
        return degrees - Math.rint(degrees / 360) * 360;
    }

    /** The largest difference in position, in blocks. */
    double shift(InspectPose o) {
        return Math.sqrt((x - o.x) * (x - o.x) + (y - o.y) * (y - o.y) + (z - o.z) * (z - o.z));
    }

    /** How far apart two poses are turned, in degrees. */
    double turn(InspectPose o) {
        double[] a = matrix();
        double[] b = o.matrix();
        double trace = 0;
        for (int i = 0; i < 9; i++) {
            trace += a[i] * b[i];
        }
        return Math.toDegrees(Math.acos(Math.clamp((trace - 1) / 2, -1, 1)));
    }

    /** Row by row: roll about z, after pitch about x, after yaw about y. */
    public double[] matrix() {
        double cy = Math.cos(Math.toRadians(yaw));
        double sy = Math.sin(Math.toRadians(yaw));
        double cp = Math.cos(Math.toRadians(pitch));
        double sp = Math.sin(Math.toRadians(pitch));
        double cr = Math.cos(Math.toRadians(roll));
        double sr = Math.sin(Math.toRadians(roll));
        return new double[] {cr * cy - sr * sp * sy, -sr * cp, cr * sy + sr * sp * cy,
            sr * cy + cr * sp * sy, cr * cp, sr * sy - cr * sp * cy,
            -cp * sy, sp, cp * cy};
    }
}
