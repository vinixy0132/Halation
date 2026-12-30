package com.vinixy.vista.fabric;

import com.vinixy.vista.core.BlockOutline;
import com.vinixy.vista.core.Gloss;
import com.vinixy.vista.core.CapePicture;
import com.vinixy.vista.core.Clutter;
import com.vinixy.vista.core.Colors;
import com.vinixy.vista.core.Crosshair;
import com.vinixy.vista.core.Daytime;
import com.vinixy.vista.core.DiscordStatus;
import com.vinixy.vista.core.Feel;
import com.vinixy.vista.core.HalationPlus;
import com.vinixy.vista.core.HandView;
import com.vinixy.vista.core.HitEffect;
import com.vinixy.vista.core.HudElement;
import com.vinixy.vista.core.KillEffect;
import com.vinixy.vista.core.Look;
import com.vinixy.vista.core.LyricStage;
import com.vinixy.vista.core.MenuColor;
import com.vinixy.vista.core.OwnCape;
import com.vinixy.vista.core.ParticleSet;
import com.vinixy.vista.core.Performance;
import com.vinixy.vista.core.Pvp;
import com.vinixy.vista.core.Quick;
import com.vinixy.vista.core.SkyPreset;
import com.vinixy.vista.core.Share;
import com.vinixy.vista.core.Supply;
import com.vinixy.vista.core.SwingStyle;
import com.vinixy.vista.core.Tools;
import com.vinixy.vista.core.Updating;
import com.vinixy.vista.core.VistaSettings;
import com.vinixy.vista.core.Visuals;
import com.vinixy.vista.core.Wardrobe.Shot;
import com.vinixy.vista.core.Weather;
import com.vinixy.vista.core.WorldTheme;
import com.vinixy.vista.fabric.MenuStage.Show;
import com.vinixy.vista.fabric.Setting.Chips.Chip;
import com.vinixy.vista.fabric.Setting.Chips;
import com.vinixy.vista.fabric.Setting.Heading;
import com.vinixy.vista.fabric.Setting.Note;
import com.vinixy.vista.fabric.Setting.Slider;
import com.vinixy.vista.fabric.Setting.Swatches;
import com.vinixy.vista.fabric.Setting.Toggle;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** What the menu offers: pages, their tabs and every setting on them. */
final class MenuPages {
    /** Pictures of an effect that is being played on its tile. */
    private static final int FRAMES = 14;
    /** Longer effects are played faster on the tiles, because there are only so many pictures. */
    private static final double LOOP = 1.7;
    private static final double JUMP = 0.9;

    record Page(MenuIcon icon, String name, List<Tab> tabs) {
    }

    /** foot stays in view below the scrolling body. preview is drawn on the stage instead of the player, if there is one. */
    record Tab(String name, Show show, MenuPreview preview, List<Setting> body, List<Setting> foot) {
    }

    /** own is the picture of the player's own cape, null for everything else. */
    private record Worn(Object item, Object own, boolean plain, int color, int width, int height) {
    }

    private record Moment(Object item, int frame, int color, int width, int height) {
    }

    private interface Painter {
        int[] paint(double seconds, int width, int height);
    }

    private MenuPages() {
    }

    static List<Page> all() {
        VistaSettings s = VistaClient.settings();
        Visuals v = s.visuals;
        return List.of(
                new Page(MenuIcon.THEMES, "Themes", List.of(themes(s, v), presets(), menus(s), updates(s))),
                new Page(MenuIcon.SKY, "Sky", List.of(sky(v), air(s.feel))),
                new Page(MenuIcon.WEAR, "Wear", wear(v)),
                new Page(MenuIcon.EFFECTS, "Effects", effects(v)),
                new Page(MenuIcon.WEAPONS, "Weapons", MenuWeapons.tabs(s.weapons)),
                new Page(MenuIcon.PVP, "PvP", List.of(
                        new Tab("Styles", Show.SCREEN, new MenuPreview.Style(), styles(s.pvp), List.of()),
                        new Tab("View", Show.SCREEN, new MenuPreview.Fight(), pvp(s.pvp, s.feel), List.of()),
                        new Tab("Particles", Show.SCREEN, new MenuTools(MenuTools.REMOVED), cleaner(s.tools), List.of()),
                        new Tab("Packs", Show.SCREEN, new MenuPreview.Packs(), MenuPacks.all(), List.of()))),
                new Page(MenuIcon.TOOLS, "Tools", tools(s.tools, s.feel)),
                new Page(MenuIcon.HUD, "HUD", List.of(
                        new Tab("Parts", Show.SCREEN, new MenuPreview.Hud(), hud(s), List.of()),
                        new Tab("Lyrics", Show.SCREEN, new MenuPreview.Song(), lyrics(s), List.of()))),
                new Page(MenuIcon.CROSSHAIR, "Crosshair", List.of(screen(new MenuPreview.Aim(), crosshair(s.crosshair)))),
                new Page(MenuIcon.VIEW, "View", List.of(screen(new MenuPreview.View(), view(s, v)))),
                new Page(MenuIcon.SPEED, "Speed", List.of(speed(s.performance))));
    }

    private static Tab screen(MenuPreview preview, List<Setting> body) {
        return new Tab("", Show.SCREEN, preview, body, List.of());
    }

    private static Tab presets() {
        return new Tab("Presets", Show.FRONT, null, List.of(
                new Heading("Ready to use"), MenuStyles.presets(), new Heading("Your own"), new MenuSlots(),
                new Note("A slot keeps everything: look, HUD, skins and settings. Kills keep counting.")), List.of());
    }

    private static Tab menus(VistaSettings s) {
        List<Chip> chips = new ArrayList<>();
        for (Quick q : Quick.values()) {
            chips.add(Chip.toggle(q.title, () -> s.quick().contains(q), b -> s.quick(q, b)));
        }
        return new Tab("Menu", Show.FRONT, null, List.of(
                new Heading("How the menu opens"), new MenuChoice(),
                new Chips("Menu colour", Stream.of(MenuColor.values())
                        .map(c -> new Chip(c.title, () -> s.menuColor == c, () -> s.menuColor = c)).toList()),
                new Heading("Quick wheel"),
                new Toggle("Quick wheel", () -> s.wheel, b -> s.wheel = b),
                new Note("Hold " + ToolKit.key("wheel") + ", move to a favourite and let go. It works next to every menu. The key "
                        + "can be changed in the list of keys."),
                new Chips("On the wheel, " + Quick.LEAST + " to " + Quick.MOST, chips)), List.of());
    }

    private static Tab updates(VistaSettings s) {
        List<Chip> modes = new ArrayList<>();
        for (Updating mode : Updating.values()) {
            modes.add(new Chip(mode.title, () -> s.updates == mode, () -> Updates.mode(mode)));
        }
        return new Tab("Updates", Show.FRONT, null, List.of(
                new MenuUpdate(), new Chips("Get new versions", modes),
                new Note("A new version comes from Halation's page on GitHub, is checked, and goes into your mods folder after "
                        + "you close the game. Your settings and other mods stay as they are."),
                new Note("The version before stays in config/vista/updates.")), List.of());
    }

    /** Takes everything off. */
    static void undress() {
        TryOn.clear();
        Visuals v = VistaClient.settings().visuals;
        v.head = Visuals.HeadCosmetic.NONE;
        v.back = Visuals.BackCosmetic.NONE;
        v.cape = Visuals.Cape.NONE;
        v.tail = Visuals.Tail.NONE;
        v.suit = Visuals.Suit.NONE;
        v.companion = Visuals.Companion.NONE;
        v.neck = Visuals.Neck.NONE;
        v.feet = Visuals.Feet.NONE;
        v.aura = Visuals.Aura.NONE;
    }

    private static Tab themes(VistaSettings s, Visuals v) {
        MenuTiles<WorldTheme> tiles = new MenuTiles<>("Theme", MenuTiles.Kind.CARD, List.of(WorldTheme.values()),
                () -> v.theme, t -> t.apply(s), Setting::label, t -> null,
                (t, w, h, moving) -> card(t.sky.look, t.surface, w, h));
        Chips parts = new Chips("A theme also changes", List.of(
                Chip.toggle("Land", () -> v.themeLand, b -> v.themeLand = b),
                Chip.toggle("Light", () -> v.themeLight, b -> v.themeLight = b),
                Chip.toggle("Mood", () -> v.themeGrade, b -> v.themeGrade = b),
                Chip.toggle("Menus", () -> v.themeMenus, b -> v.themeMenus = b),
                Chip.toggle("Font", () -> v.themeFont, b -> v.themeFont = b),
                Chip.toggle("Outfit", () -> v.themeOutfit, b -> {
                    v.themeOutfit = b;
                    if (b) {
                        v.theme.wear(v);
                    }
                })));
        return new Tab("Themes", Show.FRONT, null,
                List.of(new Heading("Client look"), new MenuLooks(), new Heading("World theme"), tiles, parts), List.of());
    }

    private static Tab sky(Visuals v) {
        MenuTiles.Picture<SkyPreset> picture = (x, w, h, moving) -> {
            Visuals shown = new Visuals();
            shown.sky = x;
            shown.skyTop = v.skyTop;
            shown.skyHorizon = v.skyHorizon;
            return card(shown.look(), v.theme.surface, w, h);
        };
        MenuTiles<SkyPreset> tiles = new MenuTiles<>("Sky", MenuTiles.Kind.CARD, List.of(SkyPreset.values()), () -> v.sky,
                x -> v.sky = x, x -> x == SkyPreset.CUSTOM ? "My colours" : Setting.label(x), x -> null, picture);
        // Picking a colour only makes sense for the sky that uses it.
        return new Tab("Skies", Show.FRONT, null, List.of(tiles, new Heading("My colours"),
                new Swatches("High up", () -> v.skyTop, i -> {
                    v.skyTop = i;
                    v.sky = SkyPreset.CUSTOM;
                }), new Swatches("At the horizon", () -> v.skyHorizon, i -> {
                    v.skyHorizon = i;
                    v.sky = SkyPreset.CUSTOM;
                })), List.of());
    }

    private static Tab air(Feel f) {
        return new Tab("Weather", Show.FRONT, null, List.of(
                Chips.of("Time of day", Daytime.class, () -> f.daytime, x -> f.daytime = x),
                new Slider("My own hour", 0, 23.75, 0.25, () -> f.hour, d -> {
                    f.hour = d;
                    f.daytime = Daytime.MY_OWN;
                }, d -> String.format(Locale.ROOT, "%d:%02d", (int) d, (int) Math.round(d % 1 * 60))),
                Chips.of("Weather", Weather.class, () -> f.weather, x -> f.weather = x),
                new Note("Only your own sky changes. The world keeps its time and weather, and the land never gets brighter than "
                        + "it really is.")), List.of());
    }

    private static Identifier card(Look look, int foot, int w, int h) {
        double round = 6.0 * h / 48;
        return Pictures.get(List.of("card", look, foot, w, h), w, h, true, () -> MenuArt.card(look, w, h, round, foot));
    }

    private static List<Tab> wear(Visuals v) {
        // The shorter name leaves room for one more button on the page with the capes.
        Function<String, Chip> original = name -> Chip.toggle(name, () -> v.ownColors && !v.rainbow, b -> {
            v.ownColors = b;
            v.rainbow = false;
        });
        Chip rainbow = Chip.toggle("Rainbow", () -> v.rainbow, b -> v.rainbow = b);
        Chip wavy = Chip.toggle("Wavy", () -> v.wavyCape, b -> v.wavyCape = b);
        Swatches color = new Swatches("Own colour", () -> v.cosmeticColor, i -> {
            v.cosmeticColor = i;
            v.ownColors = false;
            v.rainbow = false;
        });
        List<Setting> foot = List.of(new Chips("", List.of(original.apply("Original colours"), rainbow)), color);
        List<Setting> capeFoot = List.of(new Chips("", List.of(wavy, original.apply("Original"), rainbow)), color);
        List<Tab> all = new ArrayList<>();
        all.add(worn("Head", Show.FRONT, foot, Visuals.HeadCosmetic.class, () -> v.head, (x, e) -> x.head = e, Shot.FACE));
        all.add(worn("Wings", Show.BACK, foot, Visuals.BackCosmetic.class, () -> v.back, (x, e) -> x.back = e, Shot.BEHIND));
        all.add(capes(worn("Cape", Show.BACK, capeFoot, Visuals.Cape.class, () -> v.cape, (x, e) -> x.cape = e, Shot.CAPE)));
        all.add(worn("Tail", Show.TAIL, foot, Visuals.Tail.class, () -> v.tail, (x, e) -> x.tail = e, Shot.TAIL));
        all.add(worn("Suit", Show.FRONT, foot, Visuals.Suit.class, () -> v.suit, (x, e) -> x.suit = e, Shot.WHOLE));
        all.add(worn("Companion", Show.FRONT, foot, Visuals.Companion.class, () -> v.companion, (x, e) -> x.companion = e,
                Shot.SHOULDER));
        all.add(worn("Neck", Show.FRONT, foot, Visuals.Neck.class, () -> v.neck, (x, e) -> x.neck = e, Shot.BODY));
        all.add(worn("Feet", Show.FRONT, foot, Visuals.Feet.class, () -> v.feet, (x, e) -> x.feet = e, Shot.WHOLE));
        MenuTiles.Picture<Visuals.Aura> aura = (a, w, h, moving) -> moment(a, 2.4, 0.4, moving, tint(v, a), w, h,
                (t, pw, ph) -> MenuArt.aura(a, 2 + t, tint(v, a), pw, ph));
        Setting auras = shelf("Aura", Visuals.Aura.class, () -> v.aura, a -> v.aura = a, aura);
        all.add(new Tab("Aura", Show.FRONT, null, List.of(auras), foot));
        all.add(share(VistaClient.settings().share));
        all.add(plus());
        return all;
    }

    /** One of the pieces on the page of Halation Plus, which come from different shelves. */
    private record Piece<E extends Enum<E>>(E item, BiConsumer<Visuals, E> put, Shot shot, Show show) {
        void press() {
            MenuStage.plus = show;
            boolean on = HalationPlus.worn(VistaClient.settings().visuals).contains(item);
            TryOn.wear(on ? item.getDeclaringClass().getEnumConstants()[0] : item, put);
        }
    }

    private static Tab plus() {
        List<Piece<?>> pieces = List.of(
                new Piece<>(Visuals.HeadCosmetic.ECLIPSE_HALO, (x, e) -> x.head = e, Shot.FACE, Show.BACK),
                new Piece<>(Visuals.HeadCosmetic.ONI_MASK, (x, e) -> x.head = e, Shot.FACE, Show.FRONT),
                new Piece<>(Visuals.HeadCosmetic.AZURE_DRAGON, (x, e) -> x.head = e, Shot.FACE, Show.FRONT),
                new Piece<>(Visuals.HeadCosmetic.LIQUID_BLUE, (x, e) -> x.head = e, Shot.FACE, Show.FRONT),
                new Piece<>(Visuals.BackCosmetic.BLADE_WINGS, (x, e) -> x.back = e, Shot.BEHIND, Show.BACK),
                new Piece<>(Visuals.BackCosmetic.ASTRAL_WINGS, (x, e) -> x.back = e, Shot.BEHIND, Show.BACK),
                new Piece<>(Visuals.Cape.EVENT_HORIZON, (x, e) -> x.cape = e, Shot.CAPE, Show.BACK),
                new Piece<>(Visuals.Cape.SPIDER_LILY, (x, e) -> x.cape = e, Shot.CAPE, Show.BACK),
                new Piece<>(Visuals.Suit.KINTSUGI, (x, e) -> x.suit = e, Shot.WHOLE, Show.FRONT),
                new Piece<>(Visuals.Companion.SPIRIT_KOI, (x, e) -> x.companion = e, Shot.AROUND, Show.FRONT),
                new Piece<>(Visuals.Feet.SOUL_STEPS, (x, e) -> x.feet = e, Shot.WHOLE, Show.FRONT));
        Visuals v = VistaClient.settings().visuals;
        MenuTiles<Piece<?>> shelf = new MenuTiles<Piece<?>>("Plus pieces", MenuTiles.Kind.SHELF, pieces, () -> null, Piece::press,
                p -> Setting.label(p.item), p -> null, (p, w, h, moving) -> look(p, w, h))
                .on(p -> HalationPlus.worn(v).contains(p.item)).tried(p -> TryOn.has(p.item));
        Chip discord = new Chip("Open the Discord", () -> false, () -> ConfirmLinkScreen.confirmLinkNow(
                Minecraft.getInstance().gui.screen(), URI.create(DiscordStatus.INVITE), true));
        return new Tab("Plus", Show.PLUS, null, List.of(new MenuPlus(),
                new Setting.When(() -> Plus.state() == Plus.State.CODE,
                        new Note("Type /link in the Halation Discord and put this code in. This page notices by itself.")),
                new Setting.When(() -> Plus.state() == Plus.State.ALONE,
                        new Note("The role Halation Plus on our Discord unlocks these pieces. Link gives you a code to type there.")),
                new Setting.When(() -> Plus.state() == Plus.State.LINKED,
                        new Note("They unlock by themselves as soon as you have the role Halation Plus.")),
                new Setting.When(() -> !Plus.linked(), new Chips("", List.of(discord))),
                new Setting.When(Plus::linked, new Chips("", List.of(discord, new Chip("Unlink", () -> false, Plus::unlink)))),
                new Heading("Pieces"), shelf,
                new Note("Everybody can try them on here and sees them on members. Turn on Others see mine under Friends to show "
                        + "yours."),
                new Note("Linking keeps your Minecraft id and your Discord id together on our server until you unlink.")),
                List.of());
    }

    private static <E extends Enum<E>> Identifier look(Piece<E> p, int w, int h) {
        return look(p.item, p.put, p.shot, w, h);
    }

    private static Tab share(Share s) {
        return new Tab("Friends", Show.FRONT, null, List.of(
                new Toggle("Others see mine", () -> s.mine, b -> s.mine = b),
                new Toggle("I see theirs", () -> s.others, b -> s.others = b),
                note(OutfitShare.State.CLOSED, "The cosmetics server is not open yet."),
                note(OutfitShare.State.RESTING, "Works on every server you play on."),
                note(OutfitShare.State.REACHED, "Connected to the cosmetics server."),
                note(OutfitShare.State.AWAY, "The cosmetics server is down right now."),
                note(OutfitShare.State.REFUSED, "Mojang did not confirm your account, so others cannot see yours."),
                new Note("Your friends need Halation too. A change shows up for them within about 20 seconds. Armour stays "
                        + "visible."),
                new Note("Only your outfit and a proof of whose account it is are sent. Never your login or your own cape picture."),
                new Heading("Discord"),
                new Toggle("Show on my profile", () -> VistaClient.settings().discord, b -> VistaClient.settings().discord = b),
                new Toggle("Show the server", () -> VistaClient.settings().discordServer,
                        b -> VistaClient.settings().discordServer = b),
                new Note("Friends on Discord see Halation, your Minecraft version, your theme and your knife, and the name and "
                        + "picture of the server. Realms, home servers and addresses made of numbers are never named.")),
                List.of());
    }

    private static Setting note(OutfitShare.State state, String text) {
        return new Setting.When(() -> OutfitShare.state() == state, new Note(text));
    }

    private static <E extends Enum<E>> Tab worn(String name, Show show, List<Setting> foot, Class<E> type, Supplier<E> get,
                                                BiConsumer<Visuals, E> put, Shot shot) {
        return new Tab(name, show, null, List.of(shelf(name, type, get, e -> {
            if (e == Visuals.Cape.MY_PICTURE) {
                MenuCape.wear();
            } else {
                TryOn.wear(e, put);
            }
        }, (item, w, h, moving) -> look(item, put, item == Visuals.Companion.SPIRIT_KOI ? Shot.AROUND : item == Visuals.Companion.BALLOON ? Shot.ABOVE : shot, w, h))), foot);
    }

    /** One piece by itself, in the colours of the moment. */
    private static <E extends Enum<E>> Identifier look(E item, BiConsumer<Visuals, E> put, Shot shot, int w, int h) {
        Visuals v = VistaClient.settings().visuals;
        boolean own = v.ownColors && !v.rainbow;
        int color = own ? 0 : tint(v, item);
        CapePicture mine = item == Visuals.Cape.MY_PICTURE ? v.picture : null;
        return Pictures.get(new Worn(item, mine, own, color, w, h), w, h, true, () -> {
            Visuals only = new Visuals();
            only.picture = mine;
            put.accept(only, item);
            only.ownColors = own;
            only.cosmeticColor = color;
            return MenuArt.worn(only, shot, w, h);
        });
    }

    /** Above the shelf, the player's own picture and how it is cut. */
    private static Tab capes(Tab shelf) {
        VistaSettings s = VistaClient.settings();
        OwnCape own = s.ownCape;
        BooleanSupplier worn = () -> s.visuals.cape == Visuals.Cape.MY_PICTURE && !own.file.isEmpty();
        List<Setting> body = new ArrayList<>(List.of(new MenuCape(),
                new Setting.When(worn, new Chips("", List.of(
                        new Chip("Fill the cape", () -> !own.whole, () -> own.whole = false),
                        new Chip("Whole picture", () -> own.whole, () -> own.whole = true)))),
                new Setting.When(worn, new Slider("Picture size", 1, OwnCape.MOST_ZOOM, 0.05, () -> own.zoom, d -> own.zoom = d,
                        MenuPages::percent)),
                new Setting.When(worn, new Slider("Picture sideways", -1, 1, 0.02, () -> own.x, d -> own.x = d, MenuPages::decimal)),
                new Setting.When(worn, new Slider("Picture up and down", -1, 1, 0.02, () -> own.y, d -> own.y = d,
                        MenuPages::decimal))));
        body.addAll(shelf.body());
        return new Tab(shelf.name(), shelf.show(), shelf.preview(), body, shelf.foot());
    }

    /** With the rainbow on, the shelf shows the colours next to each other. */
    private static int tint(Visuals v, Enum<?> item) {
        return v.rainbow ? Colors.rainbow(item.ordinal() * 700L) : v.cosmeticColor;
    }

    private static <E extends Enum<E>> MenuTiles<E> shelf(String name, Class<E> type, Supplier<E> get, Consumer<E> set,
                                                          MenuTiles.Picture<E> picture) {
        List<E> items = new ArrayList<>(List.of(type.getEnumConstants()));
        if (type == Visuals.Cape.class) {
            // Among so many, the player's own would be hard to find at the end.
            items.add(1, items.removeLast());
        }
        List<E> best = items.stream().filter(HalationPlus::has).toList();
        items.removeAll(best);
        items.addAll(type == Visuals.Cape.class ? 2 : 1, best);
        return new MenuTiles<>(name, MenuTiles.Kind.SHELF, items, get, set,
                e -> Setting.label(e).replace(" wings", ""), MenuPages::plain, picture);
    }

    private static MenuIcon plain(Enum<?> item) {
        return switch (item.name()) {
            case "NONE" -> MenuIcon.NONE;
            case "RANDOM" -> MenuIcon.RANDOM;
            case "MY_PICTURE" -> VistaClient.settings().visuals.picture == null ? MenuIcon.THEMES : null;
            default -> null;
        };
    }

    private static List<Tab> effects(Visuals v) {
        Chips common = new Chips("", List.of(Chip.toggle("Sounds", () -> v.effectSounds, b -> v.effectSounds = b),
                Chip.toggle("Rainbow", () -> v.rainbow, b -> v.rainbow = b)));
        Swatches color = new Swatches("Colour", () -> v.effectColor, i -> {
            v.effectColor = i;
            v.rainbow = false;
        });
        Chips scope = new Chips("Whose falls", List.of(
                new Chip("Only mine", () -> v.killScope == Visuals.KillScope.MINE,
                        () -> v.killScope = Visuals.KillScope.MINE),
                new Chip("Everyone's", () -> v.killScope == Visuals.KillScope.EVERYONE,
                        () -> v.killScope = Visuals.KillScope.EVERYONE)));
        List<Setting> foot = List.of(common, color);
        MenuTiles.Picture<HitEffect> hit = (e, w, h, moving) -> moment(e, e.seconds, 0.32, moving, glow(v, e), w, h,
                (t, pw, ph) -> MenuArt.effect(e, e.seconds, t, glow(v, e), pw, ph));
        MenuTiles.Picture<KillEffect> kill = (e, w, h, moving) -> moment(e, e.seconds, 0.36, moving, glow(v, e), w, h,
                (t, pw, ph) -> MenuArt.effect(e, e.seconds, t, glow(v, e), pw, ph));
        MenuTiles.Picture<Visuals.JumpStyle> jump = (e, w, h, moving) -> moment(e, JUMP, 0.4, moving, glow(v, e), w, h,
                (t, pw, ph) -> MenuArt.effect(e, JUMP, t, glow(v, e), pw, ph));
        MenuTiles.Picture<Visuals.Trail> trail = (e, w, h, moving) -> moment(e, 1.26, 0, moving, glow(v, e), w, h,
                (t, pw, ph) -> MenuArt.trail(e, 3 + t, glow(v, e), pw, ph));
        MenuTiles.Picture<Visuals.Ambience> air = (e, w, h, moving) -> moment(e, 1.7, 0, moving, glow(v, e), w, h,
                (t, pw, ph) -> MenuArt.air(e, 7 + t, glow(v, e), pw, ph));
        Setting hits = shelf("Hits", HitEffect.class, () -> v.hit, e -> v.hit = e, hit);
        Setting kills = shelf("Kills", KillEffect.class, () -> v.kill, e -> v.kill = e, kill);
        Setting jumps = shelf("Jumps", Visuals.JumpStyle.class, () -> v.jump, e -> v.jump = e, jump);
        Setting trails = shelf("Trail", Visuals.Trail.class, () -> v.trail, e -> v.trail = e, trail);
        Setting airs = shelf("Air", Visuals.Ambience.class, () -> v.ambience, e -> v.ambience = e, air);
        return List.of(
                new Tab("Hits", Show.HIT, null, List.of(hits), foot),
                new Tab("Kills", Show.KILL, null, List.of(kills), List.of(scope, common, color)),
                new Tab("Jumps", Show.JUMP, null, List.of(jumps), foot),
                new Tab("Trail", Show.TRAIL, null, List.of(trails), foot),
                new Tab("Air", Show.AIR, null, List.of(airs), foot));
    }

    private static int glow(Visuals v, Enum<?> item) {
        return v.rainbow ? Colors.rainbow(item.ordinal() * 700L) : v.effectColor;
    }

    /**
     * A tile's picture of something that moves. It stands still at a typical moment until it is under the mouse or
     * chosen and all pictures of its movement are painted.
     */
    private static Identifier moment(Object item, double length, double typical, double moving, int color, int w, int h,
                                     Painter painter) {
        if (moving >= 0) {
            double loop = Math.min(length, LOOP);
            int at = Math.min(FRAMES - 1, (int) (moving % loop / loop * FRAMES));
            Identifier now = null;
            boolean ready = true;
            for (int i = 0; i < FRAMES; i++) {
                // The very end of most effects is empty.
                double seconds = (i + 0.5) / FRAMES * length * 0.93;
                Identifier id = Pictures.get(new Moment(item, i, color, w, h), w, h, true,
                        () -> painter.paint(seconds, w, h));
                ready &= id != null;
                now = i == at ? id : now;
            }
            if (ready) {
                return now;
            }
        }
        return Pictures.get(new Moment(item, -1, color, w, h), w, h, true, () -> painter.paint(typical * length, w, h));
    }

    private static List<Setting> styles(Pvp p) {
        List<Chip> counted = new ArrayList<>();
        for (Supply supply : Supply.values()) {
            counted.add(Chip.toggle(supply.title, () -> p.supplies.contains(supply), b -> p.count(supply, b)));
        }
        return List.of(new Heading("How do you fight?"), MenuStyles.fights(),
                new Heading("Counted on the screen"), new Chips("", counted),
                new Note("A style only changes what you see. Adjust anything afterwards, or set a key to switch styles in "
                        + "the list of keys."));
    }

    private static boolean removed(Clutter what) {
        return VistaClient.settings().tools.removed(what);
    }

    private static void remove(Clutter what, boolean gone) {
        VistaClient.settings().tools.remove(what, gone);
    }

    private static List<Setting> cleaner(Tools t) {
        List<Chip> chips = new ArrayList<>();
        chips.add(Chip.toggle("Everything", t::allRemoved, t::removeAll));
        for (Clutter what : Clutter.values()) {
            chips.add(Chip.toggle(what.title, () -> t.removed(what), b -> t.remove(what, b)));
        }
        List<Chip> sets = new ArrayList<>();
        for (ParticleSet set : ParticleSet.values()) {
            sets.add(new Chip(set.title, () -> set.on(VistaClient.settings()), () -> set.apply(VistaClient.settings())));
        }
        return List.of(new Chips("Preset", sets), new Chips(MenuTools.REMOVED, chips),
                new Note("Tap what you never want to see. It stays gone in every PvP style. Halation's own hit and kill effects "
                        + "are under Effects."),
                new Note("For fewer instead of none, see Tools, Particles."));
    }

    private static List<Setting> pvp(Pvp p, Feel f) {
        return List.of(
                new Heading("Clear view"),
                new Slider("Low fire", 0, 0.6, 0.03, () -> p.lowFire, d -> p.lowFire = d, d -> percent(d / 0.6)),
                new Slider("Low shield", 0, 0.5, 0.025, () -> p.lowShield, d -> p.lowShield = d, d -> percent(d / 0.5)),
                new Slider("Hurt shake", 0, 1, 0.05, () -> p.hurtShake, d -> p.hurtShake = d, MenuPages::percent),
                new Slider("Explosion clouds", 0, 100, 5, () -> p.explosionPercent, d -> p.explosionPercent = (int) d,
                        d -> percent(d / 100)),
                new Toggle("Remove explosions", () -> removed(Clutter.EXPLOSIONS), b -> remove(Clutter.EXPLOSIONS, b)),
                new Toggle("Red edge at low health", () -> p.lowHealth, b -> p.lowHealth = b),
                new Heading("Totems"),
                new Slider("Totem in hand", 0.3, 1, 0.05, () -> p.heldTotem, d -> p.heldTotem = d, MenuPages::percent),
                new Slider("Totem pop size", 0.1, 1, 0.05, () -> p.popSize, d -> p.popSize = d, MenuPages::percent),
                new Slider("Totem pop sparks", 0, 100, 5, () -> p.popParticles, d -> p.popParticles = (int) d,
                        d -> percent(d / 100)),
                new Toggle("Sparks in my colour", () -> p.popTinted, b -> p.popTinted = b),
                new Toggle("Light ring on a pop", () -> p.popRing, b -> p.popRing = b),
                new Heading("Big moments"),
                new Toggle("Push on a mace smash", () -> f.smash, b -> f.smash = b),
                new Toggle("Push on a totem pop", () -> f.pop, b -> f.pop = b),
                new Slider("How strong", 0.1, 1, 0.05, () -> f.impact, d -> f.impact = d, MenuPages::percent),
                new Note("The view gets a short push and the edges light up in your colour."),
                new Heading("Hits and crystals"),
                new Toggle("My own hit colour", () -> p.hitTint, b -> p.hitTint = b),
                new Swatches("Hit colour", () -> p.hitColor, i -> {
                    p.hitColor = i;
                    p.hitTint = true;
                }),
                new Slider("End crystal size", 0.3, 1, 0.05, () -> p.crystalSize, d -> p.crystalSize = d,
                        MenuPages::percent),
                new Toggle("Crystals stand still", () -> p.crystalStill, b -> p.crystalStill = b));
    }

    private static List<Tab> tools(Tools t, Feel f) {
        List<Setting> sight = List.of(
                new Heading("Light"),
                new Toggle("Fullbright", () -> t.fullbright, b -> t.fullbright = b),
                new Slider("Brightness", 0.1, 1, 0.05, () -> t.brightness, d -> {
                    t.brightness = d;
                    t.fullbright = true;
                }, MenuPages::percent),
                new Heading("Look around"),
                new Toggle("Free look", () -> t.freeLook, b -> t.freeLook = b),
                new Chips("How the key works", List.of(
                        new Chip("Hold", () -> !t.freeLookToggle, () -> t.freeLookToggle = false),
                        new Chip("Press once", () -> t.freeLookToggle, () -> t.freeLookToggle = true))),
                new Note("Look around while you keep facing the same way, with " + ToolKit.key("freelook") + "."),
                new Note("It switches itself off on servers whose rules forbid it: Hypixel, The Hive and MCC Island."));
        List<Setting> particles = new ArrayList<>();
        particles.add(new Toggle("Crits in my colour", () -> t.tintCrits, b -> t.tintCrits = b));
        for (Tools.Kind kind : Tools.Kind.values()) {
            Clutter what = Clutter.of(kind);
            particles.add(new Slider(what.title, 0, 500, 10, () -> t.particles(kind), d -> {
                t.particles(kind, (int) d);
                t.remove(what, false);
            }, d -> t.removed(what) ? "Removed" : percent(d / 100)));
        }
        particles.add(new Note("To remove particles completely, see PvP, Particles."));
        List<Setting> boxes = List.of(
                new Chips("Show around", List.of(box(t, "Nothing", Tools.Boxes.NONE), box(t, "Players", Tools.Boxes.PLAYERS),
                        box(t, "Living things", Tools.Boxes.LIVING), box(t, "Everything", Tools.Boxes.EVERYTHING))),
                new Swatches("Box colour", () -> t.boxColor, i -> t.boxColor = i),
                new Swatches("Aimed at", () -> t.boxAimColor, i -> t.boxAimColor = i),
                new Slider("Line width", 1, 6, 0.5, () -> t.boxWidth, d -> t.boxWidth = d, MenuPages::decimal));
        List<Setting> fight = List.of(
                new Heading("When you hit"),
                Chips.of("Sound", Tools.HitSound.class, () -> t.hitSound, x -> {
                    t.hitSound = x;
                    play(t);
                }),
                new Slider("Volume", 0, 1, 0.05, () -> t.hitVolume, d -> t.hitVolume = d, MenuPages::percent),
                new Heading("Hand"),
                new Toggle("Sword block", () -> t.swordBlock, b -> t.swordBlock = b),
                new Toggle("Swing while using", () -> t.swingWhileUsing, b -> t.swingWhileUsing = b),
                new Toggle("Steady hand", () -> t.steadyHand, b -> t.steadyHand = b),
                Chips.of("Swing style", SwingStyle.class, () -> f.swing, x -> f.swing = x),
                new Slider("Swing speed", 0.5, 2, 0.05, () -> t.swingSpeed, d -> t.swingSpeed = d, d -> decimal(d) + "x"),
                new Heading("Moving"),
                Chips.of("Sprint", Tools.Sprint.class, () -> t.sprint, x -> t.sprint = x),
                new Toggle("Sneak stays on", () -> t.sneakToggle, b -> t.sneakToggle = b));
        List<Setting> screen = List.of(
                new Heading("Warnings"),
                new Toggle("TNT timer", () -> t.tntTimer, b -> t.tntTimer = b),
                new Slider("Low armour warning", 0, 50, 5, () -> t.armorWarning, d -> t.armorWarning = (int) d,
                        d -> d == 0 ? "Off" : percent(d / 100)),
                new Heading("On the screen"),
                new Slider("Pumpkin frame", 0, 1, 0.05, () -> t.pumpkin, d -> t.pumpkin = d, MenuPages::percent),
                new Toggle("Gliding hotbar", () -> f.hotbar, b -> f.hotbar = b),
                new Toggle("Sliding chat", () -> f.chat, b -> f.chat = b),
                new Toggle("Scoreboard", () -> t.scoreboard, b -> t.scoreboard = b),
                new Toggle("Boss bars", () -> t.bossBars, b -> t.bossBars = b),
                new Toggle("My own name", () -> t.ownName, b -> t.ownName = b));
        return List.of(helper("Sight", "Fullbright", sight), helper("Particles", "Crits", particles),
                helper("Boxes", "Show around", boxes), helper("Fight", "Sound", fight),
                helper("Screen", "Scoreboard", screen), keys());
    }

    private static Tab keys() {
        List<Setting> body = new ArrayList<>(MenuKey.all());
        body.add(new Chips("", List.of(new Chip("Back to the usual keys", () -> false, MenuKey::reset))));
        body.add(new Note("Click a key and press the new one. Escape keeps the old one, Backspace takes it away."));
        body.add(new Note("The same keys are in the game's controls."));
        return new Tab("Keys", Show.SCREEN, new MenuKeyboard(), body, List.of());
    }

    private static Tab helper(String name, String first, List<Setting> body) {
        return new Tab(name, Show.SCREEN, new MenuTools(first), body, List.of());
    }

    private static Chip box(Tools t, String name, Tools.Boxes boxes) {
        return new Chip(name, () -> t.boxes == boxes, () -> t.boxes = boxes);
    }

    /** Lets you hear the chosen hit sound. */
    private static void play(Tools t) {
        if (t.hitSound.sound != null) {
            SoundEvent sound = SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace(t.hitSound.sound));
            Minecraft.getInstance().getSoundManager()
                    .play(SimpleSoundInstance.forUI(sound, (float) t.hitSound.pitch, (float) t.hitVolume));
        }
    }

    private static List<Setting> hud(VistaSettings s) {
        List<Setting> all = new ArrayList<>();
        all.add(new Toggle("Show HUD", () -> s.hudVisible, b -> s.hudVisible = b));
        all.add(new Heading("Parts"));
        for (HudElement e : s.elements) {
            if (e.id.equals("lyrics")) {
                // They have a page of their own.
                continue;
            }
            all.add(new Toggle(e.title, () -> e.enabled, b -> e.enabled = b));
            if (e.id.equals("compass")) {
                all.add(new Toggle("Time and battery beside it", s::phoneBar, s::phoneBar));
            }
        }
        all.add(new Heading("Colours"));
        all.add(new Swatches("Accent", () -> s.theme.accent, i -> s.theme.accent = i));
        all.add(new Swatches("Text", () -> s.theme.text, i -> s.theme.text = i));
        all.add(new Setting.When(() -> s.menuColor == MenuColor.THEME,
                new Swatches("Background", () -> s.theme.panel, i -> s.theme.panel = i)));
        all.add(new Slider("Background strength", 0, 1, 0.05, () -> (s.theme.panel >>> 24) / 255.0,
                d -> s.theme.panel = (int) Math.round(d * 255) << 24 | s.theme.panel & 0xFFFFFF, MenuPages::percent));
        return all;
    }

    private static List<Setting> lyrics(VistaSettings s) {
        List<Chip> places = new ArrayList<>();
        for (LyricStage.Place place : LyricStage.Place.values()) {
            places.add(Chip.toggle(place.title, () -> s.lyricPlaces().contains(place), b -> s.lyrics(place, b)));
        }
        return List.of(
                new Toggle("Under the compass", s::lyricBar, s::lyricBar),
                new Chips("In the world", places),
                new Slider("Size in the world", 0.5, 1.6, 0.05, s::lyricSize, s::lyricSize, MenuPages::percent),
                new Slider("Words earlier or later", -3, 3, 0.1, s::lyricsLate, s::lyricsLate,
                        d -> String.format(Locale.ROOT, "%+.1f s", d)),
                new Note("Every word takes your HUD's accent colour when it is sung. In the world only you see them."),
                new Note("Lyrics come from the free site LRCLIB. While they are on, the title and artist of your song are sent "
                        + "there. Not every song is known."));
    }

    private static List<Setting> crosshair(Crosshair c) {
        return List.of(
                new Toggle("Own crosshair", () -> c.enabled, b -> c.enabled = b),
                Chips.of("Shape", Crosshair.Style.class, () -> c.style, x -> c.style = x),
                new Slider("Length", 1, 20, 1, () -> c.length, d -> c.length = (int) d, MenuPages::whole),
                new Slider("Gap", 0, 20, 1, () -> c.gap, d -> c.gap = (int) d, MenuPages::whole),
                new Toggle("Dark edge", () -> c.outline, b -> c.outline = b),
                new Swatches("Colour", () -> c.color, i -> c.color = i));
    }

    private static List<Setting> view(VistaSettings s, Visuals v) {
        BlockOutline o = s.outline;
        HandView h = s.hand;
        double reach = HandView.MAX_OFFSET;
        Runnable on = () -> h.enabled = true;
        Gloss g = s.gloss;
        Feel f = s.feel;
        Runnable fine = () -> g.enabled = true;
        return List.of(
                new Heading("High quality"),
                new Toggle("High quality mode", () -> g.enabled, b -> g.enabled = b),
                gloss("Glassy ground", () -> g.ground, d -> g.ground = d, fine),
                gloss("Reflections", () -> g.reflections, d -> g.reflections = d, fine),
                gloss("Shine", () -> g.shine, d -> g.shine = d, fine),
                gloss("Sun shadows", () -> g.shadows, d -> g.shadows = d, fine),
                new Toggle("Soft glow", () -> g.glow, b -> g.glow = b),
                new Note("Needs a good graphics card. It rests while an Iris shader pack is on, which has its own reflections."),
                new Heading("Camera"),
                new Slider("Zoom", 1.5, 10, 0.5, () -> s.zoomStrength, d -> s.zoomStrength = d, d -> decimal(d) + "x"),
                new Slider("Stretch", 1, 2, 0.05, () -> v.stretch, d -> v.stretch = d, d -> decimal(d) + "x"),
                new Slider("Motion blur", 0, 1, 0.05, () -> f.blur, d -> f.blur = d, d -> d == 0 ? "Off" : percent(d)),
                new Heading("Dropped items"),
                new Toggle("Items lie on the ground", () -> f.items, b -> f.items = b),
                new Heading("Block outline"),
                new Toggle("Own outline", () -> o.enabled, b -> o.enabled = b),
                new Slider("Outline width", 1, 10, 0.5, () -> o.width, d -> o.width = d, MenuPages::decimal),
                new Swatches("Outline colour", () -> o.color, i -> o.color = i),
                new Heading("Hands"),
                new Toggle("Own hand position", () -> h.enabled, b -> h.enabled = b),
                hand("Hand size", 0.3, 1.5, () -> h.scale, d -> h.scale = d, on),
                hand("Hand outward", -reach, reach, () -> h.x, d -> h.x = d, on),
                hand("Hand height", -reach, reach, () -> h.y, d -> h.y = d, on),
                hand("Hand closer", -reach, reach, () -> h.z, d -> h.z = d, on),
                new Toggle("Glass hands", () -> f.glassHands, b -> f.glassHands = b),
                new Slider("How clear", 0.1, 0.95, 0.05, () -> 1 - f.glass, d -> {
                    f.glass = 1 - d;
                    f.glassHands = true;
                }, MenuPages::percent));
    }

    /** Like the hand's, these turn their mode on. */
    private static Slider gloss(String name, DoubleSupplier get, DoubleConsumer set, Runnable on) {
        return new Slider(name, 0, 1, 0.05, get, d -> {
            set.accept(d);
            on.run();
        }, MenuPages::percent);
    }

    /** Moving one of these also turns the hand settings on, otherwise nothing would seem to happen. */
    private static Slider hand(String name, double min, double max, DoubleSupplier get,
                               DoubleConsumer set, Runnable on) {
        return new Slider(name, min, max, 0.05, get, d -> {
            set.accept(d);
            on.run();
        }, min < 0 ? MenuPages::decimal : MenuPages::percent);
    }

    private static Tab speed(Performance p) {
        return new Tab("", Show.FRONT, null, List.of(
                new Slider("FPS in the background", 0, 60, 5, () -> p.unfocusedFps, d -> p.unfocusedFps = (int) d,
                        d -> d == 0 ? "No limit" : whole(d)),
                new Slider("Particles", 0, 100, 5, () -> p.particlePercent, d -> p.particlePercent = (int) d,
                        d -> percent(d / 100))), List.of());
    }

    static String percent(double part) {
        return Math.round(part * 100) + "%";
    }

    private static String whole(double value) {
        return String.valueOf(Math.round(value));
    }

    private static String decimal(double value) {
        return String.format(Locale.ROOT, "%.2f", value).replaceAll("0$", "");
    }
}
