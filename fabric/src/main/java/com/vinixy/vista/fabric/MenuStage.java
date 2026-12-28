package com.vinixy.vista.fabric;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vinixy.vista.core.Atlas.Sprite;
import com.vinixy.vista.core.Brush;
import com.vinixy.vista.core.Colors;
import com.vinixy.vista.core.HitEffect;
import com.vinixy.vista.core.KillEffect;
import com.vinixy.vista.core.Look;
import com.vinixy.vista.core.Motes;
import com.vinixy.vista.core.Visuals;
import com.vinixy.vista.core.WorldEffects;
import com.vinixy.vista.fabric.mixin.InventoryScreenAccessor;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.PictureInPictureRendererRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Pose;
import org.joml.Matrix3x2fStack;

/** The shop window: the player on a podium of light in front of the theme's landscape, with live effects. */
final class MenuStage {
    /** What the window shows and from which side. The angle is the one the figure swings around; 180 is its front. */
    enum Show {
        /** PLUS turns to the side where the piece that was pressed last can be seen. */
        FRONT(200), BACK(28), PLUS(200), TAIL(62), HIT(205), KILL(200), JUMP(200), TRAIL(90), AIR(200), SCREEN(200);

        final double angle;

        Show(double angle) {
            this.angle = angle;
        }
    }

    private static final int MOTES = 30;

    /** What PLUS stands for right now. */
    static Show plus = Show.FRONT;

    private final WorldEffects effects = new WorldEffects();
    private Show show = Show.FRONT;
    private Object playing;
    private long started;
    private boolean fired;
    private boolean inAir;
    private long lastStep;

    private double turn = 235;
    private double byHand;
    private boolean held;
    private double scale = -1;
    private double middle = -1;
    private double stand = 1;
    private double tried;

    private Identifier landscape;
    private Identifier before;
    private double blend = 1;

    /** Has to run while the game starts, before it builds its GUI renderer. */
    static void register() {
        PictureInPictureRendererRegistry.register(context -> new MenuScene.Renderer());
    }

    /** Drag with the mouse. */
    void turnBy(double dx) {
        byHand -= dx * 1.4;
        held = true;
    }

    void letGo() {
        held = false;
    }

    /** The landscape from the left edge of the window to "right", so it can pass under the panel's edge. */
    void landscape(GuiCanvas canvas, Look look, boolean clouds, int right, int height, double seconds, double opacity) {
        double detail = Math.min(canvas.pixels, 640.0 / height);
        int w = (int) (right * detail);
        int h = (int) (height * detail);
        Identifier next = Pictures.get(List.of("stage", look, clouds, w, h), w, h, true,
                () -> MenuArt.stage(look, clouds, w, h));
        if (next != null && next != landscape) {
            before = landscape;
            landscape = next;
            blend = 0;
        }
        blend = Math.min(1, blend + seconds * 2.6);
        double t = blend * blend * (3 - 2 * blend);
        if (before != null && blend < 1) {
            canvas.picture(before, 0, 0, right, height, Colors.fade(Colors.WHITE, opacity * (1 - t * t)));
        }
        if (landscape != null) {
            canvas.picture(landscape, 0, 0, right, height, Colors.fade(Colors.WHITE, opacity * t));
        }
    }

    /** Draws podium and figure into the free space x, y, width, height. opened goes from 0 to 1 while the menu opens. */
    void draw(GuiCanvas canvas, MenuColors theme, Visuals v, Show wanted, int x, int y, int width, int height,
              double seconds, double opened) {
        long now = Util.getMillis();
        change(v, wanted == Show.PLUS ? plus : wanted, now);
        double wide = show == Show.KILL ? 3.9 : show == Show.TRAIL ? 3.1 : room(TryOn.over(v).back);
        double high = show == Show.KILL ? 3.9 : show == Show.JUMP ? 3.9 : TryOn.over(v).back == Visuals.BackCosmetic.BLADE_WINGS ? 3.3 : 2.95;
        double fit = Math.min(width / wide, height / high);
        scale = scale < 0 ? fit : Setting.ease(scale, fit, seconds * 0.5);
        double centre = x + width / 2.0;
        middle = middle < 0 ? centre : Setting.ease(middle, centre, seconds * 0.8);
        if (!held) {
            byHand *= Math.exp(-seconds * 0.25);
        }
        double sway = held ? 0 : 16 * Math.sin(now / 2600.0);
        turn = Setting.ease(turn, show.angle, seconds * 0.35);

        int feet = (int) Math.round(y + height - 0.56 * scale);
        double power = Math.clamp(opened * 1.6 - 0.6, 0, 1);
        podium(canvas, theme, now, feet, opened, power);
        figure(canvas, theme, v, now, seconds, feet, turn + sway + byHand, opened);
        tried = Setting.ease(tried, TryOn.any() ? 1 : 0, seconds);
        if (tried > 0.02) {
            tag(canvas, theme, centre, y + height - 25, tried * opened);
        }
    }

    /** How many blocks have to fit next to each other. */
    private static double room(Visuals.BackCosmetic wings) {
        return switch (wings) {
            case NONE -> 2.5;
            case BLADE_WINGS -> 3.5;
            default -> 2.7;
        };
    }

    /** Says that this is only a look. */
    private static void tag(GuiCanvas canvas, MenuColors theme, double centre, int top, double strength) {
        canvas.graphics.nextStratum();
        String text = "Only a look, members can wear it";
        int wide = canvas.textWidth(text, false) + 26;
        int left = (int) Math.round(centre - wide / 2.0);
        canvas.panel(left - 1, top - 1, wide + 2, 16, 8, Colors.fade(MenuPlus.GOLD, 0.7 * strength));
        canvas.panel(left, top, wide, 14, 7, Colors.fade(theme.surface(), strength));
        canvas.icon(MenuIcon.LOCK, left + 6, top + 3, 8, Colors.fade(MenuPlus.GOLD, strength));
        canvas.textMiddle(text, left + 18, top, 14, Colors.fade(theme.text(), strength), false);
    }

    /** Starts over when something else is chosen or shown. */
    private void change(Visuals v, Show wanted, long now) {
        Object chosen = switch (wanted) {
            case HIT -> v.hit;
            case KILL -> v.kill;
            case JUMP -> v.jump;
            case TRAIL -> v.trail;
            default -> null;
        };
        if (wanted != show || chosen != playing) {
            if (wanted != show) {
                byHand = 0;
            }
            show = wanted;
            playing = chosen;
            started = now - (wanted == Show.KILL ? 600 : 0);
            fired = false;
            effects.clear();
        }
    }

    private void podium(GuiCanvas canvas, MenuColors theme, long now, int feet, double opened, double power) {
        int w = (int) Math.round(MenuArt.SIDE * 2 * scale);
        int h = (int) Math.round((MenuArt.ABOVE + MenuArt.BELOW) * scale);
        int left = (int) Math.round(middle - MenuArt.SIDE * scale);
        int top = (int) Math.round(feet - MenuArt.ABOVE * scale);
        double breath = 0.86 + 0.14 * Math.sin(now / 900.0);
        layer(canvas, MenuArt.Layer.GLASS, left, top, w, h, Colors.fade(Colors.WHITE, opened));
        layer(canvas, MenuArt.Layer.GLOW, left, top, w, h, Colors.fade(theme.accent(), power * breath));
        pulse(canvas, theme, now, feet, power);
        layer(canvas, MenuArt.Layer.TUBE, left, top, w, h,
                Colors.fade(Colors.mix(theme.accent(), Colors.WHITE, 0.62), power));
        comets(canvas, theme, now, feet, power);
    }

    private static void layer(GuiCanvas canvas, MenuArt.Layer layer, int x, int y, int w, int h, int argb) {
        // One size is painted for all, because the podium grows and shrinks with what is worn.
        int pw = 640;
        int ph = (int) Math.round(pw * (MenuArt.ABOVE + MenuArt.BELOW) / (MenuArt.SIDE * 2));
        Identifier id = Pictures.get(List.of("podium", layer), pw, ph, true, () -> MenuArt.podium(layer, pw, ph));
        if (id != null) {
            canvas.picture(id, x, y, w, h, argb);
        }
    }

    /** Rings of light that run from the middle to the edge. */
    private void pulse(GuiCanvas canvas, MenuColors theme, long now, int feet, double power) {
        for (int i = 0; i < 2; i++) {
            double t = (now / 3400.0 + i * 0.5) % 1;
            double r = (0.35 + 0.55 * t) * scale / 0.78;
            int flat = (int) Math.round(r * MenuArt.FLAT);
            canvas.sprite(Sprite.RING, (int) Math.round(middle - r), feet - flat, (int) Math.round(r * 2), flat * 2,
                    Colors.fade(theme.accent(), power * 0.5 * Math.sin(t * Math.PI)));
        }
    }

    /** Two bright spots chase each other around the tubes. */
    private void comets(GuiCanvas canvas, MenuColors theme, long now, int feet, double power) {
        int hot = Colors.mix(theme.accent(), Colors.WHITE, 0.75);
        for (int i = 0; i < 36; i++) {
            double tail = i % 18 / 18.0;
            double angle = now / 1500.0 + i / 18 * Math.PI - tail * 0.7;
            double size = scale * 0.13 * (1 - tail * 0.7);
            double cx = middle + Math.cos(angle) * 0.93 * scale;
            double cy = feet + Math.sin(angle) * 0.93 * scale * MenuArt.FLAT;
            canvas.glow(cx, cy, size, size * 0.6, Colors.fade(hot, power * 0.55 * Math.pow(1 - tail, 2)));
        }
    }

    private void figure(GuiCanvas canvas, MenuColors theme, Visuals v, long now, double seconds, int feet, double angle,
                        double opened) {
        double clock = (now - started) / 1000.0;
        double lift = play(v, clock, now);
        boolean gone = show == Show.KILL && v.kill != KillEffect.NONE && fired;
        stand = Setting.ease(stand, gone ? 0 : 1, seconds * (gone ? 3 : 0.7));
        EntityRenderState state = gone || show == Show.SCREEN ? null : state(angle, clock);
        MenuScene.Extras around = (stack, out) -> extras(theme, v, now, stack, out);
        MenuScene.Extras nothing = (stack, out) -> {
        };
        // These pictures know nothing of the canvas being moved or scaled, so their places are worked out here.
        Matrix3x2fStack pose = canvas.graphics.pose();
        double scale = this.scale * pose.m00();
        int floor = Math.round(feet * pose.m11() + pose.m21());
        // Wide enough for wings at any angle and for everything an effect throws around.
        int half = (int) Math.round(2.4 * scale);
        int over = (int) Math.round(3.7 * scale);
        int under = (int) Math.round(0.8 * scale);
        int left = (int) Math.round(middle * pose.m00() + pose.m20()) - half;
        float size = (float) scale;
        int mirror = (int) Math.round(0.9 * MenuArt.FLAT * scale);
        ScreenRectangle clip = canvas.graphics.scissorStack.peek();
        if (state != null) {
            // The floor of the podium is polished.
            canvas.graphics.guiRenderState.addPicturesInPictureState(new MenuScene(state, lift, nothing, true,
                    0.2 * opened * stand, mirror / size, left, floor, left + half * 2, floor + mirror, size, clip));
        }
        canvas.graphics.guiRenderState.addPicturesInPictureState(new MenuScene(state, lift, around, false, opened,
                under / size, left, floor - over, left + half * 2, floor + under, size, clip));
        if (!gone && stand < 0.99) {
            canvas.glow(middle, feet - this.scale * 0.85, this.scale * 0.7, this.scale * 1.05,
                    Colors.fade(Colors.mix(theme.accent(), Colors.WHITE, 0.5), 0.8 * (1 - stand)));
        }
    }

    /** Advances the running demonstration and returns how high the figure is in the air. */
    private double play(Visuals v, double clock, long now) {
        switch (show) {
            case HIT -> {
                double length = Math.max(1.3, v.hit.seconds + 0.5);
                if (repeats(clock, 0.15, length, now)) {
                    effects.hit(v.hit, 0, 1.05, 0, 0.3, 1.8, now);
                }
            }
            case KILL -> {
                double length = v.kill == KillEffect.RANDOM ? 4.6 : v.kill.seconds;
                if (repeats(clock, 1, length + 1.6, now)) {
                    effects.kill(v.kill, 0, 0, 0, 0.3, 1.8, now);
                }
                if (fired && clock > 1 + length) {
                    fired = false;
                    started = now;
                }
            }
            case JUMP -> {
                double t = clock % 1.7;
                boolean up = t > 0.3 && t < 0.86;
                if (up && !inAir) {
                    effects.tick(v, 0, 0, 0, true, 0, now);
                    effects.tick(v, 0, 0.1, 0, false, 0.4, now);
                }
                inAir = up;
                double way = (t - 0.3) / 0.56;
                return up ? 0.95 * 4 * way * (1 - way) : 0;
            }
            case TRAIL -> {
                if (now - lastStep >= 50) {
                    lastStep = now;
                    effects.tick(v, -MenuArt.runX(now), MenuArt.runY(now), 0, false, 0, now);
                }
                return MenuArt.runY(now);
            }
            default -> {
            }
        }
        return 0;
    }

    /** True once in every round, "at" seconds after the round began. */
    private boolean repeats(double clock, double at, double length, long now) {
        if (clock >= length) {
            started = now;
            fired = false;
            return false;
        }
        if (fired || clock < at) {
            return false;
        }
        fired = true;
        return true;
    }

    private EntityRenderState state(double angle, double clock) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || !(InventoryScreenAccessor.vista$renderState(player) instanceof LivingEntityRenderState s)) {
            return null;
        }
        s.bodyRot = (float) angle;
        s.yRot = held ? 0 : (float) (10 * Math.sin(Util.getMillis() / 1900.0));
        s.xRot = show == Show.HIT && fired && clock < 0.6 ? -12 : 0;
        s.boundingBoxHeight /= s.scale;
        s.boundingBoxWidth /= s.scale;
        s.scale = 1;
        s.pose = Pose.STANDING;
        s.nameTag = null;
        s.scoreText = null;
        s.lightCoords = 0xF000F0;
        s.deathTime = 0;
        s.displayFireAnimation = false;
        s.isInvisible = false;
        s.hasRedOverlay = show == Show.HIT && playing != HitEffect.NONE && fired && clock < 0.6;
        boolean running = show == Show.TRAIL;
        s.walkAnimationSpeed = running ? 0.8F : 0;
        s.walkAnimationPos = running ? (float) (clock * 13) : 0;
        if (s instanceof AvatarRenderState a) {
            if (TryOn.any()) {
                SuitShell.replaceArmour(a, TryOn.over(VistaClient.settings().visuals), OutfitWear.TRIED);
            }
            a.isCrouching = false;
            a.isFallFlying = false;
            a.isPassenger = false;
            a.isVisuallySwimming = false;
            a.isSpectator = false;
            a.swimAmount = 0;
        }
        return s;
    }

    /** Aura, effects and drifting light. All of it is what the game itself draws around the player. */
    private void extras(MenuColors theme, Visuals v, long now, PoseStack pose, SubmitNodeCollector out) {
        boolean running = show == Show.TRAIL;
        double camera = running ? -MenuArt.runX(now) : 0;
        OutfitMesh mesh = OutfitMesh.take(0xF000F0, null);
        mesh.place(pose.last());
        Brush solid = mesh.matter(Sprite.SOLID, null).facing(0, (float) MenuArt.PITCH);
        Brush glow = mesh.light(mesh.soft, Sprite.SOLID).facing(0, (float) MenuArt.PITCH);
        if (effects.expire(now)) {
            effects.draw(v, now, true, camera, 0, 0, new double[] {0, 1.6, -4}, solid, glow);
        }
        if (v.aura != Visuals.Aura.NONE && show != Show.KILL && show != Show.SCREEN) {
            Motes.aura(v.aura, now, 0, 0, 0, v.cosmeticColor(now), Motes.matte(v.aura) ? solid : glow);
        }
        if (show == Show.AIR && v.ambience != Visuals.Ambience.NONE) {
            Brush air = (Motes.matte(v.ambience) ? solid : glow).moved(0, 1.4, -5);
            // The specks are far apart, so several parts of the air are laid over each other.
            for (int i = 0; i < 9; i++) {
                Motes.ambience(v.ambience, now, 0, i * 2.7, -6, v.effectColor(now), air);
            }
        }
        int hot = Colors.mix(theme.accent(), Colors.WHITE, 0.4);
        for (int i = 0; i < MOTES; i++) {
            double life = (now / 1000.0 * (0.09 + 0.07 * chance(i, 1)) + chance(i, 2)) % 1;
            double angle = chance(i, 3) * Math.TAU + life * 1.3;
            double r = 0.5 + 0.75 * Math.sqrt(chance(i, 4));
            double size = 0.018 + 0.035 * Math.pow(chance(i, 5), 3);
            int tint = Colors.fade(hot, Math.sin(life * Math.PI) * (0.35 + 0.6 * chance(i, 6)));
            glow.billboard(Sprite.GLOW, Math.cos(angle) * r, 0.05 + life * 2.7, Math.sin(angle) * r, size * 1.9, 0, tint);
        }
        mesh.submit(pose, out, mesh.solid, RenderTypes.entityCutout(VistaTexture.ID));
        mesh.submit(pose, out, mesh.sheer, RenderTypes.entityTranslucent(VistaTexture.ID));
        mesh.submit(pose, out, mesh.soft, VistaTexture.light(VistaTexture.ID));
    }

    /** Always the same number between 0 and 1 for the same speck. */
    private static double chance(int index, int salt) {
        double wild = Math.sin(index * 127.1 + salt * 311.7) * 43758.5453;
        return wild - Math.floor(wild);
    }
}
