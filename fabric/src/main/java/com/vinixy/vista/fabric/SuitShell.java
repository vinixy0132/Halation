package com.vinixy.vista.fabric;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vinixy.vista.core.SuitArt;
import com.vinixy.vista.core.Visuals;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.PlayerModelType;

/** A second skin around the player's own one, thin enough to fit under armour. */
public final class SuitShell {
    private static final long FRAME_MILLIS = 110;
    /** In sixteenths of a block. The game's own sleeves stand 0.25 off the skin, the hat 0.5, and leggings 0.5. */
    private static final float BODY = 0.32F;
    private static final float HEAD = 0.56F;

    /** A picture of a suit, or only its bright parts. */
    private record Art(Visuals.Suit suit, boolean own, int color, int frame, boolean bright) {
    }

    private static PlayerModel wide;
    private static PlayerModel slim;
    private static Visuals.Suit shown = Visuals.Suit.NONE;
    private static int shownFrame;

    private SuitShell() {
    }

    static void submit(PoseStack pose, SubmitNodeCollector collector, int light, AvatarRenderState state) {
        Visuals v = VistaClient.settings().visuals;
        if (v.suit == Visuals.Suit.NONE) {
            return;
        }
        PlayerModel model = model(state.skin.model());
        Identifier skin = picture(v, false);
        if (skin != null) {
            // It covers the body, so it has to flash like the body when hurt.
            collector.submitModel(model, state, pose, RenderTypes.entityTranslucent(skin), light,
                    LivingEntityRenderer.getOverlayCoords(state, 0), state.outlineColor);
        }
        Identifier bright = skin == null ? null : picture(v, true);
        if (bright != null) {
            collector.submitModel(model, state, pose, RenderTypes.entityTranslucentEmissive(bright), light,
                    OverlayTexture.NO_OVERLAY, 0);
        }
    }

    /** The arm seen in first person. */
    public static void hand(PoseStack pose, SubmitNodeCollector collector, int light, boolean left) {
        Visuals v = VistaClient.settings().visuals;
        Minecraft minecraft = Minecraft.getInstance();
        if (v.suit == Visuals.Suit.NONE || minecraft.player == null) {
            return;
        }
        PlayerModel model = model(minecraft.player.getSkin().model());
        ModelPart arm = left ? model.leftArm : model.rightArm;
        arm.resetPose();
        arm.zRot = left ? -0.1F : 0.1F;
        Identifier skin = picture(v, false);
        if (skin != null) {
            collector.submitModelPart(arm, pose, RenderTypes.entityTranslucent(skin), light, OverlayTexture.NO_OVERLAY, null);
        }
        Identifier bright = skin == null ? null : picture(v, true);
        if (bright != null) {
            collector.submitModelPart(arm, pose, RenderTypes.entityTranslucentEmissive(bright), light,
                    OverlayTexture.NO_OVERLAY, null);
        }
    }

    /** The frame for this moment, or the last one that is ready. */
    private static Identifier picture(Visuals v, boolean bright) {
        int frames = Math.max(1, SuitArt.frames(v.suit));
        long now = Util.getMillis();
        if (shown != v.suit) {
            shown = v.suit;
            shownFrame = 0;
        }
        int wanted = (int) (now / FRAME_MILLIS % frames);
        boolean own = v.ownColors && !v.rainbow;
        // The rainbow moves in steps, because each new colour means painting every frame again.
        int color = own ? 0 : v.cosmeticColor(now / 500 * 500);
        Identifier found = null;
        for (int i = 0; i < frames; i++) {
            // Asking for all of them keeps the whole film ready.
            Identifier id = frame(new Art(v.suit, own, color, i, bright), v);
            if (id != null && (i == wanted || i == shownFrame && found == null)) {
                found = id;
                shownFrame = i;
            }
        }
        return found;
    }

    private static Identifier frame(Art art, Visuals v) {
        return Pictures.get(art, SuitArt.SIZE, SuitArt.SIZE, false, () -> {
            Visuals wanted = OutfitWear.copy(v);
            wanted.suit = art.suit;
            wanted.rainbow = false;
            wanted.ownColors = art.own;
            wanted.cosmeticColor = art.color;
            int[] pixels = SuitArt.pixels(art.suit, wanted, art.frame);
            return art.bright ? brightParts(pixels) : pixels;
        });
    }

    /** Keeps what looks like it gives off light: strong and bright colours. */
    private static int[] brightParts(int[] pixels) {
        int[] out = new int[pixels.length];
        for (int i = 0; i < pixels.length; i++) {
            int c = pixels[i];
            int most = Math.max(c >> 16 & 255, Math.max(c >> 8 & 255, c & 255));
            double t = Math.clamp((most / 255.0 - 0.5) / 0.4, 0, 1);
            int alpha = (int) ((c >>> 24) * t * t * (3 - 2 * t) * 0.85);
            out[i] = alpha << 24 | c & 0xFFFFFF;
        }
        return out;
    }

    private static PlayerModel model(PlayerModelType type) {
        if (wide == null) {
            wide = make(false);
            slim = make(true);
        }
        return type == PlayerModelType.SLIM ? slim : wide;
    }

    private static PlayerModel make(boolean slimArms) {
        MeshDefinition mesh = PlayerModel.createMesh(new CubeDeformation(BODY), slimArms);
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-4, -8, -4, 8, 8, 8, new CubeDeformation(HEAD)), PartPose.ZERO);
        // The outer layer of a skin has no picture of its own here.
        head.clearChild("hat");
        root.getChild("body").clearChild("jacket");
        root.getChild("left_arm").clearChild("left_sleeve");
        root.getChild("right_arm").clearChild("right_sleeve");
        root.getChild("left_leg").clearChild("left_pants");
        root.getChild("right_leg").clearChild("right_pants");
        return new PlayerModel(LayerDefinition.create(mesh, 64, 64).bakeRoot(), slimArms);
    }
}
