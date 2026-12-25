package sculpt;

/** One point on the surface while it is painted: where it is, which way it faces, and what the paint decides about it. */
final class Spot {
    double x;
    double y;
    double z;
    double nx;
    double ny;
    double nz;
    /** 0 to 1. */
    double r;
    double g;
    double b;
    /** 0 is cloth or stone, 1 mirrors its surroundings like polished metal. */
    double metal;
    /** How strong highlights are. */
    double gloss;
    /** How much edges are worn bright. */
    double wear;
    /** Takes the player's own colour. */
    boolean dye;
    /** Shines by itself, 0 to 1, in this colour. */
    double glow;
    double gr;
    double gg;
    double gb;
    /** 1 is lit normally, 0 ignores shadows. */
    double shade;

    void clear() {
        r = g = b = 0.8;
        metal = gloss = wear = glow = 0;
        dye = false;
        shade = 1;
    }

    Spot color(int rgb) {
        r = (rgb >> 16 & 255) / 255.0;
        g = (rgb >> 8 & 255) / 255.0;
        b = (rgb & 255) / 255.0;
        return this;
    }

    /** Mixes another colour in. */
    Spot over(int rgb, double amount) {
        double t = Shapes.clamp(amount, 0, 1);
        r += ((rgb >> 16 & 255) / 255.0 - r) * t;
        g += ((rgb >> 8 & 255) / 255.0 - g) * t;
        b += ((rgb & 255) / 255.0 - b) * t;
        return this;
    }

    /** Lighter above 1, darker below. */
    Spot light(double by) {
        if (by <= 1) {
            r *= by;
            g *= by;
            b *= by;
        } else {
            double t = Math.min(1, by - 1);
            r += (1 - r) * t;
            g += (1 - g) * t;
            b += (1 - b) * t;
        }
        return this;
    }

    Spot dye() {
        dye = true;
        return this;
    }

    Spot metal(int rgb, double much) {
        color(rgb);
        metal = much;
        gloss = 0.6;
        wear = 0.5;
        return this;
    }

    Spot gloss(double much) {
        gloss = much;
        return this;
    }

    Spot glow(int rgb, double much) {
        glow = Shapes.clamp(much, 0, 1);
        gr = (rgb >> 16 & 255) / 255.0;
        gg = (rgb >> 8 & 255) / 255.0;
        gb = (rgb & 255) / 255.0;
        return this;
    }
}
