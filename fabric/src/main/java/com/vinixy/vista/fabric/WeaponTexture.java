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

/**
 * A painted finish on the graphics card. It is painted in the background; a moving one keeps all its pictures. Those of a
 * knife only hold the pattern, which is laid onto the blade when its turn comes.
 */
final class WeaponTexture {
    /** Pictures a second of a moving finish. */
    private static final int RATE = 15;
    /** Nobody looks at a finish any more that was not drawn for this long, for example while a slider is dragged. */
    private static final int DROP_MILLIS = 1000;
    private static final ExecutorService PAINTER = worker("Vista weapon painter", 2);
    /** Never waits for the painter, which is busy for a while with a moving finish. */
    private static final ExecutorService DRESSER = worker("Vista knife painter", 1);
    /** The game keeps a material for every name forever, so names are used again. */
    private static final Deque<Identifier> NAMES = new ArrayDeque<>();
    private static int named;

    final Identifier color = name();
    final Identifier glow = name();
    /** The parts of a knife that have no pattern. */
    final Identifier body = name();
    /** Half as many pixels, for icons, where the fine ones would only flicker. */
    private final boolean small;
    private final int seconds;
    private final FinishPaint.Picture[] pictures;
    private volatile FinishPaint paint;
    private DynamicTexture colorTexture;
    private DynamicTexture glowTexture;
    private boolean knife;
    private boolean dressing;
    private boolean glows;
    private int shown;
    /** The frame in which another picture was put on it. */
    private long changed;
    private volatile boolean closed;
    private volatile boolean dropped;
    volatile long lastUse = Util.getMillis();

    WeaponTexture(Supplier<FinishPaint> prepare, int loop, boolean small) {
        this.small = small;
        seconds = loop;
        pictures = new FinishPaint.Picture[Math.max(1, loop * RATE)];
        PAINTER.execute(() -> {
            try {
                if (!unseen()) {
                    FinishPaint made = prepare.get();
                    next(made, made.body(), 0);
                }
            } catch (RuntimeException e) {
                LoggerFactory.getLogger("Vista").error("Could not paint a weapon finish", e);
            }
        });
    }

    /** One picture at a time, so that a finish that was chosen just now does not wait for the whole loop of another. */
    private void next(FinishPaint made, FinishPaint.Picture plain, int index) {
        if (index == pictures.length || closed || unseen()) {
            return;
        }
        FinishPaint.Picture painted = made.at((double) index / RATE);
        FinishPaint.Picture picture = plain == null ? fitted(painted) : painted;
        FinishPaint.Picture first = index == 0 ? made.dressed(picture) : null;
        Minecraft.getInstance().execute(() -> arrived(made, index, picture, first, plain));
        PAINTER.execute(() -> next(made, plain, index + 1));
    }

    private static ExecutorService worker(String name, int threads) {
        return Executors.newFixedThreadPool(threads, r -> {
            Thread t = new Thread(r, name);
            t.setDaemon(true);
            t.setPriority(Thread.MIN_PRIORITY);
            return t;
        });
    }

    private static Identifier name() {
        Identifier free = NAMES.poll();
        return free != null ? free : VistaClient.id("weapon/" + named++);
    }

    private void arrived(FinishPaint made, int index, FinishPaint.Picture picture, FinishPaint.Picture first,
                         FinishPaint.Picture plain) {
        if (closed) {
            return;
        }
        pictures[index] = picture;
        glows |= picture.glows();
        if (first != null) {
            knife = plain != null;
            colorTexture = Pictures.upload(color, first.color(), first.size(), first.rows(), knife);
            glowTexture = Pictures.upload(glow, first.glow(), first.size(), first.rows(), knife);
            if (knife) {
                Pictures.upload(body, plain.color(), plain.size(), plain.rows(), true);
            }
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

    boolean closed() {
        return closed;
    }

    /** Null until the first picture is there. */
    FinishPaint paint() {
        return paint;
    }

    boolean glows() {
        return glows;
    }

    /**
     * Whether an icon with it has to be drawn again. The game keeps icons, and drawing a knife anew in every frame costs
     * more than everything else on the screen. The newer game only starts over a frame after it was told to.
     */
    boolean fresh() {
        return seconds > 0 && OutfitMesh.frame() - changed <= 2;
    }

    /** Shows the picture for now. Called every frame the finish is visible; uploads at most RATE times a second. */
    void show() {
        lastUse = Util.getMillis();
        if (paint == null || seconds == 0) {
            return;
        }
        int now = (int) (lastUse % (seconds * 1000L) * RATE / 1000);
        if (now == shown || pictures[now] == null || dressing) {
            return;
        }
        if (knife) {
            dress(now);
        } else {
            put(now, pictures[now]);
        }
    }

    /** Laying the pattern onto a blade takes a few milliseconds, too long for the thread that draws the game. */
    private void dress(int index) {
        FinishPaint.Picture pattern = pictures[index];
        FinishPaint made = paint;
        dressing = true;
        DRESSER.execute(() -> {
            FinishPaint.Picture picture = made.dressed(pattern);
            Minecraft.getInstance().execute(() -> {
                dressing = false;
                if (!closed) {
                    put(index, picture);
                }
            });
        });
    }

    private void put(int index, FinishPaint.Picture picture) {
        shown = index;
        changed = OutfitMesh.frame();
        fill(colorTexture, picture.color());
        if (glows) {
            fill(glowTexture, picture.glow());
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
            if (knife) {
                Minecraft.getInstance().getTextureManager().release(body);
            }
        }
        NAMES.add(color);
        NAMES.add(glow);
        NAMES.add(body);
        // It may still be remembered as what a knife looked like last, and these are large.
        Arrays.fill(pictures, null);
        paint = null;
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
