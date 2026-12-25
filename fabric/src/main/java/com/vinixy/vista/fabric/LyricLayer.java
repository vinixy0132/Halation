package com.vinixy.vista.fabric;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vinixy.vista.core.Atlas.Sprite;
import com.vinixy.vista.core.Brush;
import com.vinixy.vista.core.Colors;
import com.vinixy.vista.core.LyricStage;
import com.vinixy.vista.core.LyricStage.Place;
import com.vinixy.vista.core.LyricStage.Sign;
import com.vinixy.vista.core.LyricStage.Viewer;
import com.vinixy.vista.core.Music;
import com.vinixy.vista.core.VistaSettings;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Util;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** Draws the words of the song that is playing in the sky, on the floor or in the air. Only you see them. */
final class LyricLayer {
    private static final int BRIGHT = 0xF000F0;
    private static final Style LARGE = Style.EMPTY.withFont(new FontDescription.Resource(VistaClient.id("world")));
    /** The middle of capital letters, from where the font puts the top of a line. */
    private static final float MIDDLE = 4;

    private final LyricStage stage = new LyricStage();
    private final RealGround ground = new RealGround();
    private Level level;

    void register() {
        LevelRenderEvents.COLLECT_SUBMITS.register(this::draw);
    }

    private void draw(LevelRenderContext context) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        VistaSettings s = VistaClient.settings();
        Set<Place> places = s.lyricPlaces();
        Music music = places.isEmpty() || player == null ? null : MusicPlayer.current();
        if (music == null || minecraft.level != level) {
            stage.clear();
            level = minecraft.level;
            return;
        }
        Camera camera = context.gameRenderer().mainCamera();
        Vec3 eye = camera.position();
        Vec3 feet = player.getPosition(minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(true));
        Viewer viewer = new Viewer(eye.x, feet.y, eye.z, eye.y - feet.y, camera.yRot());
        ground.nextTick();
        List<Sign> signs = stage.signs(music.lyrics(), s.lyricMoment(music), Util.getMillis(), places, viewer,
                s.lyricSize(), s.theme.accent, bright(minecraft.level, eye), ground, () -> free(player, eye, camera.yRot()),
                text -> minecraft.font.width(styled(text)));
        if (signs.isEmpty()) {
            return;
        }
        PoseStack pose = context.poseStack();
        OutfitMesh mesh = OutfitMesh.take(BRIGHT, null);
        for (Sign sign : signs) {
            float wide = minecraft.font.width(styled(sign.text()));
            pose.pushPose();
            pose.translate(sign.x(), sign.y(), sign.z());
            pose.mulPose(new Matrix4f().rotationYXZ((float) Math.toRadians(180 - sign.yaw()),
                    (float) Math.toRadians(-sign.pitch()), 0));
            pose.scale((float) sign.size(), (float) (-sign.size() * sign.tall()), (float) sign.size());
            mesh.place(pose.last());
            glow(mesh.light(mesh.soft, Sprite.SOLID), wide, sign.glow());
            FormattedCharSequence text = styled(sign.text()).getVisualOrderText();
            for (int i = 0; i < 4; i++) {
                write(context, text, wide, i % 2 == 0 ? 0.5F : -0.5F, i < 2 ? 0.5F : -0.5F, -0.25F, sign.edge());
            }
            write(context, text, wide, 0, 0, 0, sign.argb());
            pose.popPose();
        }
        mesh.submit(pose, context.submitNodeCollector(), mesh.soft, VistaTexture.light(VistaTexture.ID));
    }

    private static void write(LevelRenderContext context, FormattedCharSequence text, float wide, float right, float down,
                              float behind, int argb) {
        // The game treats nearly transparent text as fully opaque.
        if (argb >>> 24 <= 8) {
            return;
        }
        PoseStack pose = context.poseStack();
        pose.pushPose();
        pose.translate(right, down, behind);
        context.submitNodeCollector().submitText(pose, -wide / 2, -MIDDLE, text, false, Font.DisplayMode.NORMAL, BRIGHT, argb, 0, 0);
        pose.popPose();
    }

    /** Light around a word that is wider than high. */
    private static void glow(Brush brush, float wide, int argb) {
        double x = wide / 2 + 9;
        double y = 11;
        brush.point(Sprite.GLOW, -x, y, -0.5, 0, 1, argb);
        brush.point(Sprite.GLOW, x, y, -0.5, 1, 1, argb);
        brush.point(Sprite.GLOW, x, -y, -0.5, 1, 0, argb);
        brush.point(Sprite.GLOW, -x, -y, -0.5, 0, 0, argb);
    }

    /** Whether you see a bright sky from here. */
    private static boolean bright(Level level, Vec3 eye) {
        double day = 1 - level.getSkyDarken() / 11.0;
        return Colors.light(VistaClient.settings().visuals.look().middle()) * day > 0.27
                && level.getBrightness(LightLayer.SKY, BlockPos.containing(eye)) > 10;
    }

    private static Component styled(String text) {
        return Component.literal(text).withStyle(LARGE);
    }

    /** How far it is to the next wall in front of the camera. */
    private static double free(LocalPlayer player, Vec3 eye, float yaw) {
        double angle = Math.toRadians(yaw);
        Vec3 to = eye.add(-Math.sin(angle) * 8, 0.6, Math.cos(angle) * 8);
        HitResult hit = player.level().clip(new ClipContext(eye, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player));
        return hit.getType() == HitResult.Type.MISS ? 8 : hit.getLocation().distanceTo(eye);
    }
}
