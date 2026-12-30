package com.vinixy.vista.fabric;

import com.vinixy.vista.core.Feel;
import com.vinixy.vista.core.HitEffect;
import com.vinixy.vista.core.HudElement;
import com.vinixy.vista.core.KillEffect;
import com.vinixy.vista.core.Knife;
import com.vinixy.vista.core.LyricStage;
import com.vinixy.vista.core.Preset;
import com.vinixy.vista.core.Pvp;
import com.vinixy.vista.core.Share;
import com.vinixy.vista.core.SkyPreset;
import com.vinixy.vista.core.Tools;
import com.vinixy.vista.core.VistaSettings;
import com.vinixy.vista.core.Visuals;
import com.vinixy.vista.core.Weapons;
import com.vinixy.vista.fabric.MenuPages.Page;
import com.vinixy.vista.fabric.MenuPages.Tab;
import com.vinixy.vista.fabric.MenuStage.Show;
import com.vinixy.vista.fabric.Setting.Heading;
import com.vinixy.vista.fabric.Setting.Note;
import com.vinixy.vista.fabric.Setting.Slider;
import com.vinixy.vista.fabric.Setting.Toggle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;

/**
 * The same settings as on the pages of the first menu, sorted by what they do: every feature has a name, mostly a switch
 * or a value, and the settings that belong to it.
 */
final class MenuFeatures {
    /** on, flips and value are null when there is no such thing. action is for features that only do something. */
    record Feature(MenuIcon icon, String name, BooleanSupplier on, Consumer<Boolean> set, Supplier<String> value,
                   List<Setting> settings, Show show, MenuPreview preview, Runnable action) {
        void flip() {
            set.accept(!on.getAsBoolean());
        }

        Feature with(Supplier<String> words, MenuPreview other) {
            return new Feature(icon, name, on, set, words, settings, show, other, action);
        }

        /** Whether it counts as switched on in the lists. */
        boolean lit() {
            return on != null && on.getAsBoolean();
        }

        /** What was found: nothing for the feature itself, the name of one of its items, or null if it is not here. */
        String find(String words) {
            if (holds(name, words) || value != null && holds(value.get(), words)
                    || settings.stream().anyMatch(s -> !(s instanceof Note) && holds(s.name, words))) {
                return "";
            }
            return settings.stream().flatMap(s -> s.items().stream()).filter(i -> begins(i, words)).findFirst().orElse(null);
        }

        private static boolean holds(String text, String words) {
            return text.toLowerCase(Locale.ROOT).contains(words);
        }

        /** Items are many, so only the beginning of one of their words counts. */
        private static boolean begins(String text, String words) {
            return (" " + text.toLowerCase(Locale.ROOT)).contains(" " + words);
        }
    }

    record Group(MenuIcon icon, String name, List<Feature> features) {
    }

    /** Where the lyrics were. */
    private record Words(boolean bar, Set<LyricStage.Place> places) {
    }

    /** What a switched-off feature was set to, by its name, so that switching it on again brings that back. */
    private static final Map<String, Object> LAST = new HashMap<>();

    private final Map<String, Tab> tabs = new HashMap<>();
    private final Set<Setting> used = Collections.newSetFromMap(new IdentityHashMap<>());
    final List<Group> groups;

    MenuFeatures() {
        for (Page page : MenuPages.all()) {
            for (Tab tab : page.tabs()) {
                tabs.put(tab.name().isEmpty() ? page.name() : page.name() + "/" + tab.name(), tab);
            }
        }
        VistaSettings s = VistaClient.settings();
        groups = List.of(new Group(MenuIcon.THEMES, "World", world(s)),
                new Group(MenuIcon.WEAR, "Wear", wear(s.visuals)),
                new Group(MenuIcon.EFFECTS, "Effects", effects(s)),
                new Group(MenuIcon.PVP, "Fight", fight(s)),
                new Group(MenuIcon.HUD, "Screen", screen(s)),
                new Group(MenuIcon.WEAPONS, "Weapons", weapons(s.weapons)),
                new Group(MenuIcon.SPEED, "Speed", speed()));
    }

    /** Settings of the first menu that no feature has. There should not be any. */
    List<String> missing() {
        List<String> all = new ArrayList<>();
        tabs.forEach((name, tab) -> {
            for (Setting s : both(tab)) {
                if (!(s instanceof Heading) && !(s instanceof Note) && !used.contains(s)) {
                    all.add(name + ": " + s.name);
                }
            }
        });
        return all;
    }

    // Finding settings

    private static List<Setting> both(Tab tab) {
        List<Setting> all = new ArrayList<>(tab.body());
        all.addAll(tab.foot());
        return all;
    }

    /** Settings by how their names begin. */
    private List<Setting> take(String tab, String... names) {
        List<Setting> all = new ArrayList<>();
        for (String name : names) {
            Setting found = both(tabs.get(tab)).stream().filter(s -> s.name.startsWith(name)).findFirst()
                    .orElseThrow(() -> new IllegalStateException("no " + name + " in " + tab));
            used.add(found);
            all.add(found);
        }
        return all;
    }

    /** Everything on a page, without notes that say where to look in the first menu. */
    private List<Setting> whole(String tab) {
        List<Setting> all = both(tabs.get(tab));
        used.addAll(all);
        all.removeIf(s -> s instanceof Note && s.name.contains(", see "));
        return all;
    }

    private static List<Setting> join(List<Setting> a, List<Setting> b) {
        List<Setting> all = new ArrayList<>(a);
        all.addAll(b);
        return all;
    }

    // Kinds of features

    /** With a switch that is a setting of the first menu, and what belongs to it. */
    private Feature toggle(MenuIcon icon, String name, String tab, String toggle, String... more) {
        Toggle t = (Toggle) take(tab, toggle).getFirst();
        return new Feature(icon, name, t.get, t.set, null, take(tab, more), null, tabs.get(tab).preview(), null);
    }

    private Feature same(MenuIcon icon, String tab, String name, String... more) {
        return toggle(icon, name, tab, name, more);
    }

    /** A slider with a switch that jumps to a value and back to the one from before. */
    private Feature slider(MenuIcon icon, String name, String tab, String slider, double off, double usual, String... more) {
        List<Setting> settings = join(take(tab, slider), take(tab, more));
        Slider s = (Slider) settings.getFirst();
        return new Feature(icon, name, () -> s.get.getAsDouble() != off, on -> {
            if (!on) {
                LAST.put(name, s.get.getAsDouble());
            }
            s.set.accept(on ? (double) LAST.getOrDefault(name, usual) : off);
        }, null, settings, null, tabs.get(tab).preview(), null);
    }

    private Feature value(MenuIcon icon, String name, Supplier<String> value, List<Setting> settings, Show show,
                          MenuPreview preview) {
        return new Feature(icon, name, null, null, value, settings, show, preview, null);
    }

    /** One of several items, of which the first means nothing. */
    private <E extends Enum<E>> Feature item(MenuIcon icon, String name, Class<E> type, Supplier<E> get, Consumer<E> set,
                                             Show show, List<Setting> settings) {
        E[] all = type.getEnumConstants();
        return new Feature(icon, name, () -> get.get() != all[0], on -> {
            if (!on) {
                LAST.put(name, get.get());
            }
            set.accept(on ? type.cast(LAST.getOrDefault(name, all[1])) : all[0]);
        }, () -> Setting.label(get.get()), settings, show, null, null);
    }

    private static Feature action(MenuIcon icon, String name, Runnable run) {
        return new Feature(icon, name, null, null, null, List.of(), null, null, run);
    }

    // Groups

    private List<Feature> world(VistaSettings s) {
        Visuals v = s.visuals;
        return List.of(
                value(MenuIcon.THEMES, "Theme", () -> Setting.label(v.theme), take("Themes/Themes", "Theme", "A theme also"),
                        Show.FRONT, null),
                value(MenuIcon.SKY, "Sky", () -> v.sky == SkyPreset.CUSTOM ? "My colours" : Setting.label(v.sky), whole("Sky/Skies"),
                        null, null),
                value(MenuIcon.CLOCK, "Time of day", () -> Setting.label(s.feel.daytime),
                        take("Sky/Weather", "Time of day", "My own hour"), null, null),
                value(MenuIcon.SNOW, "Weather", () -> Setting.label(s.feel.weather), take("Sky/Weather", "Weather"), null, null),
                value(MenuIcon.PRESETS, "Presets", () -> {
                    Preset preset = s.preset();
                    return preset == null ? "My own" : preset.title;
                }, whole("Themes/Presets"), Show.FRONT, null),
                value(MenuIcon.COLOUR, "Client look", () -> s.brand.title, take("Themes/Themes", "Look"), null, null),
                toggle(MenuIcon.CRYSTAL, "High quality", "View", "High quality mode", "Glassy ground", "Reflections", "Shine",
                        "Sun shadows", "Soft glow", "Needs a good graphics card"),
                same(MenuIcon.SUN, "Tools/Sight", "Fullbright", "Brightness"),
                same(MenuIcon.VIEW, "Tools/Sight", "Free look", "How the key works",
                        "Look around while", "It switches itself off"),
                value(MenuIcon.SEARCH, "Zoom", () -> number(s.zoomStrength) + "x", take("View", "Zoom", "Stretch"), null,
                        tabs.get("View").preview()),
                slider(MenuIcon.RUN, "Motion blur", "View", "Motion blur", 0, 0.5),
                toggle(MenuIcon.DROP, "Lying items", "View", "Items lie on the ground"),
                toggle(MenuIcon.CUBE, "Block outline", "View", "Own outline", "Outline width", "Outline colour"),
                value(MenuIcon.MENU, "Menu", () -> s.menu.title, whole("Themes/Menu"), null, null),
                value(MenuIcon.KEYS, "Keys", () -> "", whole("Tools/Keys"), null, tabs.get("Tools/Keys").preview()),
                value(MenuIcon.GET, "Updates", Updates::brief, whole("Themes/Updates"), null, null));
    }

    private static String number(double value) {
        return value == Math.rint(value) ? String.valueOf((int) value) : String.valueOf(value);
    }

    private List<Feature> wear(Visuals v) {
        List<Feature> all = new ArrayList<>(List.of(
                item(MenuIcon.CROWN, "Head", Visuals.HeadCosmetic.class, () -> v.head, e -> v.head = e, Show.FRONT,
                        take("Wear/Head", "Head")),
                item(MenuIcon.WINGS, "Wings", Visuals.BackCosmetic.class, () -> v.back, e -> v.back = e, Show.BACK,
                        take("Wear/Wings", "Wings")),
                item(MenuIcon.CAPE, "Cape", Visuals.Cape.class, () -> v.cape, e -> v.cape = e, Show.BACK,
                        whole("Wear/Cape").stream().filter(x -> !(x instanceof Setting.Swatches)).toList()),
                item(MenuIcon.TAIL, "Tail", Visuals.Tail.class, () -> v.tail, e -> v.tail = e, Show.TAIL,
                        take("Wear/Tail", "Tail")),
                item(MenuIcon.WEAR, "Suit", Visuals.Suit.class, () -> v.suit, e -> v.suit = e, Show.FRONT,
                        take("Wear/Suit", "Suit")),
                item(MenuIcon.GHOST, "Companion", Visuals.Companion.class, () -> v.companion, e -> v.companion = e, Show.FRONT,
                        take("Wear/Companion", "Companion")),
                item(MenuIcon.NECK, "Neck", Visuals.Neck.class, () -> v.neck, e -> v.neck = e, Show.FRONT,
                        take("Wear/Neck", "Neck")),
                item(MenuIcon.FEET, "Feet", Visuals.Feet.class, () -> v.feet, e -> v.feet = e, Show.FRONT,
                        take("Wear/Feet", "Feet")),
                item(MenuIcon.AURA, "Aura", Visuals.Aura.class, () -> v.aura, e -> v.aura = e, Show.FRONT,
                        take("Wear/Aura", "Aura"))));
        List<Setting> foot = tabs.get("Wear/Head").foot();
        used.addAll(foot);
        all.add(value(MenuIcon.COLOUR, "Colours", () -> v.rainbow ? "Rainbow" : v.ownColors ? "Original" : "My own", foot,
                Show.FRONT, null));
        Share share = VistaClient.settings().share;
        all.add(value(MenuIcon.WEAR, "Friends", share::title, whole("Wear/Friends"), Show.FRONT, null));
        all.add(value(MenuIcon.PLUS, "Halation Plus", () -> Plus.member() ? "On" : "Locked", whole("Wear/Plus"), Show.PLUS, null));
        all.add(action(MenuIcon.NONE, "Take all off", MenuPages::undress));
        return all;
    }

    private List<Feature> effects(VistaSettings s) {
        Visuals v = s.visuals;
        Tools t = s.tools;
        List<Setting> foot = tabs.get("Effects/Hits").foot();
        used.addAll(foot);
        List<Setting> amounts = whole("Tools/Particles").stream().filter(x -> !(x instanceof Toggle)).toList();
        return List.of(
                item(MenuIcon.HIT, "Hits", HitEffect.class, () -> v.hit, e -> v.hit = e, Show.HIT,
                        take("Effects/Hits", "Hits")),
                item(MenuIcon.KILL, "Kills", KillEffect.class, () -> v.kill, e -> v.kill = e, Show.KILL,
                        take("Effects/Kills", "Kills", "Whose falls")),
                item(MenuIcon.JUMP, "Jumps", Visuals.JumpStyle.class, () -> v.jump, e -> v.jump = e, Show.JUMP,
                        take("Effects/Jumps", "Jumps")),
                item(MenuIcon.TRAIL, "Trail", Visuals.Trail.class, () -> v.trail, e -> v.trail = e, Show.TRAIL,
                        take("Effects/Trail", "Trail")),
                item(MenuIcon.SNOW, "Air", Visuals.Ambience.class, () -> v.ambience, e -> v.ambience = e, Show.AIR,
                        take("Effects/Air", "Air")),
                value(MenuIcon.COLOUR, "Colour", () -> v.rainbow ? "Rainbow" : "My own", foot, null, null),
                item(MenuIcon.SOUND, "Hit sound", Tools.HitSound.class, () -> t.hitSound, e -> t.hitSound = e, null,
                        take("Tools/Fight", "Sound", "Volume")),
                same(MenuIcon.EFFECTS, "Tools/Particles", "Crits in my colour"),
                value(MenuIcon.SLIDERS, "Particles", () -> "", amounts, null, tabs.get("Tools/Particles").preview()),
                value(MenuIcon.CLOSE, "Remove particles", () -> t.allRemoved() ? "All" : "", whole("PvP/Particles"), null,
                        tabs.get("PvP/Particles").preview()));
    }

    private List<Feature> fight(VistaSettings s) {
        Pvp p = s.pvp;
        Tools t = s.tools;
        List<Setting> totem = take("PvP/View", "Totem in hand", "Totem pop size", "Totem pop sparks", "Sparks in my colour",
                "Light ring on a pop");
        Feature small = new Feature(MenuIcon.TOTEM, "Small totem", () -> p.popSize < 1 || p.heldTotem < 1, on -> {
            if (!on) {
                LAST.put("Small totem", new double[] {p.popSize, p.heldTotem});
            }
            double[] sizes = on ? (double[]) LAST.getOrDefault("Small totem", new double[] {0.4, 0.6}) : new double[] {1, 1};
            p.popSize = sizes[0];
            p.heldTotem = sizes[1];
        }, null, totem, null, tabs.get("PvP/View").preview(), null);
        Feel f = s.feel;
        Feature moments = new Feature(MenuIcon.MACE, "Big moments", () -> f.smash || f.pop, on -> {
            if (!on) {
                LAST.put("Big moments", new boolean[] {f.smash, f.pop});
            }
            boolean[] last = (boolean[]) LAST.getOrDefault("Big moments", new boolean[] {true, true});
            f.smash = on && last[0];
            f.pop = on && last[1];
        }, null, take("PvP/View", "Push on a mace smash", "Push on a totem pop", "How strong"), null, tabs.get("PvP/View").preview(), null);
        return List.of(
                value(MenuIcon.PVP, "PvP style", () -> p.style().title, whole("PvP/Styles"), null, tabs.get("PvP/Styles").preview()),
                slider(MenuIcon.FIRE, "Low fire", "PvP/View", "Low fire", 0, 0.36),
                slider(MenuIcon.SHIELD, "Low shield", "PvP/View", "Low shield", 0, 0.25),
                small,
                slider(MenuIcon.SHAKE, "Hurt shake", "PvP/View", "Hurt shake", 0, 1),
                slider(MenuIcon.BOOM, "Explosions", "PvP/View", "Explosion clouds", 0, 100, "Remove explosions"),
                moments,
                toggle(MenuIcon.HEART, "Low health edge", "PvP/View", "Red edge"),
                toggle(MenuIcon.DROP, "Hit colour", "PvP/View", "My own hit colour", "Hit colour"),
                toggle(MenuIcon.CRYSTAL, "Still crystals", "PvP/View", "Crystals stand still", "End crystal size"),
                item(MenuIcon.CUBE, "Hitboxes", Tools.Boxes.class, () -> t.boxes, b -> t.boxes = b, null, whole("Tools/Boxes")),
                same(MenuIcon.WEAPONS, "Tools/Fight", "Sword block"),
                same(MenuIcon.HAND, "Tools/Fight", "Swing while using", "Swing speed"),
                value(MenuIcon.HAND, "Swing style", () -> Setting.label(s.feel.swing), take("Tools/Fight", "Swing style"), null, null),
                toggle(MenuIcon.CRYSTAL, "Glass hands", "View", "Glass hands", "How clear"),
                same(MenuIcon.HAND, "Tools/Fight", "Steady hand"),
                toggle(MenuIcon.HAND, "Hand position", "View", "Own hand position", "Hand size", "Hand outward", "Hand height",
                        "Hand closer"),
                item(MenuIcon.RUN, "Sprint", Tools.Sprint.class, () -> t.sprint, e -> t.sprint = e, null,
                        take("Tools/Fight", "Sprint")),
                same(MenuIcon.RUN, "Tools/Fight", "Sneak stays on"),
                same(MenuIcon.CLOCK, "Tools/Screen", "TNT timer"),
                slider(MenuIcon.WARN, "Low armour", "Tools/Screen", "Low armour warning", 0, 15),
                value(MenuIcon.PACK, "Texture packs", () -> MenuPacks.mode().title, whole("PvP/Packs"), null,
                        tabs.get("PvP/Packs").preview()));
    }

    private List<Feature> screen(VistaSettings s) {
        List<Feature> all = new ArrayList<>();
        all.add(toggle(MenuIcon.HUD, "Show HUD", "HUD/Parts", "Show HUD"));
        all.add(action(MenuIcon.MOVE, "Move HUD", () -> {
            Minecraft minecraft = Minecraft.getInstance();
            minecraft.gui.setScreen(new HudEditorScreen(minecraft.gui.screen()));
        }));
        all.add(toggle(MenuIcon.CROSSHAIR, "Crosshair", "Crosshair", "Own crosshair", "Shape", "Length", "Gap", "Dark edge",
                "Colour"));
        List<Setting> words = whole("HUD/Lyrics").stream().filter(x -> !(x instanceof Toggle)).toList();
        for (HudElement e : s.elements) {
            if (e.id.equals("lyrics")) {
                List<Setting> where = join(whole("HUD/Lyrics").stream().filter(Toggle.class::isInstance).toList(), words);
                all.add(new Feature(MenuIcon.WORDS, "Lyrics", () -> s.lyricBar() || !s.lyricPlaces().isEmpty(), on -> {
                    if (!on) {
                        LAST.put("Lyrics", new Words(s.lyricBar(), Set.copyOf(s.lyricPlaces())));
                    }
                    Words last = (Words) LAST.getOrDefault("Lyrics", new Words(true, Set.of()));
                    s.lyricBar(on && last.bar);
                    for (LyricStage.Place place : LyricStage.Place.values()) {
                        s.lyrics(place, on && last.places.contains(place));
                    }
                }, null, where, null, tabs.get("HUD/Lyrics").preview(), null));
            } else {
                String[] more = e.id.equals("compass") ? new String[] {"Time and battery"} : new String[0];
                all.add(toggle(icon(e), brief(e), "HUD/Parts", e.title, more));
            }
        }
        all.add(value(MenuIcon.COLOUR, "HUD colours", () -> "", take("HUD/Parts", "Accent", "Text", "Background",
                "Background strength"), null, tabs.get("HUD/Parts").preview()));
        all.add(slider(MenuIcon.PUMPKIN, "Pumpkin frame", "Tools/Screen", "Pumpkin frame", 0, 1));
        all.add(same(MenuIcon.BAR, "Tools/Screen", "Gliding hotbar"));
        all.add(same(MenuIcon.WORDS, "Tools/Screen", "Sliding chat"));
        all.add(same(MenuIcon.LIST, "Tools/Screen", "Scoreboard"));
        all.add(same(MenuIcon.BAR, "Tools/Screen", "Boss bars"));
        all.add(same(MenuIcon.NAME, "Tools/Screen", "My own name"));
        return all;
    }

    /** Names that fit into one short row. */
    private static String brief(HudElement e) {
        return switch (e.id) {
            case "music" -> "Music";
            case "keystrokes" -> "Keys and CPS";
            case "armor" -> "Armour";
            case "stock" -> "Supplies";
            case "charge" -> "Hit strength";
            case "smash" -> "Mace smash";
            case "draw" -> "Bow draw";
            case "cooldowns" -> "Cooldowns";
            case "armorWarning" -> "Armour breaking";
            case "reach" -> "Reach";
            case "movement" -> "Sprint and sneak";
            default -> e.title;
        };
    }

    private static MenuIcon icon(HudElement e) {
        return switch (e.id) {
            case "fps", "memory" -> MenuIcon.SPEED;
            case "ping", "server" -> MenuIcon.WIFI;
            case "compass", "coords" -> MenuIcon.COMPASS;
            case "clock", "session", "day", "cooldowns" -> MenuIcon.CLOCK;
            case "effects" -> MenuIcon.POTION;
            case "armor", "armorWarning" -> MenuIcon.SHIELD;
            case "keystrokes" -> MenuIcon.KEYS;
            case "music" -> MenuIcon.MUSIC;
            case "stock" -> MenuIcon.TOTEM;
            case "charge", "combo", "reach" -> MenuIcon.PVP;
            case "smash" -> MenuIcon.MACE;
            case "draw" -> MenuIcon.BOW;
            case "movement", "speed" -> MenuIcon.RUN;
            case "saturation" -> MenuIcon.HEART;
            default -> MenuIcon.HUD;
        };
    }

    private List<Feature> weapons(Weapons w) {
        MenuPreview preview = tabs.get("Weapons/Knives").preview();
        List<Setting> skinList = whole("Weapons/Skins");
        // Which weapon they are for has to be seen before the long shelf.
        skinList.addFirst(skinList.removeLast());
        List<Setting> details = whole("Weapons/Details");
        Toggle skins = (Toggle) details.getFirst();
        return List.of(
                item(MenuIcon.WEAPONS, "Knife", Knife.class, () -> w.knife, k -> w.knife = k, null,
                        whole("Weapons/Knives")).with(() -> w.knife.title, preview),
                value(MenuIcon.COLOUR, "Skins", MenuWeapons::skin, skinList, null, preview),
                value(MenuIcon.HAND, "Inspect", () -> Setting.label(w.inspect), whole("Weapons/Inspect"), null, preview),
                new Feature(MenuIcon.EFFECTS, "Weapon skins", skins.get, skins.set, null, details.subList(1, details.size()),
                        null, preview, null));
    }

    private List<Feature> speed() {
        return List.of(
                slider(MenuIcon.CLOCK, "Background FPS", "Speed", "FPS in the background", 0, 30),
                slider(MenuIcon.EFFECTS, "All particles", "Speed", "Particles", 0, 100));
    }
}
