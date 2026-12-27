package com.vinixy.vista.fabric;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vinixy.vista.core.Knife;
import com.vinixy.vista.core.KnifeHand;
import com.vinixy.vista.core.KnifeMesh;
import com.vinixy.vista.fabric.KnifeCast.Eye;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** The hands in gloves in first person, around the knife and beside it, and the arms that come from the edges of the screen. */
public final class WeaponHand {
    /** The elbow, seen from the eye. It stays beside the screen, however the knife is swung. */
    private static final Vector3f ELBOW = new Vector3f(1.02F, -0.67F, -0.24F);
    /** Behind a knife with its blade below the fist. */
    private static final Vector3f REVERSED = new Vector3f(0.775F, -0.704F, -0.184F);
    /** Fists come from below. */
    private static final Vector3f FIST = new Vector3f(0.86F, -0.97F, -0.37F);
    /** The empty hand: its wrist and its elbow, where the knuckles are and what the back of it faces. For a left hand. */
    private static final Vector3f WRIST = new Vector3f(-0.45F, -0.343F, -0.72F);
    private static final Vector3f OTHER_ELBOW = new Vector3f(-1.25F, -0.37F, 0.08F);
    private static final Vector3f KNUCKLES = new Vector3f(0.707F, 0.159F, -0.689F);
    private static final Vector3f BACK = new Vector3f(-0.20F, 0.85F, 0.42F);
    /** How much of the world shows on the hard parts of a glove seen from the front. */
    private static final float ON_GLOVE = 0.3F;

    /** The hand of each knife, and the empty one for no knife. They are read in the background, like the arm. */
    private static final Map<Knife, CompletableFuture<KnifeHand>> LOADED = new EnumMap<>(Knife.class);
    private static CompletableFuture<KnifeHand> arm;
    /** The picture that each of them had last, for as long as one in another colour is painted. */
    private static final Map<KnifeHand, Object> SHOWN = new IdentityHashMap<>();
    /** The eye in this picture. */
    private static final Matrix4f EYE = new Matrix4f();
    /** Whether the item that is drawn next is a knife in a hand. */
    private static boolean wanted;
    private static boolean left;
    /** From the knife to the hand that threw it, or null while it is held. */
    private static Matrix4f thrown;
    /** The elbow of the arm that is drawn next. */
    private static final Vector3f BENT = new Vector3f();

    private WeaponHand() {
    }

    static void nothing() {
        wanted = false;
    }

    /** apart: from where the knife is to where the hand is, or null when it holds the knife. */
    static void wanted(boolean leftHand, Matrix4f apart) {
        wanted = true;
        left = leftHand;
        thrown = apart;
    }

    /** Before the game moves an arm to its place. */
    public static void from(PoseStack stack) {
        EYE.set(stack.last().pose());
    }

    /** Puts a hand where the game holds it when it does not swing. */
    static void still(PoseStack stack, float side) {
        Matrix4f swung = stack.last().pose().invert(new Matrix4f());
        stack.mulPose(swung.mul(EYE).translate(side * 0.56F, -0.52F, -0.72F));
    }

    /**
     * Moves the knife back when no arm would reach that far, and turns it when no wrist would. pose is where it is going to be
     * drawn.
     */
    static void reach(PoseStack pose, Knife knife) {
        if (!wanted) {
            return;
        }
        Matrix4f at = new Matrix4f(pose.last().pose());
        Matrix4f hand = new Matrix4f(at);
        if (thrown != null) {
            thrown.mul(at, hand);
            // From here on seen from the knife, wherever that is moved.
            at.invert(thrown).mul(hand);
        }
        double[] w = KnifeHand.wrist(knife, left);
        double[] slide = KnifeHand.slide(knife, WeaponLook.loose());
        Vector3f wrist = hand.transformPosition(new Vector3f((float) (w[0] + slide[0]), (float) (w[1] + slide[1]), (float) w[2]));
        Vector3f from = EYE.invert(new Matrix4f()).transformPosition(new Vector3f(wrist));
        Vector3f elbow = knife == Knife.DAGGERS ? FIST : knife == Knife.KARAMBIT ? REVERSED : ELBOW;
        double[] arm = KnifeHand.arm(new double[] {left ? -elbow.x : elbow.x, elbow.y, elbow.z},
                new double[] {from.x, from.y, from.z});
        BENT.set((float) arm[0], (float) arm[1], (float) arm[2]);
        Vector3f back = EYE.transformDirection(new Vector3f((float) arm[3], (float) arm[4], (float) arm[5]));
        Matrix4f placed = new Matrix4f().translation(back);
        double[] s = KnifeHand.straight(knife, left);
        Vector3f points = hand.transformDirection(new Vector3f((float) s[0], (float) s[1], (float) s[2])).normalize();
        Vector3f along = wrist.add(back, new Vector3f()).sub(EYE.transformPosition(new Vector3f(BENT))).normalize();
        double much = KnifeHand.unbent(Math.toDegrees(points.angle(along)));
        Vector3f axis = points.cross(along);
        if (much > 0 && axis.lengthSquared() > 1e-6F) {
            placed.translate(wrist).rotate((float) Math.toRadians(much), axis.normalize())
                    .translate(wrist.negate(new Vector3f()));
        }
        // Seen from the knife, so that the light turns with it.
        pose.mulPose(at.invert(new Matrix4f()).mul(placed).mul(at));
    }

    /** pose is where the knife is drawn. world, bright and sun are how strongly polished parts reflect each of them. */
    static void submit(PoseStack pose, SubmitNodeCollector collector, Knife knife, int light, float world, float bright,
            float sun) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (!wanted || player == null || player.isInvisible()) {
            return;
        }
        double[] slide = KnifeHand.slide(knife, WeaponLook.loose());
        pose.pushPose();
        if (thrown != null) {
            pose.mulPose(thrown);
        }
        pose.translate((float) slide[0], (float) slide[1], 0);
        draw(pose, collector, knife, left, light, world, bright, sun);
        pose.popPose();
        wanted = false;
    }

    /** The empty hand beside a knife, before the game draws what the other hand holds. */
    public static void beside(PoseStack pose, SubmitNodeCollector collector, boolean leftHand, int light) {
        LocalPlayer player = Minecraft.getInstance().player;
        double up = WeaponLook.besides();
        if (up <= 0 || player == null || player.isInvisible()) {
            return;
        }
        float side = leftHand ? 1 : -1;
        float moving = (float) WeaponLook.moving();
        float struck = (float) WeaponLook.striking();
        double breath = Util.getMillis() / 1000.0;
        // Out of the way of a knife that is shown, and a little back when the other hand strikes.
        Vector3f shift = new Vector3f(-0.10F * moving - 0.05F * struck, (float) (-0.6 * (1 - up) - 0.13 * moving - 0.05 * struck
                + 0.004 * Math.sin(breath * 1.5)), 0.05F * struck + (float) (0.003 * Math.sin(breath * 1.1)));
        Vector3f wrist = new Vector3f(WRIST).add(shift).mul(side, 1, 1);
        BENT.set(OTHER_ELBOW).add(shift.mul(0.7F)).mul(side, 1, 1);
        Vector3f along = new Vector3f(KNUCKLES).mul(side, 1, 1).normalize();
        Vector3f back = new Vector3f(BACK).mul(side, 1, 1);
        back.sub(new Vector3f(along).mul(back.dot(along))).normalize();
        // To the thumb. The model of a left hand is a right one seen in a mirror.
        Vector3f thumb = new Vector3f(along).cross(back).mul(side);
        Vector3f z = back.mul(-side);
        float unit = (float) KnifeHand.UNIT;
        pose.pushPose();
        pose.mulPose(new Matrix4f(along.x, along.y, along.z, 0, thumb.x, thumb.y, thumb.z, 0, z.x, z.y, z.z, 0,
                wrist.x, wrist.y, wrist.z, 1).rotateZ((float) (0.02 * Math.sin(breath * 1.3))).scale(unit));
        float world = WorldGloss.mirrored();
        draw(pose, collector, Knife.NONE, leftHand, light, world,
                WeaponLook.weapons().shine ? WeaponKnife.brightness(light) * (1 - 0.4F * world) : 0,
                world > 0 ? 1.4F * WorldGloss.shine(light) : 0);
        pose.popPose();
    }

    /** The empty hand is never quite still, and closes a little when the other one strikes. */
    private static double[] idle() {
        double[] out = new double[5];
        double time = Util.getMillis() / 1000.0;
        for (int f = 0; f < out.length; f++) {
            out[f] = 0.12 * Math.sin(time * 1.3 - f * 0.7) - 0.7 * WeaponLook.striking() + 0.25 * WeaponLook.moving();
        }
        return out;
    }

    /** A hand and the arm behind it. pose is the space of its knife. */
    private static void draw(PoseStack pose, SubmitNodeCollector collector, Knife knife, boolean leftHand, int light,
                             float world, float bright, float sun) {
        KnifeHand hand = LOADED.computeIfAbsent(knife, k -> CompletableFuture.supplyAsync(() -> KnifeHand.of(k))).getNow(null);
        if (arm == null) {
            arm = CompletableFuture.supplyAsync(KnifeHand::arm);
        }
        KnifeHand bare = arm.getNow(null);
        if (hand == null || bare == null) {
            return;
        }
        double[] w = KnifeHand.wrist(knife, leftHand);
        Vector3f wrist = new Vector3f((float) w[0], (float) w[1], (float) w[2]);
        Vector3f elbow = pose.last().pose().invert(new Matrix4f()).transformPosition(EYE.transformPosition(new Vector3f(BENT)));
        Vector3f to = elbow.sub(wrist).normalize();
        double[] towards = {to.x, to.y, to.z};
        if (hand.bend(leftHand, towards, knife == Knife.NONE ? idle() : WeaponLook.fingers())) {
            KnifeCast.changed(hand.part(leftHand));
        }
        piece(pose, collector, hand, "hand " + knife, leftHand, light, world, bright, sun);
        if (WeaponLook.weapons().arms) {
            double[] b = KnifeHand.back(knife, leftHand, towards);
            Vector3f back = new Vector3f((float) b[0], (float) b[1], (float) b[2]);
            Vector3f across = new Vector3f(back).cross(to);
            pose.pushPose();
            pose.mulPose(new Matrix4f(back.x, back.y, back.z, 0, to.x, to.y, to.z, 0, across.x, across.y, across.z, 0,
                    wrist.x, wrist.y, wrist.z, 1));
            piece(pose, collector, bare, "arm", leftHand, light, world, bright, sun);
            pose.popPose();
        }
    }

    private static void piece(PoseStack pose, SubmitNodeCollector collector, KnifeHand hand, String name, boolean leftHand,
                              int light, float world, float bright, float sun) {
        int leather = KnifeHand.leather(VistaClient.settings().brand.accent);
        int skin = SkinTone.of(Minecraft.getInstance().player);
        // A glove has no skin and an arm no leather, so only one of the colours makes another picture.
        Object key = hand == arm.getNow(null) ? name + " " + skin : name + " " + leather;
        Identifier picture = Pictures.urgent(key, hand.width, hand.height, true, () -> hand.pixels(leather, skin), () -> true);
        if (picture == null) {
            Object before = SHOWN.get(hand);
            picture = before == null ? null : Pictures.ready(before);
        } else {
            SHOWN.put(hand, key);
        }
        if (picture == null) {
            return;
        }
        KnifeMesh.Part part = hand.part(leftHand);
        collector.submitCustomGeometry(pose, RenderTypes.entitySolid(picture),
                (last, out) -> KnifeCast.of(part, last, Eye.OWN, false).picture(out, light));
        if (world > 0) {
            collector.submitCustomGeometry(pose, VistaTexture.MIRROR,
                    (last, out) -> WeaponKnife.mirror(last, out, part, Eye.OWN, world, ON_GLOVE));
        }
        if (bright > 0) {
            collector.submitCustomGeometry(pose, VistaTexture.light(WeaponKnife.ROOM),
                    (last, out) -> WeaponKnife.light(last, out, part, Eye.OWN, bright));
        }
        if (sun > 0.02F) {
            collector.submitCustomGeometry(pose, VistaTexture.light(WeaponKnife.ROOM),
                    (last, out) -> WeaponKnife.sun(last, out, part, Eye.OWN, sun));
        }
    }
}
