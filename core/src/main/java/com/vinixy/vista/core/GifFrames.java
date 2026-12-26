package com.vinixy.vista.core;

/** Counts the pictures in a GIF without unpacking them, because all of them together can need a lot of memory. */
public final class GifFrames {
    private static final int HEAD = 13;

    private GifFrames() {
    }

    /** 0 for anything that is not a GIF. A damaged one counts as far as it can be read. */
    public static int count(byte[] file) {
        if (file.length < HEAD || file[0] != 'G' || file[1] != 'I' || file[2] != 'F') {
            return 0;
        }
        int at = HEAD + colors(file[10]);
        int frames = 0;
        while (at < file.length) {
            int kind = file[at++] & 255;
            if (kind == 0x21) {
                at = blocks(file, at + 1);
            } else if (kind == 0x2C && at + 9 < file.length) {
                frames++;
                at = blocks(file, at + 9 + colors(file[at + 8]) + 1);
            } else {
                break;
            }
        }
        return frames;
    }

    /** How long the table of colours is that a byte announces. */
    private static int colors(byte flags) {
        return (flags & 0x80) == 0 ? 0 : 3 << (flags & 7) + 1;
    }

    /** Data comes in pieces with their length in front, and ends with an empty one. */
    private static int blocks(byte[] file, int from) {
        int at = from;
        while (at < file.length && file[at] != 0) {
            at += (file[at] & 255) + 1;
        }
        return at + 1;
    }
}
