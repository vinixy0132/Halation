package com.vinixy.vista.core;

/** The small pixel models in the rebuilt kill effects. Their y points up, their front looks towards -z. */
final class ClassicModels {
    /** Eye sockets and mouth of the ghost. */
    private static final int HOLLOW = 0xFF07303F;
    private static final int[] PALE = {0xFF2E8EA6, 0xFF4FB4C4, 0xFF7ED2DA, 0xFFA9E8EA, 0xFFCFF7F4, 0xFFEBFFFC};
    private static final int[] IRON = Pix.ramp(0x4A5260, 6);
    private static final int[] WOOD = Pix.ramp(0x6B4326, 6);
    private static final int[] BONE = Pix.ramp(0x4B4650, 7);
    private static final int[] EMERALD = Pix.ramp(0x1FBF62, 6);
    private static final int[] RED = Pix.ramp(0xD23A30, 6);
    private static final int[] ROCK = Pix.ramp(0x4A3B3C, 7);

    /** Colours that also shine. No other part of a model uses exactly these. */
    static final int SOUL_LIGHT = 0xFF7DF3EE;
    static final int SOUL_CORE = 0xFFE4FFFB;
    static final int EDGE = 0xFF5FE6E4;
    static final int EYE = 0xFF38D9F2;
    static final int LAVA = 0xFFFF9A2B;
    static final int LAVA_CORE = 0xFFFFE07A;
    static final int GEM = 0xFF8CFFB4;
    static final int IRIS = 0xFF62F5C8;

    static final Voxels GHOST = Voxels.of(-8, 0, -6, 8, 30, 6, ClassicModels::ghost);
    static final Voxels GHOST_ARM = Voxels.of(-3, -10, -3, 3, 1, 3, (x, y, z) -> {
        double thick = y > -7 ? 1.7 : 2.3;
        return Math.max(Math.abs(x), Math.abs(z)) > thick || Math.hypot(x, z) > thick * 1.25 ? 0
                : tone(PALE, 0.8 + y * 0.04 - x * 0.05);
    });
    static final Voxels LANTERN = Voxels.of(-4, 0, -4, 4, 16, 4, ClassicModels::lantern);
    static final Voxels TOTEM = Voxels.of(-10, 0, -5, 10, 23, 5, ClassicModels::totem);
    static final Voxels ROCKET = Voxels.of(-4, -14, -4, 4, 14, 4, ClassicModels::rocket);
    static final Voxels SCYTHE = scythe();
    static final Voxels EYEBALL = Voxels.of(-8, -8, -8, 8, 8, 8, ClassicModels::eyeball);
    static final Voxels TNT = Voxels.of(-8, 0, -8, 8, 20, 8, ClassicModels::tnt);
    static final Voxels POPPER = Voxels.of(-5, 0, -5, 5, 15, 5, ClassicModels::popper);
    static final Voxels SKULL = Voxels.of(-12, 0, -8, 12, 18, 9, ClassicModels::skull);
    static final Voxels JAW = Voxels.of(-6, -5, -8, 6, 1, 3, ClassicModels::jaw);
    static final Voxels METEOR = Voxels.of(-10, -10, -10, 10, 10, 10, ClassicModels::meteor);
    static final Voxels FEATHER = feather();
    static final Voxels HAY = Voxels.of(-5, -4, -4, 5, 4, 4, (x, y, z) -> Math.abs(Math.abs(x) - 2.5) < 0.6
            ? tone(RED, 0.5 + 0.03 * y) : tone(ClassicKit.GOLD,
                    0.62 + 0.05 * y + 0.34 * (Noise.at((int) (y + 9) * 7 + (int) (z + 9) + (int) (x + 9) / 3 * 71, 660)
                    - 0.5)));
    static final Voxels CRATE = Voxels.of(-4, -4, -4, 4, 4, 4, (x, y, z) -> {
        int edges = (Math.abs(x) > 3 ? 1 : 0) + (Math.abs(y) > 3 ? 1 : 0) + (Math.abs(z) > 3 ? 1 : 0);
        return tone(WOOD, edges > 1 ? 0.86 : (int) Math.floor(y + 8) % 3 == 0 ? 0.28
                : 0.55 + 0.3 * (Noise.at((int) (y + 8) / 3 * 5 + (int) x, 661) - 0.5));
    });

    private ClassicModels() {
    }

    private static int tone(int[] ramp, double t) {
        return Pix.tone(ramp, t);
    }

    private static double grain(double x, double y, double z, int salt) {
        return Noise.at((int) Math.floor(x) * 73 + (int) Math.floor(y) * 179 + (int) Math.floor(z) * 283, 650 + salt) - 0.5;
    }

    private static int ghost(double x, double y, double z) {
        double side = Math.abs(x);
        double deep = Math.abs(z);
        if (y > 16) {
            double corner = Math.max(side - 4.6, 0) + Math.max(deep - 3.6, 0) + Math.max(y - 27.6, 0) + Math.max(18 - y, 0);
            if (side > 6 || deep > 5 || corner > 2.1) {
                return 0;
            }
            boolean socket = z < -3 && side > 1.4 && side < 4 && y > 20.5 - (side > 3 ? -1 : 0) && y < 25;
            boolean mouth = z < -3 && side < (y < 18.5 ? 0.9 : 1.6) && y > 17.2 && y < 19.6;
            if (socket || mouth) {
                return z < -4 ? 0 : HOLLOW;
            }
            boolean cheek = z < -4 && side > 3.6 && y > 18.8 && y < 20;
            return cheek ? 0xFF8FC8E8 : tone(PALE, 0.52 + (y - 20) * 0.045 - x * 0.02 + 0.1 * grain(x, y, z, 1));
        }
        double wide = y < 14 ? 1.2 + 4.2 * Math.pow(y / 14, 0.8) : 4.6;
        double thick = wide * 0.66;
        double tatter = y < 5 ? 1.6 * grain(x, 0, z, 2) : 0;
        if (side > wide + tatter || deep > thick + tatter || side / wide + deep / thick > 1.75) {
            return 0;
        }
        // Folds of cloth run down the body.
        double fold = 0.12 * Math.sin(x * 1.7 + y * 0.18) * Math.min(1, (17 - y) / 5);
        return tone(PALE, 0.26 + 0.03 * y + fold - (y > 14.8 ? 0.22 : 0) + 0.08 * grain(x, y, z, 3));
    }

    private static int lantern(double x, double y, double z) {
        double side = Math.max(Math.abs(x), Math.abs(z));
        double low = Math.min(Math.abs(x), Math.abs(z));
        if (y > 12) {
            boolean ring = Math.abs(z) < 1 && Math.abs(Math.hypot(x, y - 13.6) - 1.7) < 0.75;
            return ring ? tone(IRON, 0.6) : 0;
        }
        if (y > 10) {
            return side < (y > 11 ? 2 : 3) ? tone(IRON, y > 11 ? 0.95 : 0.7) : 0;
        }
        if (y < 1 || y > 9) {
            return side < 4 ? tone(IRON, 0.35 + 0.2 * low / 4 + (y > 9 ? 0.25 : 0)) : 0;
        }
        if (side > 3 && low > 2) {
            return tone(IRON, 0.5 + 0.03 * y);
        }
        return side > 3 ? 0 : low < 1.4 && y > 2 && y < 7 ? SOUL_CORE : SOUL_LIGHT;
    }

    /** A squat golden idol with a crown of rays, emerald eyes and stubby wings. */
    private static int totem(double x, double y, double z) {
        double side = Math.abs(x);
        int[] gold = ClassicKit.GOLD;
        double light = 0.54 + (y - 9) * 0.018 - x * 0.012 + 0.1 * grain(x, y, z, 4);
        if (y > 18) {
            double ray = Math.min(side * 1.3 + (y - 18) * 0.42, Math.abs(side - 3.6) * 1.6 + (y - 18) * 0.6);
            return Math.abs(z) < 1 && ray < 1.9 ? tone(gold, 0.68 + (y - 18) * 0.07) : 0;
        }
        if (y > 9) {
            if (side > 5 || Math.abs(z) > 3.6 - (side > 4 ? 1 : 0) || y > 17 && side > 4) {
                boolean nose = side < 1 && y < 14 && z < 0 && z > -5;
                boolean ear = side < 6 && Math.abs(z) < 1 && y > 11 && y < 14;
                return nose ? tone(gold, 0.9) : ear ? tone(gold, 0.34) : 0;
            }
            if (z < -2 && side > 1 && side < 4 && y > 12 && y < 15) {
                return side < 2 || y < 13 ? EMERALD[3] : GEM;
            }
            boolean brow = z < -2 && y > 15 && y < 16.5 - side * 0.12;
            boolean mouth = z < -2 && y > 10 && y < 11 && side < 3;
            return tone(gold, mouth ? 0.05 : brow ? 0.95 : y > 17 || y < 10 ? 0.26 : z < -2 && side < 4.1 && y > 11.5 ? 0.3
                    : light + 0.12);
        }
        if (y < 2) {
            return side < 5 && Math.abs(z) < 4 ? tone(gold, y < 1 ? 0.2 : 0.62) : 0;
        }
        if (side > 3.9) {
            double out = side - 4;
            boolean wing = Math.abs(z - 0.5) < 1.1 && y > 3.2 + out * 0.7 - (int) out % 2 && y < 8.4 + out * 0.45
                    && side < 9.4;
            return wing ? tone(gold, y > 7.4 + out * 0.4 ? 0.9 : (int) out % 2 == 0 ? 0.5 : 0.74) : 0;
        }
        if (Math.abs(z) > 2.6) {
            boolean gem = z < 0 && z > -4 && side + Math.abs(y - 6) < 2.3;
            return gem ? side < 1 ? GEM : EMERALD[4] : 0;
        }
        return tone(gold, y > 8 ? 0.24 : (int) y % 3 == 0 ? 0.46 : light + 0.2);
    }

    private static int rocket(double x, double y, double z) {
        double r = Math.hypot(x, z);
        if (y > 8) {
            return r < (14 - y) * 0.62 ? tone(RED, 0.72 - x * 0.09 - (y < 9 ? 0.35 : 0)) : 0;
        }
        if (y > -4) {
            if (r > 3.1) {
                return 0;
            }
            double band = (y * 0.9 + Math.atan2(z, x) / Math.TAU * 7 + 14) % 7;
            return band < 3.5 ? tone(RED, 0.55 - x * 0.1) : tone(ClassicKit.CLOUD, 0.5 - x * 0.12);
        }
        if (y > -7 && r < 4 && (Math.abs(x) < 0.9 || Math.abs(z) < 0.9) && r < y + 9.5) {
            return tone(ClassicKit.GOLD, 0.6);
        }
        if (y > -5 && r < 2) {
            return IRON[0];
        }
        return Math.abs(x - 2.5) < 0.6 && Math.abs(z) < 0.6 && y < -4 ? tone(WOOD, 0.75) : 0;
    }

    /** The shaft stands upright through the middle, the blade reaches to -x. */
    private static Voxels scythe() {
        int h = 46;
        int[] steel = Pix.ramp(0x3E4658, 7);
        Pix art = new Pix(34, h);
        art.stroke(27.5, 4, 25.5, h - 2, 1.6, 1.4, Pix.ramp(0x5A3A2C, 6));
        for (int y : new int[] {15, 24, 25, 33}) {
            art.rect(24, y, 5, 1, tone(ClassicKit.GOLD, y == 24 ? 0.8 : 0.5));
        }
        for (int x = 0; x < 29; x++) {
            // Both edges of the blade are arcs that meet in the tip at the left.
            double t = x / 29.0;
            double top = 15.5 - 14 * Math.sin(Math.pow(t, 0.72) * Math.PI * 0.62);
            double low = 16.5 - 7 * Math.sin(Math.pow(t, 0.8) * Math.PI * 0.55);
            for (int y = (int) top; y < low; y++) {
                double in = (y + 0.5 - top) / (low - top);
                boolean groove = Math.abs(in - 0.38) < 0.09 && t > 0.2 && t < 0.86;
                art.set(x, y, y + 1 >= low ? EDGE : y == (int) top ? tone(steel, 0.12) : groove ? tone(steel, 0.2)
                        : tone(steel, 0.86 - in * 0.55 + 0.12 * (Noise.at(x * 3 + y * 41, 662) - 0.5)));
            }
        }
        art.disc(27, 6.5, 3.2, tone(ClassicKit.GOLD, 0.35));
        art.disc(26.8, 6.2, 2.2, tone(ClassicKit.GOLD, 0.75));
        art.disc(26.6, 6, 1.1, SOUL_LIGHT);
        return Voxels.of(-27, -30, -2, 7, h - 30, 2, (x, y, z) -> {
            int argb = art.get((int) (x + 27), (int) (h - 30 - y));
            boolean thin = argb == EDGE || x < 0 - 4;
            return thin && Math.abs(z) > 1 ? 0 : argb;
        });
    }

    private static int eyeball(double x, double y, double z) {
        double r = Math.sqrt(x * x + y * y + z * z);
        if (r > 7.6) {
            return 0;
        }
        double off = Math.hypot(x, y);
        if (z < 0 && off < 4.6) {
            double slit = Math.abs(x) / 1.5 + Math.pow(Math.abs(y) / 3.9, 2);
            return slit < 1 ? 0xFF061A18 : off > 3.8 ? 0xFF0E4A44 : IRIS;
        }
        double vein = Math.abs(Noise.flat(x * 0.35 + 40, y * 0.35 + z * 0.3 + 40, 663) - 0.5);
        int[] skin = {0xFF0A2A33, 0xFF0F4243, 0xFF17605A, 0xFF25867A, 0xFF3BAF98, 0xFF74D9BC};
        return tone(skin, 0.5 + y * 0.055 - x * 0.02 - (vein < 0.06 ? 0.22 : 0) + 0.1 * grain(x, y, z, 5));
    }

    private static int tnt(double x, double y, double z) {
        double side = Math.max(Math.abs(x), Math.abs(z));
        double low = Math.min(Math.abs(x), Math.abs(z));
        if (y > 16) {
            return Math.max(Math.abs(x), Math.abs(z)) < 1 ? tone(WOOD, 0.9 - (20 - y) * 0.1) : 0;
        }
        // Four by four sticks with rounded edges, held together by a paper band.
        double stick = Math.abs(((low + 16) % 4) - 2);
        boolean band = y > 5 && y < 11;
        if (side > (band ? 8 : 7.4) || low > 7.4 && side > 7.4 && !band) {
            return 0;
        }
        if (!band) {
            if (y > 15 || y < 1) {
                double in = Math.hypot((Math.abs(x) % 4) - 2, (Math.abs(z) % 4) - 2);
                return in > 2.2 ? tone(RED, 0.05) : tone(RED, in < 0.9 ? 0.2 : 0.62);
            }
            return tone(RED, stick > 1 ? 0.16 : 0.72 - low * 0.02 + 0.02 * y);
        }
        if (y < 6 || y > 10) {
            return 0xFFB9AFA2;
        }
        // The sign on the band is a black flame.
        double across = Math.abs(x) > Math.abs(z) ? z : x;
        double up = y - 6;
        boolean mark = Math.abs(across + (up > 3 ? 0.5 : 0)) < 2.6 - up * 0.55;
        return mark ? 0xFF2A2226 : 0xFFF1E9DC;
    }

    private static int popper(double x, double y, double z) {
        double r = Math.hypot(x, z);
        double wide = 1.4 + y * 0.24;
        if (r > wide || y > 13 && r < wide - 1.3) {
            return 0;
        }
        if (y > 13) {
            return tone(ClassicKit.GOLD, 0.85);
        }
        if (y < 1) {
            return tone(ClassicKit.GOLD, 0.5);
        }
        double spiral = (y * 0.55 + Math.atan2(z, x) / Math.TAU * 4 + 12) % 4;
        return spiral < 1 ? 0xFFFFFFFF : spiral < 2 ? 0xFFFF5470 : spiral < 3 ? 0xFFFFD23E : 0xFF35C8F0;
    }

    /** A horned skull. The jaw is a model of its own, so the mouth can open. */
    private static int skull(double x, double y, double z) {
        double side = Math.abs(x);
        // Horns grow out of the temples, sweep outwards and point up.
        double grow = Math.clamp((side - 6) / 5, 0, 1);
        double hornY = 9 + 1.4 * grow + Math.max(0, side - 9) * 2.2;
        double horn = 2.1 - 1.2 * Math.clamp((y - 8) / 9, 0, 1);
        if (side > 6 && Math.abs(z - 0.5) < horn && (Math.abs(y - hornY) < horn + 0.3 || side > 9.4
                && side < 9.4 + horn * 1.3 && y > 9)) {
            return tone(BONE, 0.95 - 0.05 * (y - 8) + ((int) (y + side) % 3 == 0 ? -0.2 : 0));
        }
        double dome = Math.pow(side / 6.6, 3) + Math.pow(Math.abs(z - 0.5) / 7.6, 3) + Math.pow(Math.max(0, y - 6) / 8.2, 3);
        double narrow = y < 4 ? 4.6 : 6.4;
        if (dome > 1 || side > narrow || y < 3 && z > 1) {
            return 0;
        }
        boolean front = z < -4;
        // Slanted sockets, a nose hole and teeth.
        boolean socket = front && side > 1.2 && side < 5.2 && y > 5 + (side < 2.2 ? 0.8 : 0) && y < 7.4 + side * 0.55;
        if (socket) {
            return z < -5.4 ? 0 : side > 2 && side < 4.2 && y > 5.8 && y < 8.4 ? EYE : 0xFF0A0B10;
        }
        if (front && side < 1.1 && y > 3.6 && y < 5.6 - side * 0.6) {
            return z < -6 ? 0 : 0xFF0C0A0E;
        }
        if (y < 2) {
            return z > -5 || (int) (side + 0.5) % 2 == 1 && y < 1 ? 0 : tone(BONE, (int) (side + 0.5) % 2 == 1 ? 0.3 : 0.98);
        }
        boolean brow = front && y > 7.4 + side * 0.55 && y < 8.8 + side * 0.55;
        double crack = Math.abs(x - 1.5 - 1.1 * Math.sin(y * 1.3));
        double shade = 0.6 + (y - 8) * 0.024 - x * 0.012 + (brow ? 0.28 : 0) - (crack < 0.6 && y > 9 && z < 2 ? 0.4 : 0);
        return tone(BONE, shade + 0.14 * grain(x, y, z, 6));
    }

    private static int jaw(double x, double y, double z) {
        double side = Math.abs(x);
        boolean bone = y < -1 && side < 4.8 - Math.max(0, -2.5 - y) * 0.7 && z < -4.4 + (side > 3.4 ? 7 : 0)
                && z > -7 - y * 0.1 - 1;
        if (bone) {
            return tone(BONE, 0.62 + y * 0.08 + 0.12 * grain(x, y, z, 7));
        }
        if (side > 3.4 && side < 4.8 && z > -1 && z < 2 && y < 1) {
            return tone(BONE, 0.4);
        }
        return y > -1 && z < -5 && z > -7 && side < 4 && (int) (side + 0.5) % 2 == 0 && y < 1 ? tone(BONE, 0.98) : 0;
    }

    private static int meteor(double x, double y, double z) {
        double r = Math.sqrt(x * x + y * y + z * z);
        double lump = 7.4 + 3.6 * (Noise.flat(x * 0.24 + z * 0.1 + 50, y * 0.24 + z * 0.17 + 50, 664) - 0.5)
                + 2.2 * (Noise.flat(z * 0.3 + 70, x * 0.2 - y * 0.2 + 70, 665) - 0.5);
        if (r > lump) {
            return 0;
        }
        double vein = Math.min(Math.abs(Noise.flat(x * 0.3 + 30, y * 0.3 + z * 0.22 + 30, 666) - 0.5),
                Math.abs(Noise.flat(z * 0.34 + 20, y * 0.3 - x * 0.2 + 20, 667) - 0.5));
        if (vein < 0.02) {
            return LAVA_CORE;
        }
        return vein < 0.045 ? LAVA : tone(ROCK, 0.42 + 0.035 * y + 0.4 * grain(x, y, z, 8) + (r > 8 ? 0.16 : 0));
    }

    private static Voxels feather() {
        int[] white = {0xFF8E9DB6, 0xFFB4C1D4, 0xFFD3DCE8, 0xFFECF1F7, 0xFFFFFFFF};
        return Voxels.of(-4, -9, 0, 4, 9, 1, (x, y, z) -> {
            double bow = x + 0.03 * y * y - 0.8;
            double wide = y < -5 ? 0.6 : 2.9 * Math.sqrt(Math.max(0, 1 - Math.pow((y - 1) / 8.2, 2)));
            boolean split = (int) Math.floor(y * 0.9 - Math.abs(bow) + 20) % 5 == 0 && Math.abs(bow) > 1.4;
            if (Math.abs(bow) > wide || split) {
                return 0;
            }
            return Math.abs(bow) < 0.6 ? white[1] : tone(white, 0.72 - bow * 0.12 - (Math.abs(bow) > wide - 1 ? 0.25 : 0));
        });
    }
}
