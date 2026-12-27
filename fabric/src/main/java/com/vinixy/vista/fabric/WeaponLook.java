package com.vinixy.vista.fabric;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.vinixy.vista.core.Finish;
import com.vinixy.vista.core.Inspect;
import com.vinixy.vista.core.InspectMotion;
import com.vinixy.vista.core.InspectPose;
import com.vinixy.vista.core.Knife;
import com.vinixy.vista.core.KnifeMoves;
import com.vinixy.vista.core.WeaponPivot;
import com.vinixy.vista.core.Weapons;
import com.vinixy.vista.core.Weapons.Kind;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;

/** Draws weapon finishes and the inspect animation. */
public final class WeaponLook {
    /** How long after a kill the new number is written to the settings file. */
    private static final int SAVE_TICKS = 60;

    private static final InspectMotion MOTION = new InspectMotion();
    private static KeyMapping inspect;
    /** Whether an inspect was asked for on the quick wheel. */
    private static boolean soon;
    private static InspectPose pose = InspectPose.REST;
    /** The second push dagger. */
    private static InspectPose otherPose = InspectPose.REST;
    private static Item held;
    private static Kind kind;
    private static int slot = -1;
    private static int hurt;
    private static long lastNanos;
    /** Slashes with a knife go to one side and then to the other. */
    private static boolean back;
    private static float lastSwing;
    /** Seconds in which the empty hand comes up, and how far it has. */
    private static final double RISE = 0.35;
    private static double besides;
    /** What you attacked or shot with last. */
    private static Kind used;
    private static Kind shot = Kind.BOW;
    private static int saveIn;

    private WeaponLook() {
    }

    static void register(KeyMapping.Category category) {
        inspect = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.vista.inspect", InputConstants.KEY_V, category));
        HudElementRegistry.addLast(VistaClient.id("weapon"),
                (graphics, delta) -> WeaponCaption.draw(graphics, MOTION, kind));
        ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloadListener(VistaClient.id("weapons"),
                (ResourceManagerReloadListener) manager -> WeaponSkins.forget());
        AttackEntityCallback.EVENT.register((player, level, hand, target, result) -> {
            if (level.isClientSide() && player == Minecraft.getInstance().player) {
                used = WeaponSkins.kind(player.getMainHandItem());
            }
            return InteractionResult.PASS;
        });
        ClientTickEvents.END_CLIENT_TICK.register(WeaponLook::tick);
        ClientLifecycleEvents.CLIENT_STOPPING.register(minecraft -> saveKills());
    }

    static Weapons weapons() {
        return VistaClient.settings().weapons;
    }

    private static void tick(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;
        if (player == null) {
            MOTION.clear();
            saveKills();
            return;
        }
        if (player.isUsingItem()) {
            Kind using = WeaponSkins.kind(player.getUseItem());
            shot = using == Kind.BOW || using == Kind.CROSSBOW ? using : shot;
        }
        if (saveIn > 0 && --saveIn == 0) {
            VistaClient.save();
        }
    }

    private static void saveKills() {
        if (saveIn > 0) {
            saveIn = 0;
            VistaClient.save();
        }
    }

    // ---- Inspecting

    /** Once for every picture in first person, before the hands are drawn. */
    public static void frame(AvatarRenderState body, FirstPersonHandsAndItemsRenderState hands) {
        long now = System.nanoTime();
        double seconds = Math.min(0.1, (now - lastNanos) / 1e9);
        lastNanos = now;
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (body == null || player == null) {
            return;
        }
        Weapons w = weapons();
        ItemStack item = hands.mainHandItem;
        int at = player.getInventory().getSelectedSlot();
        if (item.getItem() != held || at != slot) {
            MOTION.cancel();
            // While the old item sinks the hand still shows it; the new one is drawn from below when it appears.
            if (item.getItem() != held) {
                held = item.getItem();
                kind = WeaponSkins.kind(item);
                MOTION.inHand(handed());
                if (w.enabled && w.draw && kind != null) {
                    MOTION.draw(kind, knife());
                }
            }
            slot = at;
        }
        boolean clicked = soon && minecraft.gui.screen() == null;
        soon &= !clicked;
        while (inspect.consumeClick()) {
            clicked = true;
        }
        boolean busy = busy(minecraft.options, player, body);
        MOTION.inHand(handed());
        if (busy) {
            MOTION.cancel();
        } else if (clicked && w.enabled && kind != null && minecraft.gui.screen() == null) {
            MOTION.press(w.inspect, kind, knife(), ThreadLocalRandom.current().nextDouble());
        }
        pose = MOTION.advance(seconds * w.inspectSpeed, inspect.isDown(), WeaponLook::swish);
        Knife knife = knife();
        boolean beside = handed() && w.hands == Weapons.Hands.TWO && knife != Knife.DAGGERS && hands.offHandItem.isEmpty();
        besides = Math.clamp(besides + (beside ? seconds : -seconds) / RISE, 0, 1);
        if (knife != Knife.NONE) {
            // Every attack begins at 0, also when the one before is not over.
            if (body.swingAnimation > 0 && (lastSwing == 0 || body.swingAnimation < lastSwing)) {
                back = !back;
            }
            lastSwing = body.swingAnimation;
            if (WeaponSkins.kind(player.getMainHandItem()) == Kind.SWORD) {
                // The game would hide the flips and slashes: it lowers the hand after each attack and for a new item.
                hands.mainHandHeight = 1;
                hands.oldMainHandHeight = 1;
            }
            double moving = MOTION.moving();
            InspectPose still = pose.plus(KnifeMoves.held(knife, handed(), moving), 1);
            InspectPose slash = KnifeMoves.slash(knife, handed(), lastSwing, back);
            boolean pair = knife == Knife.DAGGERS && WeaponSkins.kind(hands.offHandItem) == Kind.SWORD;
            InspectPose strike = pose.plus(KnifeMoves.held(knife, handed(), Math.max(moving, KnifeMoves.reach(lastSwing))), 1)
                    .plus(slash, 1);
            otherPose = pair && back ? strike : still;
            pose = pair && back ? still : strike;
            if (pair) {
                hands.offHandHeight = 1;
                hands.oldOffHandHeight = 1;
                if (back) {
                    hands.attackHand = InteractionHand.OFF_HAND;
                }
            }
        }
    }

    /** The knife that is shown in place of the weapon in the hand. */
    static Knife knife() {
        return kind == Kind.SWORD && weapons().enabled ? weapons().knife : Knife.NONE;
    }

    /** Whether a hand is seen around the knife. */
    private static boolean handed() {
        return knife() != Knife.NONE && weapons().hands != Weapons.Hands.NONE;
    }

    /** How far the empty hand has come up, from 0, below the screen, to 1. */
    static double besides() {
        return KnifeMoves.eased(besides);
    }

    /** From 0 to 1, how much a move or an attack takes the other hand's place on the screen. */
    static double moving() {
        return MOTION.moving();
    }

    static double striking() {
        return KnifeMoves.reach(lastSwing);
    }

    /** How far the hand has let go of the knife. */
    static double loose() {
        return MOTION.loose();
    }

    /** For each finger of the hand that holds the knife how far it is open. */
    static double[] fingers() {
        return MOTION.fingers();
    }

    static double[] hinges() {
        return MOTION.hinges();
    }

    /** Anything that matters more than looking at a weapon. */
    private static boolean busy(Options options, LocalPlayer player, AvatarRenderState body) {
        boolean struck = player.hurtTime > hurt;
        hurt = player.hurtTime;
        return struck || options.keyAttack.isDown() || options.keyUse.isDown() || body.isUsingItem || body.swingAnimation > 0
                || player.isDeadOrDying();
    }

    private static void swish(Inspect.Swish s) {
        if (weapons().inspectSounds) {
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.PLAYER_ATTACK_NODAMAGE,
                    (float) s.pitch(), (float) (s.volume() * 0.22)));
        }
    }

    /** What an empty second hand seems to hold: the other push dagger. Only for the picture. */
    public static ItemStack other(ItemStack main, ItemStack other) {
        Weapons w = weapons();
        return other.isEmpty() && w.enabled && w.knife == Knife.DAGGERS && w.hands != Weapons.Hands.ONE
                && WeaponSkins.kind(main) == Kind.SWORD ? main : other;
    }

    /** Moves an item, which is about to be drawn, into its pose. */
    public static void pose(PoseStack stack, InteractionHand hand) {
        boolean main = hand == InteractionHand.MAIN_HAND;
        WeaponHand.nothing();
        InspectPose p = main ? pose : otherPose;
        if (p.equals(InspectPose.REST) || kind == null || !main && knife() != Knife.DAGGERS) {
            return;
        }
        float side = Minecraft.getInstance().options.mainHand().get() == HumanoidArm.RIGHT == main ? 1 : -1;
        boolean held = handed();
        if (main && lastSwing > 0 && KnifeMoves.ownSwing(knife(), held)) {
            WeaponHand.still(stack, side);
        }
        InspectPose air = main ? MOTION.air() : InspectPose.REST;
        Matrix4f thrower = null;
        if (held && !air.equals(InspectPose.REST)) {
            stack.pushPose();
            turn(stack, side, p.plus(air, -1));
            thrower = new Matrix4f(stack.last().pose());
            stack.popPose();
        }
        turn(stack, side, p);
        if (held) {
            WeaponHand.wanted(side < 0, thrower == null ? null : thrower.mul(stack.last().pose().invert(new Matrix4f())));
        }
    }

    private static void turn(PoseStack stack, float side, InspectPose p) {
        double[] grip = WeaponPivot.of(kind);
        double[] m = p.matrix();
        stack.translate((float) (side * (p.x() + grip[0])), (float) (p.y() + grip[1]), (float) (p.z() + grip[2]));
        // Mirrored for the left hand: everything that leans to one side leans to the other.
        stack.mulPose(new Matrix4f((float) m[0], (float) (side * m[3]), (float) (side * m[6]), 0,
                (float) (side * m[1]), (float) m[4], (float) m[7], 0,
                (float) (side * m[2]), (float) m[5], (float) m[8], 0, 0, 0, 0, 1));
        stack.translate((float) (-side * grip[0]), (float) -grip[1], (float) -grip[2]);
    }

    /**
     * For the menu: a finish on a typical weapon of a kind, with the pattern and wear that are set, as a texture to stretch
     * over a whole tile. Null while it is still being painted. Ask again every frame, then moving finishes move here too.
     */
    public static Identifier tile(Kind kind, Finish finish) {
        return WeaponSkins.tile(kind, finish, weapons().seed, weapons().wear);
    }

    /** Starts an inspect as soon as no menu is open. */
    static void inspectSoon() {
        soon = true;
    }

    /** For tests: whether an inspect is running, and how far the weapon is from its resting place. */
    public static boolean inspecting() {
        return MOTION.looking();
    }

    public static InspectPose pose() {
        return pose;
    }

    // ---- Counting

    /** You defeated something. Called by {@link Combat}. */
    static void felled(LivingEntity victim) {
        DamageSource source = victim.getLastDamageSource();
        Kind by = used;
        if (source != null && source.getDirectEntity() instanceof ThrownTrident) {
            by = Kind.TRIDENT;
        } else if (source != null && source.getDirectEntity() instanceof AbstractArrow) {
            by = shot;
        }
        if (by != null) {
            weapons().kills(by, weapons().kills(by) + 1);
            saveIn = SAVE_TICKS;
        }
    }
}
