package com.vinixy.vista.fabric;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.vinixy.vista.core.SkyArt;
import java.util.stream.IntStream;

/** A picture in several sizes, so that small stars and far clouds do not flicker when the view moves. */
final class SkyTexture {
    private static final int CLOUDS = 512;

    private final GpuTextureView view;
    private final GpuSampler sampler;

    private SkyTexture(NativeImage[] sizes, boolean repeat) {
        GpuTexture texture = RenderSystem.getDevice().createTexture("Vista sky", GpuTexture.USAGE_COPY_DST
                | GpuTexture.USAGE_TEXTURE_BINDING, GpuFormat.RGBA8_UNORM, sizes[0].getWidth(), sizes[0].getHeight(), 1,
                sizes.length);
        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        for (int i = 0; i < sizes.length; i++) {
            encoder.writeToTexture(texture, sizes[i], i, 0, 0, 0);
            sizes[i].close();
        }
        view = RenderSystem.getDevice().createTextureView(texture);
        sampler = repeat ? RenderSystem.getSamplerCache().getRepeat(FilterMode.LINEAR, true)
                : RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR, true);
    }

    static SkyTexture upload(NativeImage[] sizes, boolean repeat) {
        return new SkyTexture(sizes, repeat);
    }

    void bind(RenderPass pass) {
        pass.setUniform("Sampler0", view, sampler);
    }

    /** Sun, moon and stars. The smallest size still keeps the pictures apart from each other. */
    static NativeImage[] art() {
        return sizes(SkyArt.pixels(), SkyArt.WIDTH, 4);
    }

    /** Two kinds of clouds that repeat without a seam: long wisps in red, round banks in green, fine grain in blue. */
    static NativeImage[] clouds() {
        int[] out = new int[CLOUDS * CLOUDS];
        IntStream.range(0, CLOUDS).parallel().forEach(row -> {
            for (int column = 0; column < CLOUDS; column++) {
                double x = (double) column / CLOUDS;
                double y = (double) row / CLOUDS;
                double bendX = layers(x, y, 3, 3, 4, 11) - 0.5;
                double bendY = layers(x, y, 3, 3, 4, 12) - 0.5;
                double wisps = layers(x + bendX * 0.22, y + bendY * 0.5, 2, 9, 6, 13);
                double banks = layers(x + bendX * 0.12, y + bendY * 0.12, 5, 5, 6, 14);
                double grain = layers(x + bendY * 0.05, y, 24, 24, 3, 15);
                out[row * CLOUDS + column] = 0xFF000000 | (int) (wisps * 255) << 16 | (int) (banks * 255) << 8
                        | (int) (grain * 255);
            }
        });
        return sizes(out, CLOUDS, 6);
    }

    /** Blotches in several sizes, from 0 to 1, that start again after one unit in both directions. */
    private static double layers(double x, double y, int across, int down, int count, int salt) {
        double sum = 0;
        double weight = 0.5;
        for (int i = 0; i < count; i++) {
            sum += weight * blotches(x * across, y * down, across, down, salt * 31 + i);
            across *= 2;
            down *= 2;
            weight *= 0.5;
        }
        return sum / (1 - 2 * weight);
    }

    private static double blotches(double x, double y, int across, int down, int salt) {
        int cx = (int) Math.floor(x);
        int cy = (int) Math.floor(y);
        double tx = x - cx;
        double ty = y - cy;
        tx = tx * tx * (3 - 2 * tx);
        ty = ty * ty * (3 - 2 * ty);
        int left = Math.floorMod(cx, across);
        int right = Math.floorMod(cx + 1, across);
        int top = Math.floorMod(cy, down);
        int bottom = Math.floorMod(cy + 1, down);
        double a = random(left, top, salt) * (1 - tx) + random(right, top, salt) * tx;
        double b = random(left, bottom, salt) * (1 - tx) + random(right, bottom, salt) * tx;
        return a * (1 - ty) + b * ty;
    }

    private static double random(int x, int y, int salt) {
        long h = (x * 0x9E3779B97F4A7C15L + y * 0x632BE59BD9B4E019L + salt) * 0xBF58476D1CE4E5B9L;
        h = (h ^ h >>> 29) * 0x94D049BB133111EBL;
        return ((h ^ h >>> 32) >>> 11) / (double) (1L << 53);
    }

    private static NativeImage[] sizes(int[] pixels, int width, int count) {
        NativeImage[] out = new NativeImage[count];
        for (int i = 0; i < count; i++) {
            out[i] = Pictures.image(pixels, width, pixels.length / width);
            pixels = half(pixels, width);
            width /= 2;
        }
        return out;
    }

    /** Averages four pixels into one. Colours count as much as they are visible. */
    private static int[] half(int[] pixels, int width) {
        int[] out = new int[pixels.length / 4];
        for (int i = 0; i < out.length; i++) {
            int corner = i / (width / 2) * 2 * width + i % (width / 2) * 2;
            int[] from = {pixels[corner], pixels[corner + 1], pixels[corner + width], pixels[corner + width + 1]};
            int cover = 0;
            for (int p : from) {
                cover += p >>> 24;
            }
            int result = (cover + 2) / 4 << 24;
            for (int shift = 0; shift <= 16; shift += 8) {
                int sum = 0;
                for (int p : from) {
                    sum += (p >> shift & 0xFF) * (cover == 0 ? 1 : p >>> 24);
                }
                result |= sum / (cover == 0 ? 4 : cover) << shift;
            }
            out[i] = result;
        }
        return out;
    }
}
