package com.vinixy.vista.core;

/** The weather you see. Whether it really rains, for fire, crops and tridents, stays up to the world. */
public enum Weather {
    AS_IT_IS(0, 0), CLEAR(0, 0), RAIN(1, 0), SNOW(1, 0), STORM(1, 1);

    private final double rain;
    private final double thunder;

    Weather(double rain, double thunder) {
        this.rain = rain;
        this.thunder = thunder;
    }

    public boolean changes() {
        return this != AS_IT_IS;
    }

    /** Fades from one weather to the next. */
    public static final class Fade {
        private static final double SPEED = 0.7;
        private double own;
        private double rain;
        private double thunder;

        public void advance(Weather wanted, double seconds) {
            double step = SPEED * seconds;
            own = toward(own, wanted.changes() ? 1 : 0, step);
            if (wanted.changes()) {
                rain = toward(rain, wanted.rain, step);
                thunder = toward(thunder, wanted.thunder, step);
            } else if (own == 0) {
                rain = 0;
                thunder = 0;
            }
        }

        private static double toward(double from, double to, double step) {
            return from + Math.clamp(to - from, -step, step);
        }

        public float rain(float real) {
            return (float) (real + (rain - real) * own);
        }

        public float thunder(float real) {
            return (float) (real + (thunder - real) * own);
        }
    }
}
