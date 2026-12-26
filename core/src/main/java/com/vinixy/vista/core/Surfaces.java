package com.vinixy.vista.core;

import java.util.List;
import java.util.Map;

/**
 * What blocks are made of, for the reflections. Every block near the player is one pixel of a picture: red says which
 * matter it is, green how smooth, blue how much sunlight it stops, and the rest how bright it is there.
 */
public final class Surfaces {
    public static final int WATER = 1;
    public static final int GLASS = 2;
    public static final int METAL = 3;
    public static final int STONE = 4;
    public static final int PLANT = 5;
    public static final int LEAF = 6;

    /** The area around the player, in groups of 16 blocks. It repeats, so moving on only replaces what is new. */
    public static final int WIDE = 8;
    public static final int HIGH = 4;
    public static final int GROUPS = WIDE * HIGH * WIDE;
    /** A group is a square of 64 pixels: its 16 layers next to each other in four rows. */
    public static final int TILE = 64;
    public static final int SIZE = TILE * 16;

    private static final int FULL = 255;
    private static final int LEAVES = 105;
    private static final int PART = 150;

    private static final List<String> METALS = List.of("iron_block", "gold_block", "copper", "netherite_block", "anvil",
            "cauldron", "iron_bars", "iron_door", "iron_trapdoor", "chain", "hopper", "bell", "heavy_core", "lightning_rod");
    private static final List<String> GLASSES = List.of("glass", "slime_block", "honey_block", "beacon");
    /** From the smoothest to the roughest. The first word that is part of the name counts. */
    private static final List<Map.Entry<String, Double>> SMOOTH = List.of(
            Map.entry("powder", 0.03), Map.entry("wool", 0.0), Map.entry("carpet", 0.0),
            Map.entry("obsidian", 0.85), Map.entry("diamond_block", 0.85), Map.entry("emerald_block", 0.85),
            Map.entry("lapis_block", 0.75), Map.entry("redstone_block", 0.75), Map.entry("glazed", 0.75),
            Map.entry("amethyst", 0.7), Map.entry("quartz", 0.6), Map.entry("polished", 0.6), Map.entry("sea_lantern", 0.6),
            Map.entry("prismarine", 0.5), Map.entry("smooth_", 0.5), Map.entry("tiles", 0.5), Map.entry("froglight", 0.5),
            Map.entry("concrete", 0.45), Map.entry("purpur", 0.45), Map.entry("mud", 0.4), Map.entry("clay", 0.35),
            Map.entry("shulker", 0.35), Map.entry("snow", 0.25), Map.entry("bricks", 0.22), Map.entry("deepslate", 0.22),
            Map.entry("terracotta", 0.2), Map.entry("planks", 0.18), Map.entry("stone", 0.15), Map.entry("log", 0.1));
    private static final double ROUGH = 0.05;

    private Surfaces() {
    }

    /**
     * The first three parts of the pixel. name is the block's own name, full whether it hides everything behind it, part
     * whether it is a stair or a slab.
     */
    public static int block(String name, boolean water, boolean full, boolean leaves, boolean part, boolean plant) {
        if (water) {
            return pack(WATER, 1, 0);
        }
        int stops = full ? FULL : leaves ? LEAVES : part ? PART : 0;
        if (plant) {
            return pack(PLANT, 0, 0);
        }
        if (leaves) {
            return pack(LEAF, 0, stops);
        }
        if (name.endsWith("ice") || contains(GLASSES, name)) {
            return pack(GLASS, 0.9, name.contains("tinted") || full ? stops : 0);
        }
        if (contains(METALS, name)) {
            return pack(METAL, name.contains("oxidized") || name.contains("weathered") ? 0.45 : 0.85, stops);
        }
        if (stops == 0 && !full) {
            return pack(STONE, ROUGH, 0);
        }
        for (Map.Entry<String, Double> s : SMOOTH) {
            if (name.contains(s.getKey())) {
                return pack(STONE, s.getValue(), stops);
            }
        }
        return pack(STONE, ROUGH, stops);
    }

    private static boolean contains(List<String> words, String name) {
        for (String w : words) {
            if (name.contains(w)) {
                return true;
            }
        }
        return false;
    }

    private static int pack(int matter, double smooth, int stops) {
        return matter << 16 | (int) Math.round(smooth * 255) << 8 | stops;
    }

    /** Adds how bright it is at the block, both from 0 to 15. */
    public static int lit(int block, int sky, int lamp) {
        return (sky << 4 | lamp) << 24 | block;
    }

    /** Which square belongs to a group of 16 blocks. */
    public static int group(int x, int y, int z) {
        return Math.floorMod(x, WIDE) + Math.floorMod(z, WIDE) * WIDE + Math.floorMod(y, HIGH) * WIDE * WIDE;
    }

    /** Where a block lies on its square. */
    public static int pixel(int x, int y, int z) {
        return ((y >> 2) * 16 + z) * TILE + (y & 3) * 16 + x;
    }
}
