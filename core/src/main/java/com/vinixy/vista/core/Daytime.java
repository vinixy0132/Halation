package com.vinixy.vista.core;

/** The time of day in your own sky. The world keeps its own, so nobody else sees it and mobs do not care. */
public enum Daytime {
    AS_IT_IS(-1), MORNING(7), NOON(12), SUNSET(18.3), NIGHT(24), MY_OWN(-1);

    private static final int DAY = 24_000;
    private static final int HOUR = DAY / 24;
    /** The game's day begins at six in the morning. */
    private static final int BEGINS = 6;

    private final double hour;

    Daytime(double hour) {
        this.hour = hour;
    }

    /** In the game's ticks, from 0 to 24000, or -1 when the world decides. */
    public double ticks(double own) {
        double at = this == MY_OWN ? own : hour;
        return at < 0 ? -1 : wrap((at - BEGINS) * HOUR);
    }

    private static double wrap(double ticks) {
        return ticks - Math.floor(ticks / DAY) * DAY;
    }

    /**
     * The time that lights the land: never one that is brighter than the real one, because only fullbright lets you see
     * more. Both in ticks of a day.
     */
    static double darker(double real, double shown) {
        return fromNoon(shown) > fromNoon(real) ? shown : real;
    }

    private static double fromNoon(double ticks) {
        double away = Math.abs(wrap(ticks) - HOUR * 6);
        return Math.min(away, DAY - away);
    }

    /** Lets the sun travel to where it should be instead of jumping there. */
    public static final class Clock {
        private static final double SECONDS = 1.2;
        private double shift;
        private double wanted;
        private double from;
        private double since = SECONDS;

        /** Once a frame. real is the world's own time, target what ticks(..) said. */
        public void advance(long real, double target, double seconds) {
            double off = target < 0 ? 0 : wrap(target - real % DAY + DAY / 2.0) - DAY / 2.0;
            double jump = off - wanted;
            if (Math.abs(Math.abs(jump) - DAY) <= 40) {
                // The same place in the sky, only counted from the other side.
                shift += Math.signum(jump) * DAY;
                from += Math.signum(jump) * DAY;
                wanted += Math.signum(jump) * DAY;
            }
            // The world's own clock moves on by itself, which is no reason to travel.
            if (Math.abs(off - wanted) > 40 || target < 0 && wanted != 0) {
                from = shift;
                since = 0;
            }
            wanted = off;
            since = Math.min(SECONDS, since + seconds);
            double t = since / SECONDS;
            shift = from + (wanted - from) * t * t * (3 - 2 * t);
        }

        public boolean moved() {
            return shift != 0;
        }

        /** What the sky should think the time is. land is for whatever lights the ground. */
        public long time(long real, boolean land) {
            if (shift == 0) {
                return real;
            }
            long shown = real + Math.round(shift);
            // Before the first day of a world there is none, so it is the same hour of the next.
            shown += shown < 0 ? DAY : 0;
            return !land || darker(real % DAY, shown % DAY) != real % DAY ? shown : real;
        }
    }
}
