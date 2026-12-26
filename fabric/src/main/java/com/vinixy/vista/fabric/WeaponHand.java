package com.vinixy.vista.fabric;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vinixy.vista.core.Knife;
import com.vinixy.vista.core.KnifeHand;
import com.vinixy.vista.core.KnifeMesh;
import com.vinixy.vista.fabric.KnifeCast.Eye;
import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** The hand around the knife in first person, and the sleeve that comes from the edge of the screen. */
public final class WeaponHand {
    /** The elbow, seen from the eye. It stays beside the screen, however the knife is swung. */
    private static final Vector3f ELBOW = new Vector3f(0.95F, -0.62F, -0.25F);
    /** Fists come from below. */
    private static final Vector3f FIST = new Vector3f(0.86F, -0.97F, -0.37F);
    /** How much of the world shows on the hard parts of a glove seen from the front. */
    private static final float ON_GLOVE = 0.3F;

    /** The hand of each knife, and the sleeve for no knife. They are read in the background. */
    private static final Map<Knife, CompletableFuture<KnifeHand>> LOADED = new EnumMap<>(Knife.class);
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
        Vector3f elbow = knife == Knife.DAGGERS ? FIST : ELBOW;
        double[] arm = KnifeHand.arm(new double[] {left ? -elbow.x : elbow.x, elbow.y, elbow.z},
                new double[] {from.x, from.y, from.z});
        BENT.set((float) arm[0], (float) arm[1], (float) arm[2]);
        Vector3f back = EYE.transformDirection(new Vector3f((float) arm[3], (float) arm[4], (float) arm[5]));
        Matrix4f placed = new Matrix4f().translation(back);
        double[] s = KnifeHand.straight(knife);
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
        draw(pose, collector, knife, light, world, bright, sun);
        pose.mulPose(arm(pose.last().pose(), knife));
        draw(pose, collector, Knife.NONE, light, world, bright, sun);
        pose.popPose();
        wanted = false;
    }

    /** The arm next to the knife: from the wrist to the elbow, with its back like the back of the hand. */
    private static Matrix4f arm(Matrix4f knifeAt, Knife knife) {
        double[] w = KnifeHand.wrist(knife, left);
        double[] b = KnifeHand.back(knife, left);
        Vector3f wrist = new Vector3f((float) w[0], (float) w[1], (float) w[2]);
        Vector3f elbow = knifeAt.invert(new Matrix4f()).transformPosition(EYE.transformPosition(new Vector3f(BENT)));
        Vector3f along = elbow.sub(wrist).normalize();
        Vector3f back = new Vector3f((float) b[0], (float) b[1], (float) b[2]);
        back.sub(new Vector3f(along).mul(back.dot(along))).normalize();
        Vector3f side = new Vector3f(back).cross(along);
        return new Matrix4f(back.x, back.y, back.z, 0, along.x, along.y, along.z, 0, side.x, side.y, side.z, 0,
                wrist.x, wrist.y, wrist.z, 1);
    }

    private static void draw(PoseStack pose, SubmitNodeCollector collector, Knife knife, int light, float world, float bright,
                             float sun) {
        KnifeHand hand = LOADED.computeIfAbsent(knife, k -> CompletableFuture.supplyAsync(() -> KnifeHand.of(k))).getNow(null);
        Identifier picture = hand == null ? null
                : Pictures.urgent("hand " + knife, hand.width, hand.height, true, hand::pixels, () -> true);
        if (picture == null) {
            return;
        }
        KnifeMesh.Part part = left ? hand.left : hand.right;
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
