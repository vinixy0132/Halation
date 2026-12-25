package com.vinixy.vista.core;

/**
 * Land far away on the horizon. Every layer is a band between a lower and an upper edge, given in degrees above the
 * horizon for each compass direction, so the same shapes work for the world's sky and for painted pictures.
 */
public enum Scenery {
    NONE(0), HILLS(3), PEAKS(3), SNOW_PEAKS(3), LONE_MOUNTAIN(3), PINES(3), VOLCANO(3), SPIRES(3), ISLANDS(3), CITY(3);

    /** The big mountain stands just beside whatever hangs in the sky. */
    private static final double SUMMIT = 232;

    public final int layers;

    Scenery(int layers) {
        this.layers = layers;
    }

    /** Upper edge. Layer 0 is the furthest away. */
    double high(int layer, double degrees) {
        double near = layer / 2.0;
        return switch (this) {
            case NONE -> -20;
            case HILLS -> 5.5 - near * 3.4 + 2.6 * wave(degrees, 14, layer) + 0.8 * wave(degrees, 60, layer + 9);
            case PEAKS -> 1.2 + (1 - near * 0.62) * 13 * ridges(degrees, layer);
            case SNOW_PEAKS -> layer == 2 ? pines(degrees, layer, 1.2) : 2 + (1 - near * 0.6) * 17 * ridges(degrees, layer + 4);
            case LONE_MOUNTAIN -> switch (layer) {
                case 0 -> Math.max(cone(degrees, SUMMIT, 21, 30, 1.1), 1 + 2.4 * wave(degrees, 18, 21));
                case 1 -> 2.6 + 2.2 * wave(degrees, 16, 22) + 0.5 * wave(degrees, 70, 23);
                default -> 1.2 + 1.5 * wave(degrees, 12, 24) + 0.6 * wave(degrees, 140, 25);
            };
            case PINES -> layer == 0 ? 3 + 7 * ridges(degrees, 31) : pines(degrees, layer, 3.4 - layer * 0.5);
            case VOLCANO -> switch (layer) {
                case 0 -> 2 + 8 * ridges(degrees, 41);
                case 1 -> Math.max(cone(degrees, SUMMIT, 19, 24, 2.6), 0.5 + 4 * ridges(degrees, 42));
                default -> 0.5 + 4.4 * ridges(degrees, 43);
            };
            case SPIRES -> Math.max(1.2 + 1.6 * wave(degrees, 20, 51 + layer), spires(degrees, layer));
            case ISLANDS -> {
                Island i = island(layer, degrees);
                yield i == null ? -20 : i.middle + (0.5 + 1.3 * trees(degrees)) * i.shape(degrees, 0.35);
            }
            case CITY -> building(layer, degrees);
        };
    }

    /** Lower edge. Land reaches below the horizon; islands float. */
    double low(int layer, double degrees) {
        if (this != ISLANDS) {
            return -12;
        }
        Island i = island(layer, degrees);
        if (i == null) {
            return -20;
        }
        double rough = 0.75 + 0.5 * wave(degrees, 200, 63);
        return i.middle - i.half * 0.62 * i.shape(degrees, 0.9) * rough;
    }

    /** Colour of a point on a layer that lies between its two edges. Far layers fade into the air. */
    int color(Look look, int layer, double degrees, double height, double low, double high) {
        double near = layer / 2.0;
        int land = look.land();
        double below = high - height;
        switch (this) {
            case SNOW_PEAKS, LONE_MOUNTAIN -> {
                boolean snowy = this == SNOW_PEAKS ? layer < 2 : layer == 0;
                double line = this == SNOW_PEAKS ? 4.5 : 12.5;
                double cover = height - line + 2.5 * (wave(degrees, 240, 71) - 0.5) - below * 0.25;
                if (snowy && cover > 0) {
                    int snow = Colors.mix(0xFFFFFF, look.horizon(), 0.25);
                    // One side of every slope catches the light.
                    double lit = high(layer, degrees + 1.7) > high(layer, degrees - 1.7) ? 0.35 : 0;
                    land = Colors.mix(land, Colors.mix(snow, look.middle(), lit), Math.min(1, cover * 0.8));
                }
            }
            case VOLCANO -> {
                if (layer == 1) {
                    double off = Math.abs(degrees - SUMMIT);
                    double crater = Math.max(0, 1 - below / 2.6) * Math.max(0, 1 - off / 4);
                    double flow = Math.pow(Math.max(0, 1 - Math.abs(wave(degrees + height * 0.35, 150, 72) - 0.5) * 7), 2)
                            * Math.max(0, 1 - off / (3 + below * 0.7)) * Math.max(0, 1 - below / 15);
                    land = Colors.mix(land, 0xFF7A2E, Math.min(1, crater + flow));
                    land = Colors.mix(land, 0xFFE08A, Math.max(0, crater - 0.55));
                }
            }
            case SPIRES -> land = Colors.mix(land, look.nebula(), Math.max(0, 0.75 - below * 0.09));
            case ISLANDS -> {
                double grass = Math.max(0, 1 - below / 0.9);
                land = Colors.mix(Colors.mix(0x3F4A6E, look.top(), 0.3 + 0.12 * below), Colors.mix(land, 0x7CF2B0, 0.35), grass);
            }
            default -> {
            }
        }
        double air = this == ISLANDS ? 0.55 - near * 0.4 : 0.66 - near * 0.56;
        double mist = this == ISLANDS ? 0 : Math.max(0, 1 - Math.max(0, height) / 5) * (0.75 - near * 0.45);
        return Colors.mix(land, Colors.mix(look.horizon(), look.middle(), 0.45 * (1 - mist)), Math.max(air, Math.min(0.95, air + mist))) & 0xFFFFFF;
    }

    /** Whether a lit window is at this spot of the city. */
    static boolean window(int layer, double degrees, double height, double high) {
        if (height > high - 0.35 || height < 0.4) {
            return false;
        }
        double across = degrees / WINDOW;
        double up = height / WINDOW;
        return across - Math.floor(across) < 0.5 && up - Math.floor(up) < 0.55
                && Noise.at((int) Math.floor(across) * 131 + (int) Math.floor(up), 80 + layer) > 0.72;
    }

    static final double WINDOW = 0.4;

    private static double wave(double degrees, int count, int salt) {
        return Noise.smooth(degrees / 360 * count, count, 300 + salt);
    }

    /** Sharp mountain tops in several sizes, from 0 to 1. */
    private static double ridges(double degrees, int salt) {
        double sum = 0;
        double weight = 0.5;
        int count = 14;
        for (int i = 0; i < 6; i++) {
            sum += weight * (1 - Math.abs(wave(degrees + i * 7, count, 40 + salt * 11 + i) * 2 - 1));
            weight *= 0.5;
            count *= 2;
        }
        return sum * sum * 1.15;
    }

    private static double pines(double degrees, int layer, double tall) {
        double ground = 1 + 1.8 * wave(degrees, 13, 60 + layer);
        double best = 0;
        double spacing = 0.62 + layer * 0.14;
        int count = (int) Math.round(360 / spacing);
        int cell = (int) Math.floor(degrees / 360 * count);
        for (int i = cell - 1; i <= cell + 1; i++) {
            int tree = Math.floorMod(i, count);
            double size = tall * (0.45 + 0.75 * Noise.at(tree, 61 + layer));
            double off = Math.abs(degrees / 360 * count - i - 0.2 - 0.6 * Noise.at(tree, 62 + layer)) * spacing;
            double shape = 1 - off / (size * 0.3);
            // Notches give the branches.
            best = Math.max(best, size * (shape - 0.1 * Math.abs(shape * 5 - Math.round(shape * 5))));
        }
        return ground + best;
    }

    private static double cone(double degrees, double middle, double tall, double wide, double flatTop) {
        double off = Math.max(0, Math.abs(degrees - middle) - flatTop);
        double t = Math.max(0, 1 - off / wide);
        double rough = 0.7 * (wave(degrees, 120, 73) - 0.5) + 0.35 * (wave(degrees, 300, 74) - 0.5);
        return tall * Math.pow(t, 2.1) + rough;
    }

    private static double spires(double degrees, int layer) {
        int count = 46 + layer * 14;
        double best = -20;
        int cell = (int) Math.floor(degrees / 360 * count);
        for (int i = cell - 1; i <= cell + 1; i++) {
            int spire = Math.floorMod(i, count);
            double tall = (4 + 17 * Math.pow(Noise.at(spire, 52 + layer), 2.4)) * (1 - layer * 0.24);
            double wide = 0.7 + tall * 0.1;
            double at = (i + 0.2 + 0.6 * Noise.at(spire, 53 + layer)) * 360 / count;
            double lean = (Noise.at(spire, 54) - 0.5) * wide * 1.2;
            double off = degrees - at;
            double side = off < lean ? (lean - off) / (wide + lean) : (off - lean) / (wide - lean);
            best = Math.max(best, tall * (1 - side) + 1);
        }
        return best;
    }

    private static double building(int layer, double degrees) {
        int count = 150 - layer * 28;
        int cell = Math.floorMod((int) Math.floor(degrees / 360 * count), count);
        double tall = 2 + (12 - layer * 3) * Math.pow(Noise.at(cell, 90 + layer), 2.2);
        double inside = degrees / 360 * count - Math.floor(degrees / 360 * count);
        // Some towers narrow near the top or carry a mast.
        double kind = Noise.at(cell, 93 + layer);
        if (kind > 0.7 && inside > 0.3 && inside < 0.7) {
            tall += 1.2;
        }
        if (kind > 0.9 && Math.abs(inside - 0.5) < 0.045) {
            tall += 2;
        }
        return inside < 0.05 ? 1 : tall;
    }

    private record Island(double at, double middle, double half) {
        double shape(double degrees, double power) {
            double t = (degrees - at) / half;
            return Math.pow(Math.max(0, 1 - t * t), power);
        }
    }

    private static Island island(int layer, double degrees) {
        int count = 9 + layer * 2;
        int i = Math.floorMod((int) Math.floor(degrees / 360 * count), count);
        double half = (5 + 6 * Noise.at(i, 64 + layer)) * (0.65 + layer * 0.25);
        double at = (i + 0.5) * 360 / count;
        return Math.abs(degrees - at) >= half ? null
                : new Island(at, 6 + layer * 1.5 + 15 * Noise.at(i, 65 + layer), half);
    }

    private static double trees(double degrees) {
        return Math.pow(wave(degrees, 330, 66), 2) + 0.4 * wave(degrees, 90, 67);
    }
}
