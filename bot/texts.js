// What the bot says. {name} stands for a channel and becomes a link to it, {#name} is the address of one for a button.

export const PAGE = "https://github.com/vinixy0132/Halation";
export const INVITE = "https://discord.gg/8Gx9AyDNM6";
export const FABRIC_API = "https://modrinth.com/mod/fabric-api/versions";
export const FABRIC = "https://fabricmc.net/use/installer/";
export const jar = (game, version) => `${PAGE}/releases/download/v${version}/halation-mc${game}-${version}.jar`;

export const PINGS = ["Update pings", "Sneak peek pings"];
/** Whoever has this role can wear the pieces of Halation Plus. The team gives it out, the bot only makes it. */
export const PLUS = "Halation Plus";

/** What the bot's profile says and the wide picture above it. A new picture needs a new name to be noticed. */
export const FACE = `${PAGE.replace("github.com", "raw.githubusercontent.com")}/main/pictures/discord/bot.png`;
export const BIO = `Skies, knives and cosmetics for Minecraft. Free and only visual.

/download - the newest file
/help - answers to common problems
/ticket - talk to the team in private
/link - unlock Halation Plus`;

export const RULES = [
  ["Be nice", "No insults, hate or harassment."],
  ["No spam", "No advertising either, and not in private messages."],
  ["No cheats", "Halation is purely visual. Please don't ask for anything that plays for you."],
  ["Stay safe", "Never ask anyone for their login, and don't share files people can't trust."],
  ["Use the right channel", "Questions and bugs go into a ticket in {help}, wishes to {ideas}."],
];

export const HELP = {
  menu: ["The menu does not open", `Press Right Shift while you are in a world. If nothing happens:
- Fabric API has to be in your mods folder too, for the same Minecraft version.
- Look under Options, Controls if another mod uses the same key.
- Start the game with the Fabric profile, not the normal one.`],
  friends: ["Friends can't see my cosmetics", `Both of you need Halation 0.9.0 or newer.
- You switch on "Others see mine" under Wear, Friends. The page then says that you are connected.
- Your friend switches on "I see theirs" on the same page.
- Mods that take away the key for secure chat, such as No Chat Reports, stop sharing.
- A change can take 20 seconds to show up.`],
  plus: ["What is Halation Plus", `Eleven extra cosmetics for people with the role Halation Plus. Everyone can look at them in the menu and sees them on members.
To wear them, link your Discord account once:
- In the game: Wear, Plus, "Link". You get a code.
- Here: type \`/link\` with that code.
- If you have the role, the pieces unlock within a few seconds. The role goes with your Discord account, so linking another Minecraft account moves it there.`],
  fps: ["Low FPS", `- Add Sodium: <https://modrinth.com/mod/sodium>
- Pick the preset "Max FPS" under Themes, Presets.
- Switch off the high quality mode under View. It needs a good graphics card.`],
  crash: ["The game crashes", `Take the newest file from the crash-reports folder in your Minecraft folder and put it into a ticket, together with your Minecraft version and your Halation version.`],
  update: ["How do I update", `From 0.7.0 on the game looks for a new version when it starts and asks you. After you close the game the new file is in place.
With an older version, take the old file out of your mods folder and put the new one in. It is in {download}.`],
  safe: ["Is it allowed on servers", `It is purely visual, with no target HUD, minimap or anything that shows players through walls. Free look switches itself off on Hypixel, The Hive and MCC Island. Other servers have their own rules about free look, fullbright and hitboxes, so check them first.`],
};

/** What a ticket can be about, what the team needs for it, and the answer above that may already help. */
export const KINDS = {
  bug: { label: "Something is broken", ask: "Add a picture or a video of it if you can, and the file latest.log from the logs folder in your Minecraft folder." },
  crash: { label: "The game crashes", ask: "Add the newest file from the crash-reports folder in your Minecraft folder. Without one, latest.log from the logs folder helps." },
  menu: { label: "The menu does not open", ask: "Tell us which launcher and which other mods you use.", help: "menu" },
  friends: { label: "Friends can't see my cosmetics", ask: "Tell us what the page Wear, Friends says about the connection.", help: "friends" },
  fps: { label: "Low FPS", ask: "Tell us your graphics card, how many FPS you get and which other mods you use.", help: "fps" },
  update: { label: "Installing or updating", ask: "Tell us which step does not work and which launcher you use.", help: "update" },
  report: { label: "Report someone", ask: "Tell us who it is about and add pictures of what happened." },
  other: { label: "Something else", ask: "Add whatever helps us to understand it." },
};

export const TICKET = {
  kind: "What is it about?",
  text: "What happened?",
  hint: "What you did, and what you saw. Never write down a password.",
  versions: "Your versions",
  example: "Minecraft 1.21.11, Halation 0.12.0",
  open: "Open a ticket",
  close: "Close ticket",
  private: "Only you and the team can see this. Write more here at any time, you get an answer in this ticket. When it is closed, the team keeps a copy of it.",
};

export const FAQ = [
  ["Is it free?", `Yes, and the code is open: <${PAGE}>`],
  ["Is it a cheat?", HELP.safe[1]],
  ["How do I open the menu?", HELP.menu[1]],
  ["Can my friends see my cosmetics?", `Yes. ${HELP.friends[1]}`],
  ["What do you keep about me?", `Only while "Others see mine" is on: the id of your account and what you wear, and anyone can look that up. Never your login, your name or where you play. Switching it off deletes it. If you link Discord for Halation Plus, the id of your Discord account is kept next to it until you type \`/unlink\` or leave this server.`],
  ["How do I get more FPS?", HELP.fps[1]],
  ["Does it work with other mods?", "Tested with Sodium, and with VulkanMod on 1.21.11. Reflections and shine rest while an Iris shader pack is on."],
  ["My game crashes", HELP.crash[1]],
  ["Who makes it?", "Vinixy, co-made with Claude. It is not an official Minecraft product, and not connected to Mojang or Microsoft."],
];

export const BUGS = `- With an Iris shader pack on, thin stray lines can show up.
- "Others see mine" does not work next to mods that take away the key for secure chat, such as No Chat Reports. You can still see others.
- The server for cosmetics has a daily limit. On a very busy day outfits can stop until midnight UTC.
- With push daggers, the second one only shows while your other hand is empty.
- Two mods that both do motion blur, time, weather or swing styles get in each other's way. Use one of them.`;

/** What was new before the bot kept count itself. */
export const LOG = [
  { version: "0.9.0", day: "27 December 2026", notes: `- Players with Halation can see each other's cosmetics on every Minecraft server. Both switches are under Wear, Friends, and both are off at first.
- A change shows up for others within about 20 seconds.
- The server plugin from 0.8.0 is not needed any more.` },
  { version: "0.8.0", day: "26 December 2026", notes: `- Your own picture as a cape: PNG, JPG, moving GIF or a cape file.
- Ten ways to swing, glass hands, motion blur, dropped items that tumble.
- A flash and a push of the camera for a mace smash or a totem.
- A gliding hotbar and sliding chat.
- Your own time of day and weather, only for you.` },
  { version: "0.7.0", day: "26 December 2026", notes: `- First public version.
- Halation can update itself: it asks first, puts the new file in after you close the game and keeps the old one.` },
];

export const COMMANDS = [
  { name: "download", description: "Get the newest Halation file" },
  { name: "install", description: "How to install Halation" },
  {
    name: "help",
    description: "Answers to common problems",
    options: [{
      type: 3, name: "topic", description: "What do you need help with?", required: true,
      choices: Object.entries(HELP).map(([value, [name]]) => ({ name, value })),
    }],
  },
  {
    name: "link",
    description: "Link your Minecraft account for Halation Plus",
    options: [{ type: 3, name: "code", description: "The code from the game: Wear, Plus, Link", required: true, min_length: 8, max_length: 12 }],
  },
  { name: "unlink", description: "Undo the link to your Minecraft account" },
  { name: "ticket", description: "Get help from the team in private" },
  { name: "status", description: "See whether Halation's server is up and which version is the newest" },
  { name: "invite", description: "Get the link to this server" },
  {
    name: "greet",
    description: "Greet someone in #welcome who joined without a greeting (team only)",
    default_member_permissions: "0",
    options: [{ type: 6, name: "who", description: "The person", required: true }],
  },
  {
    name: "post",
    description: "Post something as the bot (team only)",
    // Nobody but admins sees it. Others can be allowed in Server Settings, Integrations.
    default_member_permissions: "0",
    options: [
      {
        type: 3, name: "where", description: "The channel", required: true,
        choices: ["sneak-peeks", "announcements", "general"].map((name) => ({ name, value: name })),
      },
      { type: 3, name: "text", description: "What it says. \\n starts a new line", required: true, max_length: 1800 },
      { type: 11, name: "picture", description: "A picture or a short video, up to 10 MB" },
      { type: 5, name: "ping", description: "Ping everyone who wants pings for this channel" },
    ],
  },
];
