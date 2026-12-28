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
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.item.ItemStack;

/**
 * A second skin around a player's own one. On the local player it is seen instead of armour. Others keep their armour on,
 * because it matters in a fight.
 */
public final class SuitShell {
    private static final long FRAME_MILLIS = 110;
    /** In sixteenths of a block. The game's own sleeves stand 0.25 off the skin, the hat 0.5, and leggings 0.5. */
    private static final float BODY = 0.32F;
    private static final float HEAD = 0.56F;

    /** A picture of a suit, or of its light. */
    private record Art(Visuals.Suit suit, boolean own, int color, int frame, boolean bright) {
    }

    private static PlayerModel wide;
    private static PlayerModel slim;
    private Visuals.Suit shown = Visuals.Suit.NONE;
    private int shownFrame;
    /** The last pictures that were ready, the suit first and then its light. */
    private final Art[] last = new Art[2];

    /**
     * Takes the armour off the picture of the local player, because it would hide the suit. Elytra stay, they show that
     * the player can fly. So do pumpkins and heads, which are no armour. Someone invisible has no suit on, and seeing the
     * armour then tells them that others see it as well.
     */
    public static void replaceArmour(AvatarRenderState state) {
        replaceArmour(state, VistaClient.settings().visuals, OutfitWear.ME);
    }

    static void replaceArmour(AvatarRenderState state, Visuals v, OutfitWear wear) {
        if (v.suit == Visuals.Suit.NONE || state.isInvisible || state.isSpectator || !CosmeticsLayer.isMe(state)
                || wear.suit.picture(v, false) == null) {
            return;
        }
        state.headEquipment = ItemStack.EMPTY;
        if (!state.chestEquipment.has(DataComponents.GLIDER)) {
            state.chestEquipment = ItemStack.EMPTY;
        }
        state.legsEquipment = ItemStack.EMPTY;
        state.feetEquipment = ItemStack.EMPTY;
    }

    void submit(PoseStack pose, SubmitNodeCollector collector, int light, AvatarRenderState state, Visuals v) {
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
        SuitShell mine = OutfitWear.ME.suit;
        Identifier skin = mine.picture(v, false);
        if (skin != null) {
            collector.submitModelPart(arm, pose, RenderTypes.entityTranslucent(skin), light, OverlayTexture.NO_OVERLAY, null);
        }
        Identifier bright = skin == null ? null : mine.picture(v, true);
        if (bright != null) {
            collector.submitModelPart(arm, pose, RenderTypes.entityTranslucentEmissive(bright), light,
                    OverlayTexture.NO_OVERLAY, null);
        }
    }

    /** The frame for this moment, or the last one that is ready. */
    private Identifier picture(Visuals v, boolean bright) {
        // Only the light moves; the suit itself is one large picture.
        int frames = bright ? Math.max(1, SuitArt.frames(v.suit)) : 1;
        long now = Util.getMillis();
        if (bright && shown != v.suit) {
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
            Art art = new Art(v.suit, own, color, i, bright);
            Identifier id = frame(art, v);
            if (id != null && (i == wanted || i == shownFrame && found == null)) {
                found = id;
                shownFrame = bright ? i : shownFrame;
                last[bright ? 1 : 0] = art;
            }
        }
        // A new colour takes a moment to paint. Without the old one the suit would be gone until then.
        Art before = last[bright ? 1 : 0];
        return found == null && before != null && before.suit == v.suit ? Pictures.ready(before) : found;
    }

    private static Identifier frame(Art art, Visuals v) {
        int size = art.bright ? SuitArt.LIGHT_SIZE : SuitArt.SIZE;
        return Pictures.get(art, size, size, false, () -> {
            Visuals wanted = OutfitWear.copy(v);
            wanted.suit = art.suit;
            wanted.rainbow = false;
            wanted.ownColors = art.own;
            wanted.cosmeticColor = art.color;
            return art.bright ? SuitArt.light(art.suit, wanted, art.frame) : SuitArt.body(art.suit, wanted);
        });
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
