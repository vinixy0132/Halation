package com.vinixy.vista.fabric;

import com.vinixy.vista.core.Atlas;
import com.vinixy.vista.core.Atlas.Sprite;
import com.vinixy.vista.core.Brand;
import com.vinixy.vista.core.Canvas;
import com.vinixy.vista.core.Colors;
import com.vinixy.vista.core.Supply;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;

/** Draws the HUD and the menus with the game's own GUI renderer. */
public final class GuiCanvas implements Canvas {
    private static final Style REGULAR = Style.EMPTY.withFont(new FontDescription.Resource(VistaClient.id("ui")));
    private static final Style BOLD = Style.EMPTY.withFont(new FontDescription.Resource(VistaClient.id("ui_bold")));
    private static final Map<String, Component> THIN = recent();
    private static final Map<String, Component> THICK = recent();
    private static final Map<String, Integer> WIDE = recent();
    private static final Map<String, Integer> WIDE_BOLD = recent();
    final GuiGraphicsExtractor graphics;
    private final Font font = Minecraft.getInstance().font;
    private final List<ItemStack> gear;
    /** How many real pixels one unit has. It differs from the game's scale in menus that are drawn at a size of their own. */
    final int pixels;

    public GuiCanvas(GuiGraphicsExtractor graphics) {
        this(graphics, List.of());
    }

    GuiCanvas(GuiGraphicsExtractor graphics, List<ItemStack> gear) {
        this(graphics, gear, Minecraft.getInstance().getWindow().getGuiScale());
    }

    GuiCanvas(GuiGraphicsExtractor graphics, List<ItemStack> gear, int pixels) {
        this.graphics = graphics;
        this.gear = gear;
        this.pixels = pixels;
    }

    @Override
    public void fill(int x, int y, int width, int height, int argb) {
        graphics.fill(x, y, x + width, y + height, argb);
    }

    /** Fades from one colour at the top to another at the bottom. */
    void fall(int x, int y, int width, int height, int top, int bottom) {
        graphics.fillGradient(x, y, x + width, y + height, top, bottom);
    }

    /** Fades from one colour on the left to another on the right. */
    void fade(int x, int y, int width, int height, int left, int right) {
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y + height).rotate((float) (-Math.PI / 2));
        graphics.fillGradient(0, 0, height, width, left, right);
        graphics.pose().popMatrix();
    }

    /** A soft light around a point. */
    void glow(double x, double y, double wide, double high, int argb) {
        sprite(Sprite.GLOW, (int) Math.round(x - wide), (int) Math.round(y - high), (int) Math.round(wide * 2),
                (int) Math.round(high * 2), argb);
    }

    @Override
    public void panel(int x, int y, int width, int height, int radius, int argb) {
        if (width <= 0 || height <= 0 || argb >>> 24 == 0) {
            return;
        }
        int r = Math.min(radius, Math.min(width, height) / 2);
        if (r <= 0) {
            fill(x, y, width, height, argb);
            return;
        }
        RoundPanel.draw(graphics, x, y, width, height, r, argb, argb, false, true);
    }

    /** A rounded bar that goes from one colour on the left to another on the right. foot says whether it is round below too. */
    void bar(int x, int y, int width, int height, int r, int left, int right, boolean foot) {
        RoundPanel.draw(graphics, x, y, width, height, r, left, right, true, foot);
    }

    /** A rounded panel that goes from one colour at the top to another at the bottom. */
    void sheet(int x, int y, int width, int height, int r, int top, int bottom) {
        RoundPanel.draw(graphics, x, y, width, height, r, top, bottom, false, true);
    }

    /** Rounds something already drawn, by painting its corners in the colour around it. */
    public void roundOff(int x, int y, int width, int height, int radius, int around) {
        Sprite s = Sprite.NOTCH;
        int half = s.width / 2;
        for (int i = 0; i < 4; i++) {
            int right = i % 2;
            int bottom = i / 2;
            graphics.blit(RenderPipelines.GUI_TEXTURED, VistaTexture.ID, x + right * (width - radius), y + bottom * (height - radius),
                    s.x + right * half, s.y + bottom * half, radius, radius, half, half, Atlas.SIZE, Atlas.SIZE, around);
        }
    }

    public void sprite(Sprite s, int x, int y, int width, int height, int argb) {
        graphics.blit(RenderPipelines.GUI_TEXTURED, VistaTexture.ID, x, y, s.x, s.y, width, height, s.width, s.height,
                Atlas.SIZE, Atlas.SIZE, argb);
    }

    /** A whole texture stretched over a rectangle. */
    void picture(Identifier id, int x, int y, int width, int height, int argb) {
        graphics.blit(RenderPipelines.GUI_TEXTURED, id, x, y, 0, 0, width, height, width, height, argb);
    }

    void icon(MenuIcon icon, int x, int y, int size, int argb) {
        int wide = size * pixels;
        Identifier id = Pictures.get(List.of(icon, wide), wide, wide, true, () -> icon.paint(wide));
        if (id != null) {
            picture(id, x, y, size, size, argb);
        }
    }

    /** A mascot around a point, as large as fits into room while all its pixels stay equally large. */
    void mascot(Brand brand, int x, int y, int room, int argb) {
        int wide = Math.max(1, room * pixels / Brand.MASCOT) * Brand.MASCOT;
        while (wide % pixels != 0) {
            wide -= Brand.MASCOT;
        }
        int size = Math.max(Brand.MASCOT / 2, wide / pixels);
        Identifier id = Pictures.get(List.of("mascot", brand), Brand.MASCOT, Brand.MASCOT, false, brand::mascot);
        if (id != null) {
            picture(id, x - size / 2, y - size / 2, size, size, argb);
        }
    }

    @Override
    public void text(String text, int x, int y, int argb, boolean bold) {
        // The game treats nearly transparent text as fully opaque.
        if (argb >>> 24 > 8) {
            graphics.text(font, styled(text, bold), x, y - 1, argb, false);
        }
    }

    @Override
    public void textFitted(String text, int x, int y, int width, int height, double size, int argb, boolean bold) {
        if (pixels == 1) {
            // Smaller letters would lose whole lines here, so what does not fit is left out.
            textCentered(textWidth(text, bold) <= width ? text : text.split(" ")[0], x, y, width, height, argb, bold);
            return;
        }
        double wide = textWidth(text, bold);
        double fit = Math.min(size, width / wide);
        scaled(text, x + (width - wide * fit) / 2, y + (height + capHeight() * fit) / 2, fit, argb, bold);
    }

    /** Text on the middle of a row that gets a little smaller when there is little room, and is cut after that. */
    void line(String text, double x, int y, int height, int room, int argb, boolean bold) {
        double size = Math.min(1, (double) room / Math.max(1, textWidth(text, bold)));
        String shown = text;
        if (size < 0.8) {
            size = 0.8;
            while (textWidth(shown + "…", bold) * size > room && shown.length() > 1) {
                shown = shown.substring(0, shown.length() - 1);
            }
            shown = shown.strip() + "…";
        }
        scaled(shown, x, y + (height + capHeight() * size) / 2, size, argb, bold);
    }

    /** Text at another size, standing on the line y. */
    void scaled(String text, double x, double y, double size, int argb, boolean bold) {
        graphics.pose().pushMatrix();
        graphics.pose().translate((float) x, (float) y).scale((float) size, (float) size);
        text(text, 0, -capHeight(), argb, bold);
        graphics.pose().popMatrix();
    }

    @Override
    public int textWidth(String text, boolean bold) {
        if (Minecraft.getInstance().gui.overlay() != null) {
            // The letters may still be loading, so this width would be wrong later.
            return font.width(styled(text, bold));
        }
        return (bold ? WIDE_BOLD : WIDE).computeIfAbsent(text, t -> font.width(styled(t, bold)));
    }

    @Override
    public int capHeight() {
        return 6;
    }

    @Override
    public void gearIcon(int index, int x, int y) {
        if (index < gear.size()) {
            graphics.item(gear.get(index), x, y);
        }
    }

    @Override
    public void stockIcon(int index, int x, int y) {
        graphics.item(supply(Supply.values()[index]), x, y);
    }

    private static ItemStack supply(Supply supply) {
        return switch (supply) {
            case TOTEM -> new ItemStack(Items.TOTEM_OF_UNDYING);
            case CRYSTAL -> new ItemStack(Items.END_CRYSTAL);
            case PEARL -> new ItemStack(Items.ENDER_PEARL);
            case GOLDEN_APPLE -> new ItemStack(Items.GOLDEN_APPLE);
            case OBSIDIAN -> new ItemStack(Items.OBSIDIAN);
            case ANCHOR -> new ItemStack(Items.RESPAWN_ANCHOR);
            case GLOWSTONE -> new ItemStack(Items.GLOWSTONE);
            case WIND_CHARGE -> new ItemStack(Items.WIND_CHARGE);
            case ROCKET -> new ItemStack(Items.FIREWORK_ROCKET);
            case TNT_CART -> new ItemStack(Items.TNT_MINECART);
            case RAIL -> new ItemStack(Items.RAIL);
            case ARROW -> new ItemStack(Items.ARROW);
            case HEALING -> PotionContents.createItemStack(Items.SPLASH_POTION, Potions.STRONG_HEALING);
            case XP_BOTTLE -> new ItemStack(Items.EXPERIENCE_BOTTLE);
            case COBWEB -> new ItemStack(Items.COBWEB);
        };
    }

    @Override
    public boolean cover(int id, int x, int y, int size) {
        Identifier picture = MusicPlayer.cover(id);
        if (picture == null) {
            return false;
        }
        picture(picture, x, y, size, size, Colors.WHITE);
        return true;
    }

    @Override
    public void note(int x, int y, int size, int argb) {
        sprite(Sprite.NOTE, x, y, size, size, argb);
    }

    @Override
    public void wifi(int x, int y, int size, int argb) {
        icon(MenuIcon.WIFI, x, y, size, argb);
    }

    @Override
    public void clip(int x, int y, int width, int height) {
        graphics.enableScissor(x, y, x + width, y + height);
    }

    @Override
    public void unclip() {
        graphics.disableScissor();
    }

    /** False when a rectangle is completely clipped away. */
    boolean shows(int x, int y, int width, int height) {
        ScreenRectangle clip = graphics.scissorStack.peek();
        ScreenRectangle place = new ScreenRectangle(x, y, width, height).transformAxisAligned(graphics.pose());
        return clip == null || clip.intersects(place);
    }

    /** Kept, because the game remembers in it which letters it is made of. */
    private static Component styled(String text, boolean bold) {
        return (bold ? THICK : THIN).computeIfAbsent(text, t -> Component.literal(t).withStyle(bold ? BOLD : REGULAR));
    }

    /** Forgets what was not used for the longest time. */
    private static <T> Map<String, T> recent() {
        return new LinkedHashMap<>(256, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, T> eldest) {
                return size() > 600;
            }
        };
    }
}
