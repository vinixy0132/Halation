package com.vinixy.vista.core;

public final class Colors {
    public static final int WHITE = 0xFFFFFFFF;

    private Colors() {
    }

    public static int mix(int from, int to, double amount) {
        double t = Math.clamp(amount, 0, 1);
        int result = 0;
        for (int shift = 0; shift <= 24; shift += 8) {
            int a = from >>> shift & 0xFF;
            int b = to >>> shift & 0xFF;
            result |= (int) Math.round(a + (b - a) * t) << shift;
        }
        return result;
    }

    /** How bright a colour looks, from 0 to 1. */
    public static double light(int argb) {
        return 0.2126 * Math.pow((argb >> 16 & 255) / 255.0, 2.2) + 0.7152 * Math.pow((argb >> 8 & 255) / 255.0, 2.2)
                + 0.0722 * Math.pow((argb & 255) / 255.0, 2.2);
    }

    /** Scales how opaque a colour is. */
    public static int fade(int argb, double amount) {
        int alpha = (int) Math.round((argb >>> 24) * Math.clamp(amount, 0, 1));
        return alpha << 24 | argb & 0xFFFFFF;
    }

    /** A soft colour that goes around the colour wheel every six seconds. */
    public static int rainbow(long millis) {
        double hue = Math.floorMod(millis, 6000L) / 1000.0;
        int result = 0xFF;
        for (int offset : new int[] {0, 4, 2}) {
            double wave = Math.abs((hue + offset) % 6 - 3) - 1;
            result = result << 8 | (int) Math.round(255 * (0.4 + 0.6 * Math.clamp(wave, 0, 1)));
        }
        return result;
    }

    /** Red when nearly broken, through amber, to green when undamaged. */
    public static int durability(double fraction) {
        int red = 0xFFFF5C5C;
        int amber = 0xFFFFC857;
        int green = 0xFF6EE7A0;
        return fraction < 0.5 ? mix(red, amber, fraction * 2) : mix(amber, green, fraction * 2 - 1);
    }

    public static String format(int argb) {
        return String.format("#%08X", argb);
    }

    /** Reads #RRGGBB or #AARRGGBB, or gives the fallback when the text is not a colour. */
    public static int parse(String text, int fallback) {
        if (text == null || !text.strip().matches("#?([0-9a-fA-F]{6}|[0-9a-fA-F]{8})")) {
            return fallback;
        }
        String hex = text.strip().replace("#", "");
        int value = Integer.parseUnsignedInt(hex, 16);
        return hex.length() == 6 ? value | 0xFF000000 : value;
    }
}
