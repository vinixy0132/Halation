package com.vinixy.vista.fabric;

import com.mojang.blaze3d.platform.NativeImage;
import com.vinixy.vista.core.FinishPaint;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import org.slf4j.LoggerFactory;

/** A painted finish on the graphics card. It is painted in the background; a moving one keeps all its pictures. */
final class WeaponTexture {
    /** Pictures a second of a moving finish. */
    private static final int RATE = 15;
    /** Nobody looks at a finish any more that was not drawn for this long, for example while a slider is dragged. */
    private static final int DROP_MILLIS = 1000;
    private static final ExecutorService PAINTER = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "Vista weapon painter");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY);
        return t;
    });
    /** The game keeps a material for every name forever, so names are used again. */
    private static final Deque<Identifier> NAMES = new ArrayDeque<>();
    private static int named;

    final Identifier color = name();
    final Identifier glow = name();
    /** Half as many pixels, for icons, where the fine ones would only flicker. */
    private final boolean small;
    private final int seconds;
    private final FinishPaint.Picture[] pictures;
    private volatile FinishPaint paint;
    private DynamicTexture colorTexture;
    private DynamicTexture glowTexture;
    private boolean glows;
    private int shown;
    private volatile boolean closed;
    private volatile boolean dropped;
    volatile long lastUse = Util.getMillis();

    WeaponTexture(Supplier<FinishPaint> prepare, int loop, boolean small) {
        this.small = small;
        seconds = loop;
        pictures = new FinishPaint.Picture[Math.max(1, loop * RATE)];
        PAINTER.execute(() -> {
            try {
                if (unseen()) {
                    return;
                }
                FinishPaint made = prepare.get();
                for (int i = 0; i < pictures.length && !closed && !unseen(); i++) {
                    FinishPaint.Picture picture = fitted(made.at((double) i / RATE));
                    int index = i;
                    Minecraft.getInstance().execute(() -> arrived(made, index, picture));
                }
            } catch (RuntimeException e) {
                LoggerFactory.getLogger("Vista").error("Could not paint a weapon finish", e);
            }
        });
    }

    private static Identifier name() {
        Identifier free = NAMES.poll();
        return free != null ? free : VistaClient.id("weapon/" + named++);
    }

    private void arrived(FinishPaint made, int index, FinishPaint.Picture picture) {
        if (closed) {
            return;
        }
        pictures[index] = picture;
        glows |= picture.glows();
        if (index == 0) {
            colorTexture = Pictures.upload(color, picture.color(), picture.size(), picture.size(), false);
            glowTexture = Pictures.upload(glow, picture.glow(), picture.size(), picture.size(), false);
            paint = made;
        }
    }

    private boolean unseen() {
        dropped |= Util.getMillis() - lastUse > DROP_MILLIS;
        return dropped;
    }

    /** Its painting was given up halfway, so it has to be made again. */
    boolean dropped() {
        return dropped;
    }

    /** Null until the first picture is there. */
    FinishPaint paint() {
        return paint;
    }

    boolean moves() {
        return seconds > 0;
    }

    boolean glows() {
        return glows;
    }

    /** Shows the picture for now. Called every frame the finish is visible; uploads at most RATE times a second. */
    void show() {
        lastUse = Util.getMillis();
        if (paint == null || seconds == 0) {
            return;
        }
        int now = (int) (lastUse % (seconds * 1000L) * RATE / 1000);
        if (now != shown && pictures[now] != null) {
            shown = now;
            fill(colorTexture, pictures[now].color());
            if (glows) {
                fill(glowTexture, pictures[now].glow());
            }
        }
    }

    private static void fill(DynamicTexture texture, int[] pixels) {
        NativeImage image = texture.getPixels();
        Pictures.fill(image, pixels);
        texture.upload();
    }

    void close() {
        closed = true;
        if (paint != null) {
            Minecraft.getInstance().getTextureManager().release(color);
            Minecraft.getInstance().getTextureManager().release(glow);
        }
        NAMES.add(color);
        NAMES.add(glow);
        Arrays.fill(pictures, null);
    }

    private FinishPaint.Picture fitted(FinishPaint.Picture p) {
        return small ? new FinishPaint.Picture(p.size() / 2, half(p.color(), p.size()), half(p.glow(), p.size())) : p;
    }

    /** Four pixels become one with their average colour. */
    private static int[] half(int[] in, int size) {
        int[] out = new int[in.length / 4];
        for (int i = 0; i < out.length; i++) {
            int at = i / (size / 2) * 2 * size + i % (size / 2) * 2;
            int a = 0;
            int r = 0;
            int g = 0;
            int b = 0;
            for (int k : new int[] {at, at + 1, at + size, at + size + 1}) {
                int alpha = in[k] >>> 24;
                a += alpha;
                r += (in[k] >> 16 & 255) * alpha;
                g += (in[k] >> 8 & 255) * alpha;
                b += (in[k] & 255) * alpha;
            }
            out[i] = a == 0 ? 0 : a / 4 << 24 | r / a << 16 | g / a << 8 | b / a;
        }
        return out;
    }
}
