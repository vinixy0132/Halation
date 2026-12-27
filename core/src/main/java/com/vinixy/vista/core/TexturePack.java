package com.vinixy.vista.core;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Well-known texture packs for each way of fighting, chosen by how often they were downloaded on Modrinth and tried in this
 * version of the game. They belong to their authors, so they are not part of this mod: they are fetched from Modrinth when
 * someone wants one, and only exactly the file that was tried is accepted.
 */
public enum TexturePack {
    CPVP_ESSENTIALS(Mode.CRYSTAL, "CPVP Essentials", "agent-drl3x2015", "Clear crystals, outlined ores.",
            1700265, 75081237, "ih5VCK3n/versions/2TzfzjfS/Crystal%20PvP%20LT3%20Essentials%20v26%20%E2%94%83%20Christmas%20Edition.zip",
            "78faf893d68990896ecd82fa7ee14e5eef58a666fd898a266074f01f09a3793c"
            + "5713169f386085bf79a65ce5363584748e0f08dbcd0e8afbf498a38c5d9db3be"),
    CRYSTAL_VANILLA(Mode.CRYSTAL, "Crystal Vanilla Tweaks", "CapTommy", "Low fire, low shield, less mess.",
            511500, 990438, "sn2HxtR3/versions/8QBpHAxy/Crystal%20Vanilla%20Tweaks%2026.3%201.3.zip",
            "387d600f631d81b3b76afb0fb4e72e9d7c03f7c8737de5130f5683d9171d1b5a"
            + "9348f3df81d3005344c7667cde274ca17500da06ec34c3d2944834951a5f4674"),
    DRIPPED(Mode.CRYSTAL, "Dripped PvP", "CapTommy", "Everything in black and red.",
            109701, 380880, "r1IbSpu7/versions/ItSxlPK0/Dripped%2026.3.zip",
            "2747d05484c0d636146b8ff12435896e86f9a15f8b94349413d576a65613bc14"
            + "2efbba4535fdfa80bec733a76fd401673d1a52559eb98baaada2cf4525e8b01b"),
    PVP_SWORDS(Mode.SWORD, "PvP Swords", "achrp", "Shorter swords and nothing else.",
            951338, 4765, "BpaObV8j/versions/2OVvYAK5/shorterswords.zip",
            "20dff3a26cae2c20afd1b65ad8cf1017b6eaeb821d2c3621f1918a2e135bf65e"
            + "755d056c530cf91a5a4f04bdd057050af1507df47688fef848710c4365cf88c4"),
    SHORT_SWORDS(Mode.SWORD, "Short Swords", "Oculie", "Swords as small as daggers.",
            208888, 8641, "GExZOLXP/versions/gmCGV0CM/Short%20Swords.zip",
            "d9d1f2e4377c02a64ee29f20a47650b2eee331d93f0a18ee2ccf802249e779e2"
            + "c33bc4794b4981bdb1631ae5a3da91ff1a29ca448f13dab2349be76383253524"),
    KLASIC_ROMANCE(Mode.SWORD, "Klasic Romance", "KlasClaws", "Everything in pink.",
            47334, 749207, "7fxZ9ATK/versions/eLGKuatA/%C2%A7d%C2%A7lKlasic%20%C2%A7d%C2%A7lRomance.zip",
            "7d688e3df54ee6c3d0533537828e3638ab00a4206d3d20dc7aa9f2a16e94eb95"
            + "3f084bcec4e34c9d20ee6e36c1378b1b22ddd62bf3f1226cdbbc57261ca52fca"),
    MACE_3D(Mode.MACE, "Mace but 3D", "Volery", "A real 3D mace in your hand.",
            878789, 66087, "r9aFsDLk/versions/awf1UkmW/macebut3d-1.0.1.zip",
            "6a45a69208638bb373718c4a7b8d2ea90208d938db11e8df1b697313f79ea8f3"
            + "ed494ccda64cb1f22ccdeedb20b2a4c6fd780e0d3f296e0245bea51675282dbe"),
    LOW_MACE(Mode.MACE, "Low Mace", "Remeshko", "The mace hides very little.",
            117341, 13284, "pEFVyTpN/versions/LRY5GKSl/.%C2%A7aLow%20Mace%20v26.3%C2%A78.zip",
            "fe92493f7978530139ed06adecc6db40028dea47156952908ddd07158bb664b3"
            + "48df3af5d3c1b5471aca493a90925484b7406c8f804f5f4eb25632ac763477bb"),
    BETTER_MACE(Mode.MACE, "Better Mace PvP", "MarDuckling", "Low fire, bright cobwebs.",
            7381, 365300, "W9NIbfle/versions/2BHEMeFD/%C2%A7f%C2%A7lBetter%20%C2%A76%C2%A7lMace%20%28No%20Elytra%29%20%C2%A7f%C2%A7lPvP.zip",
            "f7f28172682fc391bbbde267429fa7ee781ae400cf71c08a08004da4f71e7d1b"
            + "78229051337d6c527b2d35ef53b4239b1cff87807356c8bf0758ecf14a11a098"),
    PVP_ESSENTIALS(Mode.AXE, "PvP Essentials", "6toni", "Very low shield and fire.",
            432665, 451326, "Vysdm6cd/versions/viCr9gqG/PvP%20Essentials.zip",
            "5fa0776fbc592c1b4140923fc49da13e15015ecc2f028ec5647ebde5a14b9b74"
            + "34b6cb7a36df1ff8ffed5cf4ae1e1390f4e4553820b41019c334c4a4fb80c870"),
    SMALL_TOOLS(Mode.AXE, "Small Tools", "Modsinth", "Small axes and pickaxes.",
            76162, 50207, "7Arrtz9z/versions/cPrAv8Sl/Small-Tools-1.8.2.zip",
            "d0a6326e7b9260a2fa164a01235f372b574b5820fec3c5f683754dec3600738d"
            + "7c0cfef818b128f6a7c17f13b49e14567f33dfa0082adfef68710b3fb6c06138"),
    BETTER_AXES(Mode.AXE, "Better Axes", "pyxie", "Every axe drawn anew.",
            18265, 58001, "d5hqX3gB/versions/oe4Rwh7N/%C2%A79%F0%9F%AA%93%20%C2%A7bBetter%20Axes%20%C2%A78%5Bv2.0%5D.zip",
            "d0b047589fff8434a7c782eee45f0f4710f48eaf3cbee308d0d144fd7a6ab25d"
            + "164af99674c25cec99816e92673b4d248927d84e7efba8e57da1fd058414869b"),
    DUCKIES_CART(Mode.CART, "Duckies Cart PvP", "ItzRealDuckie", "Dark TNT on strong green grass.",
            1082, 555224, "SpSdZ58E/versions/jJ07pgwB/Duckies%20Carts.zip",
            "6ae1a917923ba13bb38e966fe89bacf425327b35e3b81903d56a98f37f14f1ce"
            + "adb8fdf269b6b452d5e8afaf5a144e6f6436a67b24a32dbfcf42b368c848d24d"),
    CART_FARMER(Mode.CART, "CartPvP Farmer", "Sylvaline", "A joke: TNT looks like a farm.",
            955, 46996, "3JQEvMYV/versions/UHV1k5bo/%C2%A76%C2%A7lSylvaline%27s%20CartPvP%20Farmer%20Overlay.zip",
            "a8034610e666805adac903323225297266c5ca79b2bb692e708cd18704bdeb8e"
            + "8f28003f7657999d369e1bc757747385dcf43998b9cd2048907f3c8af3f373e9"),
    UKIAS_SPEARS(Mode.SPEAR, "ukia's Spears and Lances", "ukia", "A lance for every material.",
            15407, 77444, "l4e5D0WP/versions/1lSnfePg/%C2%A7bukia%20spears.zip",
            "cd3d8ff8a656577f672f0c812116662b9a6eec1a0f85f25150540ef43940834f"
            + "8d4f83f807c0a29a6b571c2e667830311308b1557e7c2be329fc906a0efabf01"),
    SPEARS_OVERHAUL(Mode.SPEAR, "Spears Overhaul", "loomsss", "Every spear drawn anew.",
            11206, 193999, "r0kFQBwe/versions/1t8gBSnj/SpearsOverhaul%5B1.4%5D%5B26.3%5D.zip",
            "0876b7b4bd0c7f4267f3e810df26e253491233ba130bff019d8e69f8b286696a"
            + "149b8c61d8f63794de19b8fe180174ed81312a073b5a509356f0b09acec72334"),
    SPEARS_3D(Mode.SPEAR, "3D Spears+", "TextureCore", "Real 3D spears.",
            1619, 85723, "CFfOOsze/versions/PwaNRlyS/3D%20spears%20plus.zip",
            "e106f94785b35f77810619375add7131fe77d109ef57689ad5dd5581c90f689d"
            + "04b88547c541e60d95537514dd85fa0ec6aec9e231cde0baa75686345ad0d7a0"),
    NETHERITE_POT(Mode.POT, "NetheritePot Basics", "CapTommy", "Small sword, low fire, calm.",
            33234, 548387, "3sXwJldG/versions/urdxnfdE/Nethpot%20Basics%2026.3.zip",
            "a057ec70e3c27baeae1562b97f0ffaaa17b40d0aebf5b7d23c92a179de6f29d8"
            + "0b0b550f15beb039b223daecfbd8023e3b8b0a2aed110ee377032d8367f2d89a"),
    NETHPOT_PLUS(Mode.POT, "NethPot Essentials+", "Sh1de", "Outlined ores, clean crystals.",
            653, 909138, "zOq1F4J1/versions/6X5qsjIw/Neth%20Pot.zip",
            "a92b7bc54d4df5e4ff5acdbf3b6451fb09a1c60e35238a2126d2de9e5a1ab302"
            + "0e3a5ad010191f0cf3772c522881a0acb7e48835311ec33e937b3d23da65a6fb"),
    UHC_BASICS(Mode.UHC, "UHC Basics", "CapTommy", "Small sword and low fire.",
            74760, 176230, "ZGb6KS4O/versions/6PJy9Evg/UHC%20Basics%2026.3%201.2.zip",
            "380a8e269a3bf82f9f9667896c6a19c8ed730102d286a852b41c6e3f9a0ac38d"
            + "127377859155412851d59ddfd4cc89e292a842cde00edb001fec560db28aae20"),
    UHC_PLUS(Mode.UHC, "UHC Essentials+", "Sh1de", "Outlined ores, short swords.",
            585, 5815877, "95ZuIsRl/versions/4zqBOqwW/%C2%A74UHC%20Essentials%2B%C2%A74.zip",
            "5b1aca0e3791231180da2ac14f05ea512bdabdd0d30c517d12be54293daf2aa8"
            + "9d84867eb11b70f4dd6089e9ab7fc4fd8f5aa708cc36129894cec26afa3cddd2"),
    SPUNKY(Mode.SMP, "Spunky PvP", "spunkyinsaan", "Low shield and fire, dark sword.",
            2375240, 1748120, "I1HDemew/versions/iGR1ooWQ/Spunky%20Pack%20Classic.zip",
            "5ef4f389e110e105cbecdcefb9f31216839a9f77717520613a9d50e24490863d"
            + "47b2b739cd8a286de2962b69a49b953041933c03a8d019ec2c4a4af809250850"),
    SMP_DELUXE(Mode.SMP, "PvP SMP Deluxe", "Cowsmirror", "Red crystals and bright ores.",
            525548, 885426, "8Ze79jCE/versions/GmeTZooZ/PVP%20SMP%20Deluxe%20V2.3.zip",
            "4091f7bcfb318849027b0445247aa76924893177ef3017038137fcf6ebff884d"
            + "56ed648c0d59ebb7e2b01b8038f5cabd5941b22c4dd0a322dc20e82dc974991c"),
    SMP_BASICS(Mode.SMP, "SMP Basics", "CapTommy", "Smaller sword and low fire.",
            330584, 530355, "xF16hku7/versions/XBoSCUMg/SMP%20Basics%2026.3%201.2.zip",
            "9362b61a6abef14d57e2c5406bcd5a2d9cd0069aa3122615887cd5badc210ca7"
            + "e17110a2997acf7640aa2da4243c57c8b742722bafc368b034900bef83d6b611"),
    WOOL_SIMPLE(Mode.BEDWARS, "Wool Simple", "Scroutop", "Smooth wool in clear colours.",
            328390, 14819, "sFqysorr/versions/BfNSkdJU/Simple%20Wool%20v1.4.zip",
            "17b843724e04916413989811e64ea72eec0cfba93fc83e7ba171fc079ce7cfd2"
            + "9d06ae536f47ff2f9a5af7eca2f6a715d60019cca1da290b1aeed81c3cdf85ea"),
    LUMIN(Mode.BEDWARS, "Lumin 16x", "FirestormFMD", "Smooth wool, outlined ores.",
            35258, 197775, "ouUGdscQ/versions/zlYdMkLm/%C2%A76%C2%A7lLumin%20%C2%A7b16x.zip",
            "d3201d2189f8d2e9ec54398855404571a8712c0bf7aa780a03869a04d3359b86"
            + "016690f8ba8ee09255fedca75b4ea931629e23549bbc645b0b86836dd983c799"),
    BEDWARS_PLUS(Mode.BEDWARS, "BedWars+", "DMgaming", "Made for Hypixel BedWars.",
            33224, 203597, "aAtMYuHh/versions/iuKZ8ZlP/BedWars%2B%2026.3.zip",
            "5c48b04487adbf5855ce14a37d6fe28bce4ce1b6bae76673aebd88ca8362aa19"
            + "3fd8bdd9879ff77b19af0a1a2c69a7e7b6679b07657dfd6b8dc5ab19b552154c");

    public enum Mode {
        SWORD("Sword"), CRYSTAL("Crystal"), MACE("Mace"), CART("Cart"), AXE("Axe"), SPEAR("Spear"), POT("Pot"), UHC("UHC"),
        SMP("SMP"), BEDWARS("BedWars");

        public final String title;

        Mode(String title) {
            this.title = title;
        }

        /** What fits the way of fighting that is chosen. */
        public static Mode of(PvpStyle style) {
            return offered().stream().filter(m -> m.name().equals(style.name())).findFirst().orElse(SWORD);
        }

        /** Those with a pack for this version of the game. */
        public static List<Mode> offered() {
            return Arrays.stream(values()).filter(m -> !m.packs().isEmpty()).toList();
        }

        public List<TexturePack> packs() {
            return Arrays.stream(TexturePack.values()).filter(p -> p.mode == this && p.path != null).toList();
        }
    }

    private static final String SITE = "https://cdn.modrinth.com/data/";

    public final Mode mode;
    public final String title;
    public final String author;
    public final String hint;
    /** How often it had been downloaded when it was chosen. */
    final int downloads;
    public int bytes;
    /** Nothing if there is no file for this version of the game. */
    private String path;
    public String sha512;

    static {
        // Other versions of the game need other files of some packs.
        try (InputStream in = TexturePack.class.getResourceAsStream("/vista-packs.txt")) {
            if (in != null) {
                new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().forEach(TexturePack::replace);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static void replace(String line) {
        String[] part = line.split(" ");
        if (line.startsWith("#") || part.length < 2) {
            return;
        }
        TexturePack pack = valueOf(part[0]);
        boolean there = part.length == 4;
        pack.bytes = there ? Integer.parseInt(part[1]) : 0;
        pack.path = there ? part[2] : null;
        pack.sha512 = there ? part[3] : "";
    }

    TexturePack(Mode mode, String title, String author, String hint, int downloads, int bytes, String path, String sha512) {
        this.mode = mode;
        this.title = title;
        this.author = author;
        this.hint = hint;
        this.downloads = downloads;
        this.bytes = bytes;
        this.path = path;
        this.sha512 = sha512;
    }

    public URI address() {
        return URI.create(SITE + path);
    }

    /** The name in the folder for resource packs, and so in the game's own list. */
    public String file() {
        return "Halation - " + title + ".zip";
    }

    /** Who made it, how popular it is and how large, in a few words. */
    public String about() {
        return "by " + author + ", " + many(downloads) + " downloads, " + size(bytes);
    }

    static String many(int count) {
        return count >= 1_000_000 ? String.format(Locale.ROOT, "%.1fM", count / 1e6) : count >= 1000 ? count / 1000 + "k"
                : String.valueOf(count);
    }

    static String size(int bytes) {
        return bytes >= 1 << 20 ? String.format(Locale.ROOT, "%.1f MB", bytes / 1048576.0) : Math.max(1, bytes >> 10) + " KB";
    }
}
