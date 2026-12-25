package com.vinixy.vista.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.DoubleSupplier;
import java.util.function.ToDoubleFunction;

/**
 * Puts the words of a song into the world. A line belongs to the place you looked at when it began, so it stands still
 * while you turn, and the next one comes up where you look then. Every word appears when it is sung.
 */
public final class LyricStage {
    public enum Place {
        SKY("Sky"), FLOOR("Floor"), AIR("In the air");

        public final String title;

        Place(String title) {
            this.title = title;
        }
    }

    /**
     * A word around its middle, seen from the camera. yaw and pitch are those of someone who looks straight at it, size is
     * how large one pixel of the font is in blocks and tall how much higher than wide. edge is the colour around the letters and glow that of the light behind them.
     */
    public record Sign(String text, double x, double y, double z, double yaw, double pitch, double size, double tall,
                       int argb, int edge, int glow) {
    }

    /** Where someone stands and looks, in the world. eye is the height of the camera above the feet. */
    public record Viewer(double x, double y, double z, double eye, double yaw) {
    }

    /** above counts the rows between this one and the one that is being sung. */
    private record Spot(String text, long start, double across, double above, int number) {
    }

    private record Ink(int text, int edge, int glow) {
    }

    private static final class Show {
        final Lyrics.Line line;
        final Viewer from;
        final double free;
        final int number;
        long gone = -1;
        long seen;

        Show(Lyrics.Line line, Viewer from, double free, int number) {
            this.line = line;
            this.from = from;
            this.free = free;
            this.number = number;
        }
    }

    /** How long a word takes to come up, and a whole line to leave. */
    private static final double COME = 240;
    private static final double LEAVE = 900;
    /** How far away the words in the sky are, in blocks. */
    private static final double DOME = 52;
    private static final double AHEAD = 5.5;
    /** Long lines move up by a row as they go on, and this many rows stay. */
    private static final int ROWS = 3;
    private static final double MOVE = 350;

    private final List<Show> shows = new ArrayList<>();
    private int count;

    public void clear() {
        shows.clear();
    }

    /**
     * What to draw now. at is the moment of the song and now the time on a clock that never stops. free tells how many
     * blocks are free in front of the viewer and width how wide a text is in pixels of the font. Before a bright sky the
     * words are dark.
     */
    public List<Sign> signs(Lyrics lyrics, long at, long now, Set<Place> places, Viewer viewer, double zoom, int color, boolean bright,
                            Ground ground, DoubleSupplier free, ToDoubleFunction<String> width) {
        Lyrics.Line line = lyrics.sung(at);
        Show last = shows.isEmpty() ? null : shows.getLast();
        if (last != null && last.gone < 0 && last.line != line) {
            last.gone = now;
        }
        if (line != null && (last == null || last.gone >= 0)) {
            shows.add(new Show(line, viewer, free.getAsDouble(), count++));
        }
        shows.removeIf(s -> s.gone >= 0 && now - s.gone >= LEAVE);
        List<Sign> all = new ArrayList<>();
        for (Show s : shows) {
            if (s.gone < 0) {
                s.seen = at;
            }
            double left = s.gone < 0 ? 0 : (now - s.gone) / LEAVE;
            for (Place place : places) {
                for (Spot spot : spots(s.line, s.seen, place, width)) {
                    double age = s.seen - spot.start;
                    if (age < 0) {
                        continue;
                    }
                    double come = smooth(Math.min(1, age / COME));
                    double fresh = Math.exp(-age / 450);
                    double alpha = Math.min(1, come * 1.3) * (1 - smooth(left)) * Math.clamp(ROWS - spot.above, 0, 1);
                    Ink ink = ink(color | 0xFF000000, bright && place != Place.FLOOR, fresh, alpha);
                    double grown = zoom * (1.35 - 0.35 * come);
                    all.add(switch (place) {
                        case SKY -> sky(s, spot, zoom, grown, left, ink);
                        case FLOOR -> floor(s, spot, viewer, zoom, grown, ground, ink,
                                width.applyAsDouble(spot.text));
                        case AIR -> air(s, spot, viewer, zoom, grown, left, now, ink);
                    });
                }
            }
        }
        return all;
    }

    private static Ink ink(int color, boolean dark, double fresh, double alpha) {
        if (dark) {
            return new Ink(Colors.fade(Colors.mix(Colors.mix(color, 0xFF000000, 0.62), color, 0.5 * fresh), alpha),
                    Colors.fade(Colors.WHITE, 0.5 * alpha), Colors.fade(Colors.mix(color, Colors.WHITE, 0.6), 0.55 * alpha));
        }
        return new Ink(Colors.fade(Colors.mix(color, Colors.WHITE, 0.15 + 0.75 * fresh), alpha), Colors.fade(0xFF06030C, 0.4 * alpha),
                Colors.fade(color, (0.2 + 0.4 * fresh) * alpha));
    }

    private static double smooth(double t) {
        return t * t * (3 - 2 * t);
    }

    /** Breaks a line into rows as wide as the place has room for. across is the middle of a word within its row. */
    private static List<Spot> spots(Lyrics.Line line, long at, Place place, ToDoubleFunction<String> width) {
        double most = place == Place.SKY ? 92 : place == Place.FLOOR ? 62 : 52;
        double space = 4;
        List<List<Lyrics.Word>> rows = new ArrayList<>();
        List<Double> wide = new ArrayList<>();
        for (Lyrics.Word word : line.words()) {
            double w = width.applyAsDouble(line.text().substring(word.from(), word.to()));
            if (rows.isEmpty() || wide.getLast() + space + w > most) {
                rows.add(new ArrayList<>());
                wide.add(-space);
            }
            rows.getLast().add(word);
            wide.set(wide.size() - 1, wide.getLast() + space + w);
        }
        double now = 0;
        for (int r = 1; r < rows.size(); r++) {
            now += smooth(Math.clamp((at - rows.get(r).getFirst().start()) / MOVE + 0.6, 0, 1));
        }
        List<Spot> all = new ArrayList<>();
        for (int r = 0; r < rows.size(); r++) {
            double x = -wide.get(r) / 2;
            for (Lyrics.Word word : rows.get(r)) {
                String text = line.text().substring(word.from(), word.to());
                double w = width.applyAsDouble(text);
                all.add(new Spot(text, word.start(), x + w / 2, now - r, all.size()));
                x += w + space;
            }
        }
        return all;
    }

    /** On a wall far away that moves with you, above the hills. */
    private static Sign sky(Show s, Spot spot, double zoom, double grown, double left, Ink ink) {
        double unit = 0.62;
        double up = Math.toRadians(15);
        double angle = Math.toRadians(s.from.yaw);
        double side = spot.across * unit * zoom;
        // The wall leans over, so that it faces you.
        double high = (spot.above * 12.5 * zoom + 8 * (zoom - 1)) * unit + 5 * smooth(left);
        double flat = DOME * Math.cos(up) - high * Math.sin(up);
        return new Sign(spot.text, -Math.sin(angle) * flat - Math.cos(angle) * side, DOME * Math.sin(up) + high * Math.cos(up),
                Math.cos(angle) * flat - Math.sin(angle) * side, s.from.yaw, -15, unit * grown, 1, ink.text, ink.edge, ink.glow);
    }

    /** On the ground in front of where you stood, stretched like the writing on a road so that it reads well from there. */
    private static Sign floor(Show s, Spot spot, Viewer now, double zoom, double grown, Ground ground, Ink ink,
                              double width) {
        double unit = 0.105;
        double ahead = 3.6 + spot.above * 1.75 * zoom;
        double side = spot.across * unit * zoom;
        double angle = Math.toRadians(s.from.yaw);
        double x = s.from.x - Math.sin(angle) * ahead - Math.cos(angle) * side;
        double z = s.from.z + Math.cos(angle) * ahead - Math.sin(angle) * side;
        double base = height(ground, s.from.x, s.from.y, s.from.z, s.from.y);
        double top = Double.NEGATIVE_INFINITY;
        for (int i = -1; i <= 1; i++) {
            double along = i * width / 2 * unit * zoom;
            top = Math.max(top, height(ground, x - Math.cos(angle) * along, base, z - Math.sin(angle) * along,
                    Double.NEGATIVE_INFINITY));
        }
        // Beyond an edge the words go on at the height of your feet.
        double y = (top == Double.NEGATIVE_INFINITY ? base : top) + 0.03;
        return new Sign(spot.text, x - now.x, y - now.y - now.eye, z - now.z, s.from.yaw, 90, unit * grown, 1.7, ink.text, ink.edge,
                ink.glow);
    }

    private static double height(Ground ground, double x, double y, double z, double otherwise) {
        double top = ground.top(x, y, z);
        return Double.isFinite(top) ? top : otherwise;
    }

    /** Beside the middle of the view, once on the left and once on the right, every word turned a little on its own. */
    private static Sign air(Show s, Spot spot, Viewer now, double zoom, double grown, double left, long clock, Ink ink) {
        double ahead = Math.clamp(s.free - 0.4, 1.2, AHEAD);
        double unit = 0.044 * ahead / AHEAD;
        double way = s.number % 2 == 0 ? 1 : -1;
        double side = way * 0.36 * ahead + spot.across * unit * zoom;
        double angle = Math.toRadians(s.from.yaw);
        double wave = Math.sin(clock / 900.0 + spot.number * 1.3) * 0.03;
        double up = (0.1 * ahead + spot.above * 10.5 * unit * zoom + 0.05 * ahead * smooth(left)) + wave;
        double x = s.from.x - Math.sin(angle) * ahead - Math.cos(angle) * side;
        double z = s.from.z + Math.cos(angle) * ahead - Math.sin(angle) * side;
        double turn = way * 14 + Math.sin(spot.number * 2.4 + s.number) * 5;
        return new Sign(spot.text, x - now.x, s.from.y + s.from.eye + up - now.y - now.eye, z - now.z, s.from.yaw + turn, 0,
                unit * grown * (1 + 0.12 * Math.sin(spot.number * 1.9 + 1)), 1, ink.text, ink.edge, ink.glow);
    }
}
