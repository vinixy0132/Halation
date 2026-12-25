package com.vinixy.vista.core;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The words of a song with the moment each one is sung. */
public final class Lyrics {
    public static final Lyrics NONE = new Lyrics(List.of());
    /** A line comes a little before it is sung and stays a little longer, if the lines around it leave room for that. */
    private static final long EARLY = 1200;
    private static final long LATE = 900;
    /** Pauses in the singing up to this long keep the last line. */
    private static final long HOLD = 5000;
    /** Other recordings of a song differ in length, and their words come at other times. */
    private static final double SAME = 4;
    private static final Pattern STAMP = Pattern.compile("\\[(\\d{1,3}):(\\d{2})(?:[.:](\\d{1,3}))?]");
    private static final Pattern FIELD = Pattern.compile("( *)(- )?([a-z_]+):(?: (.*))?");

    /** One word, from the character "from" up to but without "to". */
    record Word(int from, int to, long start, long end) {
    }

    record Line(String text, long start, long end, List<Word> words) {
        /** How many characters have been sung. A word that is being sung counts in parts. */
        double sung(long at) {
            double sung = 0;
            for (Word w : words) {
                if (at < w.start) {
                    break;
                }
                sung = w.from + (w.to - w.from) * Math.min(1, (at - w.start) / (double) Math.max(1, w.end - w.start));
            }
            return sung;
        }
    }

    /** A song in a collection of lyrics. words is a file with the time of every word, lines one with those of the lines. */
    public record Found(String title, String artist, double seconds, String words, String lines) {
    }

    private final List<Line> lines;

    private Lyrics(List<Line> lines) {
        this.lines = List.copyOf(lines);
    }

    public boolean isEmpty() {
        return lines.isEmpty();
    }

    /** The line to show at this moment of the song, or null during a pause. */
    Line at(long millis) {
        return at(millis, EARLY);
    }

    /** The line whose singing has begun. It stays until the next one begins, unless there is a pause. */
    Line sung(long millis) {
        return at(millis, 0);
    }

    private Line at(long millis, long early) {
        Line shown = null;
        for (int i = 0; i < lines.size(); i++) {
            Line line = lines.get(i);
            long free = i == 0 ? 0 : lines.get(i - 1).end + Math.min(LATE, Math.max(0, line.start - lines.get(i - 1).end) / 2);
            if (millis < Math.min(line.start, Math.max(free, line.start - early))) {
                break;
            }
            long next = i + 1 < lines.size() ? lines.get(i + 1).start : Long.MAX_VALUE;
            shown = millis < (next - line.end <= HOLD ? next : line.end + LATE) ? line : null;
        }
        return shown;
    }

    // Choosing the right song

    /** Leaves out what stands behind a song's name, such as who else sings or which year it was mastered in. */
    public static String plainTitle(String title) {
        String plain = title.replaceAll("(?i)\\s*[(\\[][^)\\]]*(feat|ft\\.|with |remaster|official|lyric|audio|video|deluxe|bonus)[^)\\]]*[)\\]]", "")
                .replaceAll("(?i)\\s+-\\s+[^-]*(remaster|version|mix|edit)[^-]*$", "").replaceAll("(?i)\\s+(feat|ft)\\.? .*$", "").strip();
        return plain.isEmpty() ? title : plain;
    }

    private static String bare(String name) {
        return Normalizer.normalize(name, Normalizer.Form.NFD).toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]", "");
    }

    /** The words of the song that is playing, or none when nothing fits. Titles of videos often name the artist too. */
    public static Lyrics choose(Music music, List<Found> all) {
        String title = bare(plainTitle(music.title()));
        String whole = bare(music.title()) + bare(music.artist());
        double length = music.lengthMillis() / 1000.0;
        Lyrics best = NONE;
        double least = Double.MAX_VALUE;
        for (Found f : all) {
            String name = bare(plainTitle(f.title));
            String artist = bare(f.artist);
            boolean named = !name.isEmpty() && (name.equals(title) || whole.contains(name) && !artist.isEmpty() && whole.contains(artist));
            boolean by = !artist.isEmpty() && (whole.contains(artist) || !music.artist().isBlank() && artist.contains(bare(music.artist())));
            double away = length > 0 ? Math.abs(f.seconds - length) : 0;
            double cost = away + (blank(f.words) ? 3 : 0);
            if (!named || !by || away > SAME || cost >= least) {
                continue;
            }
            Lyrics read = read(f);
            if (!read.isEmpty()) {
                best = read;
                least = cost;
            }
        }
        return best;
    }

    private static boolean blank(String text) {
        return text == null || text.isBlank();
    }

    static Lyrics read(Found f) {
        Lyrics exact = blank(f.words) ? NONE : words(f.words);
        return exact.isEmpty() && !blank(f.lines) ? lines(f.lines) : exact;
    }

    // Reading files

    /** Lines such as "[01:02.50] text". When each word comes is guessed from its length. */
    static Lyrics lines(String file) {
        List<long[]> starts = new ArrayList<>();
        List<String> texts = new ArrayList<>();
        for (String row : file.split("\\R")) {
            Matcher m = STAMP.matcher(row);
            int end = 0;
            List<Long> at = new ArrayList<>();
            while (m.find() && m.start() == end) {
                String part = m.group(3) == null ? "0" : m.group(3);
                at.add(Long.parseLong(m.group(1)) * 60_000 + Long.parseLong(m.group(2)) * 1000
                        + Long.parseLong((part + "00").substring(0, 3)));
                end = m.end();
            }
            String text = tidy(row.substring(end).replaceAll("<\\d+:\\d+[.:]\\d+>", ""));
            for (long t : at) {
                starts.add(new long[] {t, texts.size()});
            }
            texts.add(text);
        }
        starts.sort((a, b) -> Long.compare(a[0], b[0]));
        List<Line> all = new ArrayList<>();
        for (int i = 0; i < starts.size(); i++) {
            String text = texts.get((int) starts.get(i)[1]);
            long start = starts.get(i)[0];
            long next = i + 1 < starts.size() ? starts.get(i + 1)[0] : Long.MAX_VALUE;
            if (!text.isEmpty() && next > start) {
                // Nobody sings a short line for half a minute: the rest is a pause.
                all.add(guess(text, start, Math.min(next - 60, start + 700 + text.length() * 110L)));
            }
        }
        return new Lyrics(all);
    }

    private static String tidy(String text) {
        return text.replaceAll("\\s+", " ").strip();
    }

    private static Line guess(String text, long start, long end) {
        long last = Math.max(start + 1, end);
        List<Word> words = new ArrayList<>();
        // Every word takes a moment, however short it is.
        double weight = 0;
        for (String word : text.split(" ")) {
            weight += word.length() + 2;
        }
        int from = 0;
        double before = 0;
        for (String word : text.split(" ")) {
            double after = before + word.length() + 2;
            words.add(new Word(from, from + word.length(), start + (long) ((last - start) * before / weight),
                    start + (long) ((last - start) * after / weight)));
            from += word.length() + 1;
            before = after;
        }
        return new Line(text, start, last, List.copyOf(words));
    }

    private static final class Draft {
        String text = "";
        long start = -1;
        long end = -1;
        final List<Draft> words = new ArrayList<>();
    }

    /** The part of a YAML file that lists the lines and the words in them, each with its time in milliseconds. */
    static Lyrics words(String file) {
        List<Draft> drafts = new ArrayList<>();
        Draft now = null;
        boolean inside = false;
        for (String row : file.split("\\R")) {
            if (!row.isEmpty() && row.charAt(0) != ' ' && row.charAt(0) != '-') {
                inside = row.startsWith("lines:");
                continue;
            }
            Matcher m = FIELD.matcher(row);
            if (!inside || !m.matches()) {
                continue;
            }
            String value = m.group(4) == null ? "" : m.group(4);
            if (m.group(2) != null) {
                now = new Draft();
                if (m.group(1).isEmpty()) {
                    drafts.add(now);
                } else if (!drafts.isEmpty()) {
                    drafts.getLast().words.add(now);
                }
            }
            if (now == null) {
                continue;
            }
            switch (m.group(3)) {
                case "text" -> now.text = scalar(value);
                case "start_ms" -> now.start = millis(value);
                case "end_ms" -> now.end = millis(value);
                default -> {
                }
            }
        }
        List<Line> all = new ArrayList<>();
        for (int i = 0; i < drafts.size(); i++) {
            Draft d = drafts.get(i);
            long next = i + 1 < drafts.size() ? drafts.get(i + 1).start : Long.MAX_VALUE;
            Line line = line(d, next);
            if (line != null) {
                all.add(line);
            }
        }
        all.sort((a, b) -> Long.compare(a.start, b.start));
        return new Lyrics(all);
    }

    private static Line line(Draft d, long next) {
        if (d.start < 0) {
            return null;
        }
        StringBuilder text = new StringBuilder();
        List<Word> words = new ArrayList<>();
        long end = d.end > d.start ? d.end : Math.min(next > d.start ? next : Long.MAX_VALUE, d.start + 700 + d.text.length() * 110L);
        for (int i = 0; i < d.words.size(); i++) {
            Draft w = d.words.get(i);
            String plain = w.text.replaceAll("\\s+", " ");
            if (text.isEmpty()) {
                plain = plain.stripLeading();
            }
            int from = text.length();
            text.append(plain);
            long until = w.end > w.start ? w.end : i + 1 < d.words.size() ? d.words.get(i + 1).start : Math.min(end, w.start + 1500);
            if (!plain.isBlank() && w.start >= 0) {
                words.add(new Word(from, from + plain.stripTrailing().length(), w.start, Math.max(w.start + 1, until)));
            }
        }
        String whole = text.toString().stripTrailing();
        if (words.isEmpty() || !whole.replace(" ", "").equals(d.text.replaceAll("\\s", ""))) {
            String plain = tidy(d.text);
            return plain.isEmpty() ? null : guess(plain, d.start, end);
        }
        return new Line(whole, d.start, Math.max(end, words.getLast().end), List.copyOf(words));
    }

    private static long millis(String text) {
        try {
            return Long.parseLong(text.strip());
        } catch (NumberFormatException missing) {
            return -1;
        }
    }

    private static String scalar(String value) {
        String v = value.strip();
        if (v.length() > 1 && v.startsWith("'") && v.endsWith("'")) {
            return v.substring(1, v.length() - 1).replace("''", "'");
        }
        if (v.length() > 1 && v.startsWith("\"") && v.endsWith("\"")) {
            StringBuilder out = new StringBuilder();
            for (int i = 1; i < v.length() - 1; i++) {
                char c = v.charAt(i);
                if (c == '\\' && i + 1 < v.length() - 1) {
                    c = v.charAt(++i);
                    if (c == 'n' || c == 't') {
                        c = ' ';
                    } else if ((c == 'u' || c == 'x') && i + (c == 'u' ? 4 : 2) < v.length() - 1) {
                        int digits = c == 'u' ? 4 : 2;
                        try {
                            c = (char) Integer.parseInt(v.substring(i + 1, i + 1 + digits), 16);
                            i += digits;
                        } catch (NumberFormatException damaged) {
                            // Then it was no code, and the letter stands for itself.
                        }
                    }
                }
                out.append(c);
            }
            return out.toString();
        }
        return v;
    }
}
