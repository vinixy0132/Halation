package sculpt;

import java.util.ArrayList;
import java.util.List;
import sculpt.Shapes.Shape;

/** Something to be sculpted: shapes with their paint, and how finely it is worked out. */
final class Model {
    interface Paint {
        void at(Spot s);
    }

    /** form gives the outline, bump raises (or lowers) the surface by small amounts, which end up in the picture only. */
    static final class Part {
        final Shape form;
        final Shape bump;
        final Paint paint;
        double[] box;

        Part(Shape form, Shape bump, Paint paint) {
            this.form = form;
            this.bump = bump;
            this.paint = paint;
        }
    }

    final String name;
    final double[] low;
    final double[] high;
    final List<Part> parts = new ArrayList<>();
    /** Size of the first, fine cells. */
    double step = 0.35;
    /** About how many quads are left at the end. */
    int quads = 1500;
    /** Longest edge, for things that bend. */
    double longest = 7;
    /** Pixels for each 1/32 block. */
    double sharp = 7;
    /** Neighbours that meet at a steeper angle than this get a hard edge. */
    double crease = 48;
    boolean glows;
    /** Added light and shade: 1 is normal. */
    double contrast = 1;

    Model(String name, double x0, double y0, double z0, double x1, double y1, double z1) {
        this.name = name;
        low = new double[] {x0, y0, z0};
        high = new double[] {x1, y1, z1};
    }

    Model add(Shape form, Paint paint) {
        return add(form, null, paint);
    }

    Model add(Shape form, Shape bump, Paint paint) {
        parts.add(new Part(form, bump, paint));
        return this;
    }

    Model quads(int n) {
        quads = n;
        return this;
    }

    Model step(double s) {
        step = s;
        return this;
    }

    Model longest(double s) {
        longest = s;
        return this;
    }

    Model sharp(double s) {
        sharp = s;
        return this;
    }

    Model crease(double s) {
        crease = s;
        return this;
    }

    Model glows() {
        glows = true;
        return this;
    }

    Model contrast(double s) {
        contrast = s;
        return this;
    }

    private static double outside(double[] box, double x, double y, double z) {
        double dx = Math.max(0, Math.max(box[0] - x, x - box[3]));
        double dy = Math.max(0, Math.max(box[1] - y, y - box[4]));
        double dz = Math.max(0, Math.max(box[2] - z, z - box[5]));
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    /** Distance to everything. which gets the number of the nearest part. fine adds the bumps. */
    double at(double x, double y, double z, boolean fine, int[] which) {
        double least = 1e9;
        for (int i = 0; i < parts.size(); i++) {
            Part p = parts.get(i);
            if (p.box != null && outside(p.box, x, y, z) > Math.max(0, least)) {
                continue;
            }
            double d = p.form.at(x, y, z);
            if (fine && p.bump != null && d < 1.5) {
                d -= p.bump.at(x, y, z);
            }
            if (d < least) {
                least = d;
                if (which != null) {
                    which[0] = i;
                }
            }
        }
        return least;
    }
}
