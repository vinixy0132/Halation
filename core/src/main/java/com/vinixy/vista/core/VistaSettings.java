package com.vinixy.vista.core;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/** All client state that is kept between runs, stored as a plain properties file. */
public final class VistaSettings {
    private static final String BRAND = "client.look";
    /** Only the player turns this on or off: no preset, fighting style or saved setup does. */
    private static final String RED_EDGE = "pvp.lowHealth";
    private static final String LINK = "share.link";
    private static final String PLUS = "share.plus";

    /** Which of its names and colours the client shows. */
    public Brand brand = Brand.HALATION;
    public final Theme theme = new Theme(() -> this.menuColor == MenuColor.BLACK);
    public final Crosshair crosshair = new Crosshair();
    public final BlockOutline outline = new BlockOutline();
    public final HandView hand = new HandView();
    public final Gloss gloss = new Gloss();
    public final Visuals visuals = new Visuals();
    public final Pvp pvp = new Pvp();
    public final Tools tools = new Tools();
    public final Weapons weapons = new Weapons();
    public final Performance performance = new Performance();
    public final Feel feel = new Feel();
    public final Share share = new Share();
    /** The file in the folder for own capes that is worn, and how it is cut. */
    public final OwnCape ownCape = new OwnCape();
    public final List<HudElement> elements = HudElements.defaults();
    private final HudElements.Compass compass = (HudElements.Compass) elements.stream()
            .filter(HudElements.Compass.class::isInstance).findFirst().orElseThrow();
    private final HudElements.Verse verse = (HudElements.Verse) elements.stream()
            .filter(HudElements.Verse.class::isInstance).findFirst().orElseThrow();
    public boolean hudVisible = true;
    public double zoomStrength = 4;
    /** Which menu the settings open in. */
    public MenuStyle menu = MenuStyle.STAGE;
    public MenuColor menuColor = MenuColor.BLACK;
    /** What happens when there is a newer version. */
    public Updating updates = Updating.ASK;
    /** Whether the quick wheel opens at all, and what lies on it. */
    public boolean wheel = true;
    /** Whether the player's Discord profile says that they use the mod. */
    public boolean discord = true;
    /** Whether it names the server too. */
    public boolean discordServer = true;
    private Set<Quick> quick = Quick.usual();
    /** Where the drop-down panels have been dragged to and which are folded, as the menu wrote it down. */
    public String panels = "";
    /** The preset chosen last, or null, and what everything it decides looked like right after that. */
    private Preset preset;
    private int presetSum;

    /** What lies on the quick wheel, clockwise from the top. */
    public List<Quick> quick() {
        return List.copyOf(quick);
    }

    public void quick(Quick what, boolean there) {
        Quick.put(quick, what, there);
    }

    /** Whether time, signal and a battery stand beside the compass. */
    public boolean phoneBar() {
        return compass.phone;
    }

    /** Whether the HUD shows the potion effects itself. */
    public boolean listsEffects() {
        return hudVisible && elements.stream().anyMatch(e -> e.enabled && e.id.equals("effects"));
    }

    /** Whether words of songs are shown, which means looking them up on the internet. */
    public boolean lyrics() {
        return hudVisible && verse.enabled || !verse.places.isEmpty();
    }

    /** Whether the words stand below the compass. */
    public boolean lyricBar() {
        return verse.enabled;
    }

    public void lyricBar(boolean shown) {
        verse.enabled = shown;
    }

    /** Where in the world the words come up. */
    public Set<LyricStage.Place> lyricPlaces() {
        return Collections.unmodifiableSet(verse.places);
    }

    public void lyrics(LyricStage.Place place, boolean shown) {
        if (shown) {
            verse.places.add(place);
        } else {
            verse.places.remove(place);
        }
    }

    public double lyricSize() {
        return verse.zoom;
    }

    public void lyricSize(double size) {
        verse.zoom = size;
    }

    /** The moment of the song whose words are shown now. */
    public long lyricMoment(Music music) {
        return verse.moment(music);
    }

    /** How many seconds later the words come. Below zero they come earlier. */
    public double lyricsLate() {
        return verse.late;
    }

    public void lyricsLate(double seconds) {
        verse.late = seconds;
    }

    public void phoneBar(boolean shown) {
        compass.phone = shown;
        compass.enabled |= shown;
    }

    public void drawHud(Canvas canvas, GameView view, int screenWidth, int screenHeight) {
        drawHud(canvas, view, screenWidth, screenHeight, null);
    }

    /** With dodge, whatever is in the way of the chat moves aside. */
    public void drawHud(Canvas canvas, GameView view, int screenWidth, int screenHeight, HudDodge dodge) {
        if (!hudVisible) {
            return;
        }
        List<HudElement> shown = new ArrayList<>();
        List<HudDodge.Box> boxes = new ArrayList<>();
        for (HudElement element : elements) {
            HudElement.Size size = element.size(canvas, view);
            if (element.enabled && size.width() > 0) {
                shown.add(element);
                boxes.add(new HudDodge.Box(element.left(screenWidth, size.width()), element.top(screenHeight, size.height()),
                        size.width(), size.height()));
            }
        }
        close(shown, boxes, view, canvas);
        if (dodge != null) {
            dodge.move(shown, boxes, screenWidth, screenHeight);
        }
        for (int i = 0; i < shown.size(); i++) {
            shown.get(i).draw(canvas, view, theme, boxes.get(i).x(), boxes.get(i).y());
        }
    }

    /**
     * Alone there is no ping and no server, so what stands right behind them in the same column moves up. Parts that come
     * and go during a fight keep their place free instead.
     */
    private void close(List<HudElement> shown, List<HudDodge.Box> boxes, GameView view, Canvas canvas) {
        for (HudElement gone : elements) {
            if (!gone.enabled || !Set.of("ping", "server").contains(gone.id) || gone.size(canvas, view).width() > 0) {
                continue;
            }
            int next = gone.offsetY + HudElements.ROW;
            for (boolean found = true; found; next += HudElements.ROW) {
                found = false;
                for (HudElement e : elements) {
                    int at = shown.indexOf(e);
                    if (e.enabled && !e.centered && !e.fromMiddle && e.fromRight == gone.fromRight && e.offsetX == gone.offsetX
                            && e.fromBottom == gone.fromBottom && e.offsetY == next) {
                        found = true;
                        if (at >= 0) {
                            HudDodge.Box b = boxes.get(at);
                            boxes.set(at, b.at(b.x(), b.y() + (gone.fromBottom ? HudElements.ROW : -HudElements.ROW)));
                        }
                    }
                }
            }
        }
    }

    /** Changes to a way of fighting. Your own values are put aside for as long as another style is on. */
    public void style(PvpStyle next) {
        if (pvp.style == PvpStyle.OWN && next != PvpStyle.OWN) {
            StringBuilder own = new StringBuilder();
            entries().stream().filter(VistaSettings::styled).forEach(e ->
                    own.append(e.key).append('=').append(e.write.get()).append(';'));
            pvp.own = own.toString();
        }
        boolean back = next == PvpStyle.OWN && pvp.style != PvpStyle.OWN;
        pvp.style = next;
        if (back) {
            Map<String, String> own = own();
            entries().stream().filter(e -> styled(e) && own.containsKey(e.key)).forEach(e -> e.read.accept(own.get(e.key)));
        } else {
            next.apply(this);
        }
    }

    /** Your own values while another style is on. */
    private Map<String, String> own() {
        Map<String, String> own = new HashMap<>();
        for (String value : pvp.own.split(";")) {
            int split = value.indexOf('=');
            if (split >= 0) {
                own.put(value.substring(0, split), value.substring(split + 1));
            }
        }
        return own;
    }

    /** Sets up everything a preset decides. A fighting style stays on, except for the game's plain look. */
    public void preset(Preset next) {
        PvpStyle fight = next == Preset.PLAIN ? PvpStyle.OWN : pvp.style;
        style(PvpStyle.OWN);
        Map<String, Entry> first = new HashMap<>();
        new VistaSettings().entries().forEach(e -> first.put(e.key, e));
        for (Entry e : entries()) {
            boolean outfit = e.key.startsWith("cosmetics.") || e.key.equals("effects.aura");
            if (decided(e) && !(outfit && next.keepsOutfit())) {
                e.read.accept(first.get(e.key).write.get());
            }
        }
        next.apply(this);
        preset = next;
        presetSum = sum();
        if (fight != PvpStyle.OWN) {
            style(fight);
        }
    }

    /** The preset that is on, or null once something it decides has been changed. */
    public Preset preset() {
        return preset != null && presetSum == sum() ? preset : null;
    }

    /** A fighting style lies on top of a preset, so what counts below it are your own values. */
    private int sum() {
        StringBuilder all = new StringBuilder();
        Map<String, String> own = pvp.style == PvpStyle.OWN ? Map.of() : own();
        // The red edge was counted once, and files from then should still know their preset.
        String edge = String.valueOf(preset != Preset.PLAIN);
        entries().stream().filter(e -> decided(e) || e.key.equals(RED_EDGE)).forEach(e ->
                all.append(e.key.equals(RED_EDGE) ? edge : own.getOrDefault(e.key, e.write.get())).append(';'));
        return all.toString().hashCode();
    }

    /** Whether a preset may change this value. */
    private static boolean decided(Entry e) {
        String key = e.key;
        return key.startsWith("theme.") || key.startsWith("sky.") || key.startsWith("effects.")
                || key.startsWith("cosmetics.") || key.startsWith("performance.") || key.startsWith("outline.")
                || key.startsWith("pvp.") && !key.equals("pvp.own") && !key.equals("pvp.style") && !key.startsWith("pvp.count.")
                && !key.equals(RED_EDGE)
                || key.startsWith("tools.particles.")
                || key.startsWith("tools.removed.") || key.equals("tools.tntTimer") || key.equals("hud.visible")
                || key.startsWith("hud.") && key.endsWith(".enabled");
    }

    /** The percent of an explosion's clouds that really appears. */
    public int explosions() {
        return tools.removed(Clutter.EXPLOSIONS) ? 0 : pvp.explosionPercent;
    }

    /** The percent of a totem's sparks that really appears. */
    public int totemSparks() {
        return tools.removed(Clutter.TOTEMS) ? 0 : pvp.popParticles;
    }

    /** Whether a style may change this value. */
    private static boolean styled(Entry e) {
        return e.key.startsWith("pvp.") && !e.key.equals("pvp.style") && !e.key.equals("pvp.own") && !e.key.equals(RED_EDGE)
                || e.key.startsWith("tools.particles.") || e.key.equals("tools.tntTimer")
                || PvpStyle.PARTS.stream().anyMatch(part -> e.key.equals("hud." + part + ".enabled"));
    }

    /** One saved value: its name in the file, how to write it and how to read it. */
    private record Entry(String key, Supplier<String> write, Consumer<String> read) {
    }

    private List<Entry> entries() {
        List<Entry> all = new ArrayList<>();
        Visuals v = visuals;
        choice(all, BRAND, Brand.class, () -> brand, e -> brand = e);
        all.add(new Entry("client.preset", () -> preset == null ? "" : preset.name(), text -> {
            preset = null;
            for (Preset p : Preset.values()) {
                preset = p.name().equals(text) ? p : preset;
            }
        }));
        whole(all, "client.presetSum", Integer.MIN_VALUE, Integer.MAX_VALUE, () -> presetSum, i -> presetSum = i);
        choice(all, "menu.style", MenuStyle.class, () -> menu, e -> menu = e);
        choice(all, "menu.color", MenuColor.class, () -> menuColor, e -> menuColor = e);
        choice(all, "menu.updates", Updating.class, () -> updates, e -> updates = e);
        flag(all, "menu.wheel", () -> wheel, b -> wheel = b);
        all.add(new Entry("menu.quick", () -> Quick.write(quick), text -> {
            Set<Quick> read = Quick.read(text);
            quick = read == null ? quick : read;
        }));
        all.add(new Entry("menu.panels", () -> panels, text -> panels = text));
        flag(all, "hud.compass.phone", () -> compass.phone, b -> compass.phone = b);
        flag(all, "hud.visible", () -> hudVisible, b -> hudVisible = b);
        for (LyricStage.Place place : LyricStage.Place.values()) {
            flag(all, "lyrics." + place.name().toLowerCase(Locale.ROOT), () -> verse.places.contains(place),
                    b -> lyrics(place, b));
        }
        number(all, "lyrics.size", 0.5, 1.6, () -> verse.zoom, d -> verse.zoom = d);
        number(all, "hud.lyrics.late", -5, 5, () -> verse.late, d -> verse.late = d);
        number(all, "zoom.strength", 1, 10, () -> zoomStrength, d -> zoomStrength = d);
        choice(all, "theme.world", WorldTheme.class, () -> v.theme, e -> v.theme = e);
        flag(all, "theme.land", () -> v.themeLand, b -> v.themeLand = b);
        flag(all, "theme.light", () -> v.themeLight, b -> v.themeLight = b);
        flag(all, "theme.grade", () -> v.themeGrade, b -> v.themeGrade = b);
        flag(all, "theme.menus", () -> v.themeMenus, b -> v.themeMenus = b);
        flag(all, "theme.font", () -> v.themeFont, b -> v.themeFont = b);
        flag(all, "theme.outfit", () -> v.themeOutfit, b -> v.themeOutfit = b);
        color(all, "theme.accent", () -> theme.accent, i -> theme.accent = i);
        color(all, "theme.text", () -> theme.text, i -> theme.text = i);
        color(all, "theme.panel", () -> theme.panel, i -> theme.panel = i);
        flag(all, "crosshair.enabled", () -> crosshair.enabled, b -> crosshair.enabled = b);
        choice(all, "crosshair.style", Crosshair.Style.class, () -> crosshair.style, e -> crosshair.style = e);
        whole(all, "crosshair.length", 1, 20, () -> crosshair.length, i -> crosshair.length = i);
        whole(all, "crosshair.gap", 0, 20, () -> crosshair.gap, i -> crosshair.gap = i);
        color(all, "crosshair.color", () -> crosshair.color, i -> crosshair.color = i);
        flag(all, "crosshair.outline", () -> crosshair.outline, b -> crosshair.outline = b);
        flag(all, "outline.enabled", () -> outline.enabled, b -> outline.enabled = b);
        color(all, "outline.color", () -> outline.color, i -> outline.color = i);
        number(all, "outline.width", 1, 10, () -> outline.width, d -> outline.width = d);
        flag(all, "gloss.enabled", () -> gloss.enabled, b -> gloss.enabled = b);
        number(all, "gloss.ground", 0, 1, () -> gloss.ground, d -> gloss.ground = d);
        number(all, "gloss.reflections", 0, 1, () -> gloss.reflections, d -> gloss.reflections = d);
        number(all, "gloss.shine", 0, 1, () -> gloss.shine, d -> gloss.shine = d);
        number(all, "gloss.shadows", 0, 1, () -> gloss.shadows, d -> gloss.shadows = d);
        flag(all, "gloss.glow", () -> gloss.glow, b -> gloss.glow = b);
        flag(all, "hand.enabled", () -> hand.enabled, b -> hand.enabled = b);
        number(all, "hand.scale", 0.3, 1.5, () -> hand.scale, d -> hand.scale = d);
        double reach = HandView.MAX_OFFSET;
        number(all, "hand.x", -reach, reach, () -> hand.x, d -> hand.x = d);
        number(all, "hand.y", -reach, reach, () -> hand.y, d -> hand.y = d);
        number(all, "hand.z", -reach, reach, () -> hand.z, d -> hand.z = d);
        whole(all, "performance.unfocusedFps", 0, 260, () -> performance.unfocusedFps, i -> performance.unfocusedFps = i);
        whole(all, "performance.particlePercent", 0, 100, () -> performance.particlePercent,
                i -> performance.particlePercent = i);
        choice(all, "sky.preset", SkyPreset.class, () -> v.sky, e -> v.sky = e);
        color(all, "sky.top", () -> v.skyTop, i -> v.skyTop = i);
        color(all, "sky.horizon", () -> v.skyHorizon, i -> v.skyHorizon = i);
        choice(all, "effects.jump", Visuals.JumpStyle.class, () -> v.jump, e -> v.jump = e);
        choice(all, "effects.hit", HitEffect.class, () -> v.hit, e -> v.hit = e);
        choice(all, "effects.kill", KillEffect.class, () -> v.kill, e -> v.kill = e);
        choice(all, "effects.killScope", Visuals.KillScope.class, () -> v.killScope, e -> v.killScope = e);
        flag(all, "effects.sounds", () -> v.effectSounds, b -> v.effectSounds = b);
        choice(all, "effects.trail", Visuals.Trail.class, () -> v.trail, e -> v.trail = e);
        choice(all, "effects.ambience", Visuals.Ambience.class, () -> v.ambience, e -> v.ambience = e);
        choice(all, "effects.aura", Visuals.Aura.class, () -> v.aura, e -> v.aura = e);
        color(all, "effects.color", () -> v.effectColor, i -> v.effectColor = i);
        flag(all, "effects.rainbow", () -> v.rainbow, b -> v.rainbow = b);
        number(all, "view.stretch", 1, 2, () -> v.stretch, d -> v.stretch = d);
        choice(all, "cosmetics.head", Visuals.HeadCosmetic.class, () -> v.head, e -> v.head = e);
        choice(all, "cosmetics.back", Visuals.BackCosmetic.class, () -> v.back, e -> v.back = e);
        choice(all, "cosmetics.cape", Visuals.Cape.class, () -> v.cape, e -> v.cape = e);
        flag(all, "cosmetics.wavyCape", () -> v.wavyCape, b -> v.wavyCape = b);
        choice(all, "cosmetics.tail", Visuals.Tail.class, () -> v.tail, e -> v.tail = e);
        choice(all, "cosmetics.suit", Visuals.Suit.class, () -> v.suit, e -> v.suit = e);
        choice(all, "cosmetics.companion", Visuals.Companion.class, () -> v.companion, e -> v.companion = e);
        choice(all, "cosmetics.neck", Visuals.Neck.class, () -> v.neck, e -> v.neck = e);
        choice(all, "cosmetics.feet", Visuals.Feet.class, () -> v.feet, e -> v.feet = e);
        flag(all, "cosmetics.ownColors", () -> v.ownColors, b -> v.ownColors = b);
        color(all, "cosmetics.color", () -> v.cosmeticColor, i -> v.cosmeticColor = i);
        all.add(new Entry("capes.file", () -> ownCape.file, text -> ownCape.file = text));
        flag(all, "capes.whole", () -> ownCape.whole, b -> ownCape.whole = b);
        number(all, "capes.zoom", 1, OwnCape.MOST_ZOOM, () -> ownCape.zoom, d -> ownCape.zoom = d);
        number(all, "capes.x", -1, 1, () -> ownCape.x, d -> ownCape.x = d);
        number(all, "capes.y", -1, 1, () -> ownCape.y, d -> ownCape.y = d);
        // Not the names of 0.8.0: whoever shared through a Minecraft server is asked again before anything goes to ours.
        flag(all, "share.show", () -> share.mine, b -> share.mine = b);
        flag(all, "share.see", () -> share.others, b -> share.others = b);
        flag(all, "share.discord", () -> discord, b -> discord = b);
        flag(all, "share.discordServer", () -> discordServer, b -> discordServer = b);
        flag(all, "share.left", () -> share.left, b -> share.left = b);
        all.add(new Entry(LINK, () -> share.link, text -> share.link = text.matches("[0-9a-f]{32}") ? text : ""));
        flag(all, PLUS, () -> share.plus, b -> share.plus = b);
        choice(all, "feel.swing", SwingStyle.class, () -> feel.swing, e -> feel.swing = e);
        flag(all, "feel.glassHands", () -> feel.glassHands, b -> feel.glassHands = b);
        number(all, "feel.glass", 0, 1, () -> feel.glass, d -> feel.glass = d);
        flag(all, "feel.smash", () -> feel.smash, b -> feel.smash = b);
        flag(all, "feel.pop", () -> feel.pop, b -> feel.pop = b);
        number(all, "feel.impact", 0.1, 1, () -> feel.impact, d -> feel.impact = d);
        number(all, "feel.blur", 0, 1, () -> feel.blur, d -> feel.blur = d);
        flag(all, "feel.hotbar", () -> feel.hotbar, b -> feel.hotbar = b);
        flag(all, "feel.chat", () -> feel.chat, b -> feel.chat = b);
        flag(all, "feel.items", () -> feel.items, b -> feel.items = b);
        choice(all, "air.daytime", Daytime.class, () -> feel.daytime, e -> feel.daytime = e);
        number(all, "air.hour", 0, 24, () -> feel.hour, d -> feel.hour = d);
        choice(all, "air.weather", Weather.class, () -> feel.weather, e -> feel.weather = e);
        number(all, "pvp.lowFire", 0, 0.6, () -> pvp.lowFire, d -> pvp.lowFire = d);
        number(all, "pvp.popSize", 0.1, 1, () -> pvp.popSize, d -> pvp.popSize = d);
        whole(all, "pvp.popParticles", 0, 100, () -> pvp.popParticles, i -> pvp.popParticles = i);
        flag(all, "pvp.popTinted", () -> pvp.popTinted, b -> pvp.popTinted = b);
        flag(all, "pvp.popRing", () -> pvp.popRing, b -> pvp.popRing = b);
        number(all, "pvp.lowShield", 0, 0.5, () -> pvp.lowShield, d -> pvp.lowShield = d);
        number(all, "pvp.heldTotem", 0.3, 1, () -> pvp.heldTotem, d -> pvp.heldTotem = d);
        number(all, "pvp.hurtShake", 0, 1, () -> pvp.hurtShake, d -> pvp.hurtShake = d);
        flag(all, "pvp.hitTint", () -> pvp.hitTint, b -> pvp.hitTint = b);
        color(all, "pvp.hitColor", () -> pvp.hitColor, i -> pvp.hitColor = i);
        number(all, "pvp.crystalSize", 0.3, 1, () -> pvp.crystalSize, d -> pvp.crystalSize = d);
        whole(all, "pvp.explosionPercent", 0, 100, () -> pvp.explosionPercent, i -> pvp.explosionPercent = i);
        flag(all, RED_EDGE, () -> pvp.lowHealth, b -> pvp.lowHealth = b);
        flag(all, "pvp.crystalStill", () -> pvp.crystalStill, b -> pvp.crystalStill = b);
        for (Supply supply : Supply.values()) {
            flag(all, "pvp.count." + supply.name().toLowerCase(Locale.ROOT), () -> pvp.supplies.contains(supply),
                    b -> pvp.count(supply, b));
        }
        choice(all, "pvp.style", PvpStyle.class, () -> pvp.style, e -> pvp.style = e);
        all.add(new Entry("pvp.own", () -> pvp.own, text -> pvp.own = text));
        Tools t = tools;
        flag(all, "tools.fullbright", () -> t.fullbright, b -> t.fullbright = b);
        number(all, "tools.brightness", 0.1, 1, () -> t.brightness, d -> t.brightness = d);
        flag(all, "tools.freeLook", () -> t.freeLook, b -> t.freeLook = b);
        flag(all, "tools.freeLookToggle", () -> t.freeLookToggle, b -> t.freeLookToggle = b);
        for (Tools.Kind kind : Tools.Kind.values()) {
            whole(all, "tools.particles." + kind.name().toLowerCase(Locale.ROOT), 0, 500, () -> t.particles(kind),
                    i -> t.particles(kind, i));
        }
        for (Clutter c : Clutter.values()) {
            flag(all, "tools.removed." + c.name().toLowerCase(Locale.ROOT), () -> t.removed(c), b -> t.remove(c, b));
        }
        flag(all, "tools.tintCrits", () -> t.tintCrits, b -> t.tintCrits = b);
        choice(all, "tools.boxes", Tools.Boxes.class, () -> t.boxes, e -> t.boxes = e);
        color(all, "tools.boxColor", () -> t.boxColor, i -> t.boxColor = i);
        color(all, "tools.boxAimColor", () -> t.boxAimColor, i -> t.boxAimColor = i);
        number(all, "tools.boxWidth", 1, 6, () -> t.boxWidth, d -> t.boxWidth = d);
        choice(all, "tools.sprint", Tools.Sprint.class, () -> t.sprint, e -> t.sprint = e);
        flag(all, "tools.sneakToggle", () -> t.sneakToggle, b -> t.sneakToggle = b);
        choice(all, "tools.hitSound", Tools.HitSound.class, () -> t.hitSound, e -> t.hitSound = e);
        number(all, "tools.hitVolume", 0, 1, () -> t.hitVolume, d -> t.hitVolume = d);
        flag(all, "tools.swordBlock", () -> t.swordBlock, b -> t.swordBlock = b);
        flag(all, "tools.swingWhileUsing", () -> t.swingWhileUsing, b -> t.swingWhileUsing = b);
        flag(all, "tools.steadyHand", () -> t.steadyHand, b -> t.steadyHand = b);
        number(all, "tools.swingSpeed", 0.4, 2, () -> t.swingSpeed, d -> t.swingSpeed = d);
        flag(all, "tools.tntTimer", () -> t.tntTimer, b -> t.tntTimer = b);
        whole(all, "tools.armorWarning", 0, 50, () -> t.armorWarning, i -> t.armorWarning = i);
        number(all, "tools.pumpkin", 0, 1, () -> t.pumpkin, d -> t.pumpkin = d);
        flag(all, "tools.scoreboard", () -> t.scoreboard, b -> t.scoreboard = b);
        flag(all, "tools.bossBars", () -> t.bossBars, b -> t.bossBars = b);
        flag(all, "tools.ownName", () -> t.ownName, b -> t.ownName = b);
        Weapons w = weapons;
        flag(all, "weapons.enabled", () -> w.enabled, b -> w.enabled = b);
        for (Weapons.Kind kind : Weapons.Kind.values()) {
            String key = kind.name().toLowerCase(Locale.ROOT);
            choice(all, "weapons.finish." + key, Finish.class, () -> w.finish(kind), e -> w.finish(kind, e));
            whole(all, "weapons.kills." + key, 0, Integer.MAX_VALUE, () -> w.kills(kind), i -> w.kills(kind, i));
        }
        choice(all, "weapons.knife", Knife.class, () -> w.knife, e -> w.knife = e);
        // Until 0.9 there was one hand or none. The older versions still read it.
        flag(all, "weapons.hand", () -> w.hands != Weapons.Hands.NONE, b -> w.hands = b ? w.hands : Weapons.Hands.NONE);
        choice(all, "weapons.hands", Weapons.Hands.class, () -> w.hands, e -> w.hands = e);
        flag(all, "weapons.arms", () -> w.arms, b -> w.arms = b);
        whole(all, "weapons.seed", 0, Weapons.SEEDS - 1, () -> w.seed, i -> w.seed = i);
        number(all, "weapons.wear", 0, 1, () -> w.wear, d -> w.wear = d);
        flag(all, "weapons.shine", () -> w.shine, b -> w.shine = b);
        flag(all, "weapons.glint", () -> w.glint, b -> w.glint = b);
        flag(all, "weapons.outside", () -> w.outside, b -> w.outside = b);
        flag(all, "weapons.icons", () -> w.icons, b -> w.icons = b);
        flag(all, "weapons.counter", () -> w.counter, b -> w.counter = b);
        all.add(new Entry("weapons.name", () -> w.name, text -> w.name = text));
        choice(all, "weapons.inspect", Inspect.Style.class, () -> w.inspect, e -> w.inspect = e);
        number(all, "weapons.inspectSpeed", 0.5, 2, () -> w.inspectSpeed, d -> w.inspectSpeed = d);
        flag(all, "weapons.inspectSounds", () -> w.inspectSounds, b -> w.inspectSounds = b);
        flag(all, "weapons.caption", () -> w.caption, b -> w.caption = b);
        flag(all, "weapons.draw", () -> w.draw, b -> w.draw = b);
        for (HudElement e : elements) {
            String key = "hud." + e.id + ".";
            flag(all, key + "enabled", () -> e.enabled, b -> e.enabled = b);
            flag(all, key + "centered", () -> e.centered, b -> e.centered = b);
            flag(all, key + "right", () -> e.fromRight, b -> e.fromRight = b);
            flag(all, key + "middle", () -> e.fromMiddle, b -> e.fromMiddle = b);
            flag(all, key + "bottom", () -> e.fromBottom, b -> e.fromBottom = b);
            whole(all, key + "x", 0, 10_000, () -> e.offsetX, i -> e.offsetX = i);
            whole(all, key + "y", -10_000, 10_000, () -> e.offsetY, i -> e.offsetY = i);
        }
        return all;
    }

    public void save(Path file) throws IOException {
        Properties p = new Properties();
        entries().forEach(e -> p.setProperty(e.key, e.write.get()));
        Files.createDirectories(file.toAbsolutePath().getParent());
        Path temp = file.resolveSibling(file.getFileName() + ".tmp");
        try (Writer out = Files.newBufferedWriter(temp)) {
            p.store(out, brand.title + " Client");
        }
        Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
    }

    /** One number for everything that is saved. It changes when any setting does. */
    public int state() {
        StringBuilder all = new StringBuilder();
        entries().forEach(e -> all.append(e.write.get()).append(';'));
        return all.toString().hashCode();
    }

    /**
     * Takes over a saved setup. Kills are counted, not set up, so they stay, and so do the menu, the red edge and who is
     * linked with Discord. Returns whether there was one.
     */
    public boolean restore(Path file) throws IOException {
        Properties p = new Properties();
        if (!Files.exists(file)) {
            return false;
        }
        try (Reader in = Files.newBufferedReader(file)) {
            p.load(in);
        } catch (IllegalArgumentException malformed) {
            return false;
        }
        if (!p.containsKey(BRAND)) {
            return false;
        }
        for (Entry e : entries()) {
            String text = p.getProperty(e.key);
            if (text != null && !e.key.startsWith("weapons.kills.") && !e.key.startsWith("menu.") && !e.key.equals(RED_EDGE)
                    && !e.key.equals(LINK) && !e.key.equals(PLUS)) {
                e.read.accept(text.strip());
            }
        }
        return true;
    }

    /** Missing or broken values keep their defaults, so a bad edit never stops the game from starting. */
    public static VistaSettings load(Path file) throws IOException {
        VistaSettings s = new VistaSettings();
        if (!Files.exists(file)) {
            return s;
        }
        Properties p = new Properties();
        try (Reader in = Files.newBufferedReader(file)) {
            p.load(in);
        } catch (IllegalArgumentException malformed) {
            return s;
        }
        for (Entry e : s.entries()) {
            String text = p.getProperty(e.key);
            if (text != null) {
                e.read.accept(text.strip());
            }
        }
        if (!p.containsKey(BRAND)) {
            // Saved by a version that had other colours.
            s.brand.apply(s);
        }
        if (!p.containsKey("pvp.style")) {
            // The supplies could cover the hotbar and the cooldowns the crosshair.
            s.lift("stock", false, true, 94, 5);
            s.lift("music", false, true, 5, 36);
            s.lift("cooldowns", true, true, 0, 82);
            s.lift("charge", true, true, 0, 70);
        }
        if (!p.containsKey("hud.compass.phone")) {
            // These lay on top of the keystrokes.
            s.lift("day", false, false, 5, 41);
            s.lift("server", false, false, 5, 59);
            s.lift("memory", false, false, 5, 77);
        }
        return s;
    }

    /** Moves an element to its new default place if it is still at the old one on the right or in the middle. */
    private void lift(String id, boolean centered, boolean bottom, int oldX, int oldY) {
        for (HudElement e : elements) {
            if (e.id.equals(id) && e.centered == centered && e.fromRight != centered && e.fromBottom == bottom
                    && e.offsetX == oldX && e.offsetY == oldY) {
                HudElement fresh = HudElements.defaults().stream().filter(d -> d.id.equals(id)).findFirst().orElseThrow();
                e.fromRight = fresh.fromRight;
                e.offsetX = fresh.offsetX;
                e.offsetY = fresh.offsetY;
                e.fromBottom = fresh.fromBottom;
                e.fromMiddle = fresh.fromMiddle;
            }
        }
    }

    private static void flag(List<Entry> all, String key, BooleanSupplier get, Consumer<Boolean> set) {
        all.add(new Entry(key, () -> String.valueOf(get.getAsBoolean()), text -> {
            if (text.equalsIgnoreCase("true") || text.equalsIgnoreCase("false")) {
                set.accept(text.equalsIgnoreCase("true"));
            }
        }));
    }

    private static void number(List<Entry> all, String key, double min, double max, DoubleSupplier get, DoubleConsumer set) {
        all.add(new Entry(key, () -> String.valueOf(get.getAsDouble()), text -> {
            try {
                double value = Double.parseDouble(text);
                if (!Double.isNaN(value)) {
                    set.accept(Math.clamp(value, min, max));
                }
            } catch (NumberFormatException keepsTheDefault) {
                return;
            }
        }));
    }

    private static void whole(List<Entry> all, String key, int min, int max, IntSupplier get, IntConsumer set) {
        all.add(new Entry(key, () -> String.valueOf(get.getAsInt()), text -> {
            try {
                set.accept(Math.clamp(Integer.parseInt(text), min, max));
            } catch (NumberFormatException keepsTheDefault) {
                return;
            }
        }));
    }

    private static void color(List<Entry> all, String key, IntSupplier get, IntConsumer set) {
        all.add(new Entry(key, () -> Colors.format(get.getAsInt()), text -> set.accept(Colors.parse(text, get.getAsInt()))));
    }

    private static <E extends Enum<E>> void choice(List<Entry> all, String key, Class<E> type, Supplier<E> get,
                                                   Consumer<E> set) {
        all.add(new Entry(key, () -> get.get().name(), text -> {
            for (E value : type.getEnumConstants()) {
                if (value.name().equalsIgnoreCase(text)) {
                    set.accept(value);
                }
            }
        }));
    }
}
