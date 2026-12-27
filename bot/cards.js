// The designed posts. Each function gives the parts of one card, and the bot fills in the links to the channels.

import { BUGS, FABRIC, FABRIC_API, FAQ, HELP, INVITE, KINDS, PAGE, PINGS, RULES, TICKET, jar } from "./texts.js";

const PURPLE = 0x6A45CC;
/** This kind of message is built from parts instead of a text with an embed. */
export const DESIGNED = 1 << 15;
const PICTURES = `${PAGE.replace("github.com", "raw.githubusercontent.com")}/main/pictures/`;

const text = (content) => ({ type: 10, content });
const line = { type: 14, divider: true, spacing: 2 };
const gap = { type: 14, divider: false, spacing: 1 };
const pictures = (...urls) => ({ type: 12, items: urls.map((url) => ({ media: { url } })) });
const banner = (name) => pictures(`${PICTURES}discord/${name}.png`);
const open = (label, url, emoji) => ({ type: 2, style: 5, label, url, ...(emoji && { emoji }) });
const click = (label, id, style = 2) => ({ type: 2, style, label, custom_id: id });
const beside = (content, accessory) => ({ type: 9, components: [text(content)], accessory });
const folded = (items) => ({ type: 24, items });

/** Discord takes five buttons in a row, but wraps them when they are too wide for the card. */
function rows(buttons, each = 5) {
  const out = [];
  for (let i = 0; i < buttons.length; i += each) {
    out.push({ type: 1, components: buttons.slice(i, i + each) });
  }
  return out;
}

export const card = (parts, after = []) => ({
  flags: DESIGNED, allowed_mentions: { parse: [] }, components: [{ type: 17, accent_color: PURPLE, components: parts }, ...after],
});

export const note = (content) => card([text(content)]);

const files = ({ version, games }) => rows(games.map((game) => open(`Minecraft ${game}`, jar(game, version), "download")), 3);

export const download = (now) => [
  text(`## Halation ${now.version}\nPick your version of Minecraft. The file goes into your mods folder.`),
  ...files(now),
  line,
  beside("**Fabric API**\nHalation needs it too, for the same version of Minecraft.", open("Get Fabric API", FABRIC_API)),
];

export const install = () => [
  beside("**1\\. Install Fabric Loader**\nPick your version of Minecraft in the installer.", open("Fabric Loader", FABRIC)),
  beside("**2\\. Get Halation**\nTake the file for the same version.", open("Download", "{#download}")),
  beside("**3\\. Get Fabric API**\nAlso for the same version.", open("Fabric API", FABRIC_API)),
  text("**4\\. Put both files into your mods folder**\nIf there is an older Halation file, take it out. Your settings stay."),
  text("**5\\. Start the game**\nPress Right Shift to open the menu."),
];

/** The posts that stay in their channels and change with every version. */
export const PANELS = {
  "start-here": () => [
    banner("start"),
    text("Halation changes how your own Minecraft looks: capes, wings, hats, knives, skies, menus and a HUD. It never plays for you and shows nothing you could not see anyway."),
    line,
    beside("**Get the mod**\nThe newest file for your version of Minecraft.", open("Download", "{#download}")),
    beside("**Install it**\nFive steps, with every link you need.", open("How to install", "{#how-to-install}")),
    beside("**Pick your roles**\nPings for updates and sneak peeks, and the version you play.", open("Roles", "{#roles}")),
    beside("**Need a hand?**\nMost answers are in {faq}. For the rest, open a private ticket.", open("Help", "{#help}")),
    line,
    pictures(...["01-butterfly-knife", "10-northlight-crystal-wings", "03-cinder-dragon-wings", "12-menu-weapons"].map((n) => `${PICTURES}${n}.jpg`)),
    ...rows([open("Invite friends", INVITE), open("GitHub", PAGE)]),
  ],
  rules: () => [
    banner("rules"),
    ...RULES.map(([title, rule], i) => text(`**${i + 1}\\. ${title}**\n${rule}`)),
    line,
    text("-# Breaking the rules can get you muted, kicked or banned."),
  ],
  roles: ({ wanted }) => [
    banner("roles"),
    text("Click a button to get a role. Click it again to take it off."),
    line,
    text("**Pings**\nFor new versions, and for first looks at what is coming."),
    ...rows(wanted.filter((name) => PINGS.includes(name)).map(pick)),
    gap,
    text("**Minecraft version**\nShows others what you play."),
    ...rows(wanted.filter((name) => !PINGS.includes(name)).map(pick), 4),
  ],
  faq: () => [
    banner("faq"),
    folded(FAQ.map(([label, answer]) => ({ label, components: [text(answer)] }))),
    text("-# Not in the list? Open a ticket in {help}."),
  ],
  download: ({ now }) => [
    banner("download"),
    ...download(now),
    line,
    text("-# Only take Halation from here or from GitHub. It is free, and nobody from the team will ever ask you for money, a password or a code."),
    ...rows([open("How to install", "{#how-to-install}"), open("Older versions", `${PAGE}/releases`), open("Source code", PAGE)]),
  ],
  "how-to-install": () => [
    banner("install"),
    ...install(),
    line,
    folded([
      { label: "Where is the mods folder?", components: [text("On Windows press the Windows key and R, type `%appdata%\\.minecraft` and press Enter. If you use another launcher, open the folder of your profile there.")] },
      { label: "How do updates work?", components: [text("The game looks for a new version when it starts and asks before it gets one. The new file is in place after you close the game.")] },
    ]),
  ],
  changelog: ({ log }) => [
    banner("changelog"),
    folded(log.map(({ version, day, notes }, i) => ({
      label: version, description: day, expanded: i === 0, components: [text(notes)],
    }))),
    ...rows([open("Everything in detail", `${PAGE}/releases`)]),
  ],
  welcome: () => [
    banner("greeting"),
    text("Halation is a visual client for Minecraft, with capes, wings, knives, skies and more. Have a look around, get the mod and say hello in {general}."),
    ...rows([open("Start here", "{#start-here}"), open("Rules", "{#rules}"), open("Get the mod", "{#download}", "download")]),
  ],
  "sneak-peeks": () => [
    banner("sneak"),
    text("First looks at what is coming. Things can still change before they are out."),
    ...rows([open("Get a ping", "{#roles}")]),
  ],
  screenshots: () => [
    banner("screenshots"),
    text("Show your look. F1 hides the HUD and F2 takes the picture. You find it in the screenshots folder of your Minecraft folder."),
  ],
  help: () => [
    banner("tickets"),
    text("Stuck, or is something broken? Open a ticket. It is private, only you and the team can see it."),
    ...rows([click(TICKET.open, "ticket", 1)]),
    line,
    text("Maybe the answer is already here:"),
    ...rows([open("Questions", "{#faq}"), open("How to install", "{#how-to-install}"), open("Known bugs", "{#known-bugs}")]),
  ],
  "known-bugs": () => [
    banner("known"),
    text(BUGS),
    line,
    text("-# Found something else? Open a ticket in {help}."),
  ],
  presets: () => [
    banner("presets"),
    text("Post a picture of your look, and the preset file if others may use it."),
    line,
    text("**Share yours**\nSave it in the menu under Themes, Presets. The file is then in your Minecraft folder under `config/vista-presets`."),
    text("**Use one from someone else**\nPut the file into the same folder."),
  ],
};

const pick = (name) => click(name, `role:${name}`);

/** An answer to a common problem, and the way on if it was not enough. */
export const answered = ([title, words]) => [
  text(`**${title}**\n${words}`),
  ...rows([click(TICKET.open, "ticket")]),
];

/** The first message in a ticket. What the person wrote is put in later, so that nothing in it is taken for a link of ours. */
export const ticket = (user, number, { kind }) => {
  const { label, ask, help } = KINDS[kind];
  return [
    text(`## Ticket ${number}\n**${label}**`),
    line,
    text(`${ask}\n${TICKET.private}`),
    ...(help ? [folded([{ label: "Try this while you wait", components: [text(HELP[help][1])] }])] : []),
    ...rows([click(TICKET.close, `close:${user}:${kind}`)]),
  ];
};

/** Their own words, quoted. A link always shows where it leads. */
export const words = ({ text: what, versions }) => [
  text(`>>> ${what.replaceAll("](", "] (")}`),
  ...(versions ? [text(`-# ${versions.replaceAll("](", "] (")}`)] : []),
];

/** All notes together may not be longer than what fits into one message, so the oldest go first. */
export function shorter(log) {
  let room = 3400;
  return log.slice(0, 10).filter(({ notes }) => (room -= notes.length + 60) > 0);
}

export const update = ({ version }, notes) => [
  banner("news"),
  text(`## Halation ${version} is out\n${notes}`),
  line,
  text("The game offers the update when it starts. You can also get the file here."),
  ...rows([open("Download", "{#download}", "download"), open("All changes", `${PAGE}/releases/tag/v${version}`)]),
];

export const welcome = (user, face) => [
  {
    type: 9,
    components: [text(`## Welcome, <@${user}>`), text("Good to have you here. Get the mod, pick your pings and say hello in {general}.")],
    accessory: { type: 11, media: { url: face } },
  },
  ...rows([open("Start here", "{#start-here}"), open("Get the mod", "{#download}", "download"), open("Pick roles", "{#roles}")]),
];

/** A post of the team, with a picture that is uploaded with it. */
export const shown = (content, file) => [text(content), ...(file ? [pictures(`attachment://${file}`)] : [])];
