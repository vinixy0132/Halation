// Halation's Discord bot, a Cloudflare Worker. Discord sends commands and button clicks to it as web requests.
// The class Link keeps one connection to Discord open, because only that shows the bot as online.

import { PANELS, answered, card, download, install, note, shorter, shown, update, welcome } from "./cards.js";
import { BIO, COMMANDS, FACE, HELP, INVITE, KINDS, LOG, PAGE, PINGS, PLUS } from "./texts.js";
import { TEAM, answers, clean, form, history, start, team, transcript } from "./tickets.js";

const API = "https://discord.com/api/v10";
const ONLY_YOU = 64;
const MINUTE = 60_000;
/** The role that gets the ping for what is posted in a channel. */
const PING = { announcements: PINGS[0], "sneak-peeks": PINGS[1] };
const BIGGEST = 10 * 1024 * 1024;
/** How often the cosmetics server gets the whole list of people with Halation Plus. Single changes reach it right away. */
const COMPARE = 30 * MINUTE;
/** The only thing the bot wants to hear about: who joins and who leaves. It gets no messages. */
const MEMBERS = 1 << 1;
/** Discord says these mean that trying again cannot help, such as a wrong token. */
const HOPELESS = new Set([4004, 4010, 4011, 4012, 4013, 4014]);

export default {
  async fetch(request, env, context) {
    if (request.method !== "POST") {
      return new Response("", { status: 404 });
    }
    const body = await request.text();
    if (!await signed(request, body, env.PUBLIC_KEY)) {
      return new Response("", { status: 401 });
    }
    return Response.json(await answer(JSON.parse(body), env, context));
  },

  async scheduled(event, env) {
    await link(env).fetch("https://link/wake");
  },
};

/** Only Discord can sign with the key that belongs to the bot. */
async function signed(request, body, key) {
  const signature = bytes(request.headers.get("X-Signature-Ed25519"), 64);
  const time = request.headers.get("X-Signature-Timestamp");
  if (!signature || !time) {
    return false;
  }
  const open = await crypto.subtle.importKey("raw", bytes(key, 32), "Ed25519", false, ["verify"]);
  return crypto.subtle.verify("Ed25519", open, signature, new TextEncoder().encode(time + body));
}

function bytes(hex, length) {
  return hex && hex.length === length * 2 && /^[0-9a-f]+$/i.test(hex)
    ? Uint8Array.from(hex.match(/../g), (pair) => parseInt(pair, 16)) : null;
}

async function answer(call, env, context) {
  if (call.type === 1) {
    return { type: 1 };
  }
  if (call.guild_id !== env.GUILD) {
    return only("I only work on the Halation server.");
  }
  if (call.type === 3 && call.data.custom_id.startsWith("role:")) {
    return only(await toggle(call.member, call.data.custom_id.slice(5), env));
  }
  if (call.type === 3 && call.data.custom_id === "ticket" || call.data.name === "ticket") {
    const there = await current(call.member.user.id, env);
    return there ? only(`You already have a ticket: <#${there}>`) : form();
  }
  if (call.type === 5) {
    context.waitUntil(opened(call, env));
    return { type: 5, data: { flags: ONLY_YOU } };
  }
  if (call.type === 3 && call.data.custom_id.startsWith("close:")) {
    const [owner, kind] = call.data.custom_id.slice(6).split(":");
    if (call.member.user.id !== owner && !team(call.member)) {
      return only("Only the team and the person who opened it can close a ticket.");
    }
    if (call.channel?.thread_metadata?.archived) {
      return only("This ticket is closed already.");
    }
    context.waitUntil(close(call, owner, kind, env));
    return { type: 5 };
  }
  switch (call.data.name) {
    case "download": {
      const now = await release(env);
      return show(now ? card(download(now)) : note(`GitHub does not answer right now. The files are here: <${PAGE}/releases/latest>`), env);
    }
    case "link":
      return only(await linked(call, env));
    case "unlink":
      return only(await unlinked(call.member.user.id, env));
    case "install":
      return show(card(install()), env);
    case "invite":
      return { type: 4, data: { content: INVITE } };
    case "post":
      // Fetching a picture takes longer than the three seconds Discord waits for an answer.
      context.waitUntil(post(call, env));
      return { type: 5, data: { flags: ONLY_YOU } };
    case "greet":
      context.waitUntil(greeted(call, env));
      return { type: 5, data: { flags: ONLY_YOU } };
    case "help": {
      return show(card(answered(HELP[call.data.options[0].value])), env);
    }
    case "status":
      return show(note(await status(env)), env);
    default:
      return only("I don't know that one.");
  }
}

const only = (content) => ({ type: 4, data: { content, flags: ONLY_YOU, allowed_mentions: { parse: [] } } });
const show = async (message, env) => ({ type: 4, data: await fill(message, env) });

/** The cosmetics server through the door that is only open to this bot. */
const club = (env, what, body) => env.CLUB.fetch(`https://wardrobe/club/${what}`, { method: "POST", body, signal: AbortSignal.timeout(2000) });

/** Connects the Discord account with the Minecraft account that showed this code. */
async function linked(call, env) {
  const code = call.data.options[0].value.toUpperCase().replace(/[^A-Z0-9]/g, "");
  try {
    const role = await link(env).fetch("https://link/plus").then((r) => r.json());
    const plus = role !== null && call.member.roles.includes(role);
    const { status } = await club(env, "link", `${call.member.user.id} ${code} ${plus ? 1 : 0}`);
    if (status === 404) {
      return "That code does not work. It counts for 10 minutes and only once. Get a new one in the game under Wear, Plus.";
    }
    if (status === 429) {
      return "That were too many codes. Please wait a minute.";
    }
    if (status !== 204) {
      throw new Error(`club ${status}`);
    }
    return plus ? `Linked. You have **${PLUS}**, the pieces unlock in your game in a few seconds.`
      : `Linked. You don't have the role **${PLUS}** yet. When you get it, the pieces unlock by themselves.`;
  } catch (e) {
    console.error("link", e.message);
    return "That did not work. Please try again in a minute.";
  }
}

async function unlinked(user, env) {
  try {
    const { status } = await club(env, "unlink", user);
    if (status !== 204 && status !== 404) {
      throw new Error(`club ${status}`);
    }
    return status === 204 ? "Your accounts are not linked any more." : "Your account was not linked.";
  } catch (e) {
    console.error("unlink", e.message);
    return "That did not work. Please try again in a minute.";
  }
}

/** Posts for the team, with a picture if there is one. */
async function post(call, env) {
  const given = Object.fromEntries(call.data.options.map((o) => [o.name, o.value]));
  let done;
  try {
    const channel = (await channels(env)).find((c) => c.name === given.where);
    const role = given.ping && PING[given.where] && (await roles(env)).find((r) => r.name === PING[given.where]);
    const picture = call.data.resolved?.attachments?.[given.picture];
    if (picture?.size > BIGGEST) {
      done = "That file is larger than 10 MB, so nothing was posted.";
    } else if (picture && !/^(image|video)\//.test(picture.content_type)) {
      done = "Only pictures and videos work, so nothing was posted.";
    } else {
      const name = picture && `picture.${picture.filename.split(".").pop()}`;
      const file = picture && [await (await fetch(picture.url)).blob(), name];
      const message = card(shown(given.text.replaceAll("\\n", "\n"), name), ping(role));
      message.allowed_mentions = { roles: role ? [role.id] : [] };
      const { id } = await discord(env, "POST", `/channels/${channel.id}/messages`, message, file);
      done = `Posted: https://discord.com/channels/${env.GUILD}/${channel.id}/${id}`;
    }
  } catch (e) {
    console.error("post", e.message);
    done = "That did not work, nothing was posted. Can the bot write in that channel?";
  }
  await reply(call, done, env);
}

/** For someone who came while the bot was away. */
async function greeted(call, env) {
  const user = call.data.resolved.users[call.data.options[0].value];
  let done = `**${clean(user)}** was greeted.`;
  try {
    await greet(user, env);
  } catch (e) {
    console.error("greet", e.message);
    done = "That did not work, nobody was greeted. Can the bot write in #welcome?";
  }
  await reply(call, done, env);
}

async function greet(user, env) {
  const { id } = (await channels(env)).find((c) => c.name === "welcome");
  const message = await fill(card(welcome(user.id, face(user))), env);
  message.allowed_mentions = { users: [user.id] };
  await discord(env, "POST", `/channels/${id}/messages`, message);
}

/** The answer to something that took longer than three seconds. */
const reply = (call, content, env) => fetch(`${API}/webhooks/${env.APP}/${call.token}/messages/@original`, {
  method: "PATCH", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ content, allowed_mentions: { parse: [] } }),
});

/** The ticket somebody has open, if any. When nobody can say, they may open one: two are better than none. */
async function current(user, env) {
  try {
    const signal = AbortSignal.timeout(2000);
    const id = await link(env).fetch(`https://link/ticket?user=${user}`, { signal }).then((r) => r.json());
    const thread = id && await discord(env, "GET", `/channels/${id}`, undefined, undefined, signal);
    return thread && !thread.thread_metadata.archived ? id : null;
  } catch (e) {
    console.error("ticket", e.message);
    return null;
  }
}

async function opened(call, env) {
  const { user } = call.member;
  let done;
  try {
    const there = await current(user.id, env);
    if (there) {
      done = `You already have a ticket: <#${there}>`;
    } else {
      const given = answers(call.data);
      const [all, own] = await Promise.all([channels(env), roles(env)]);
      const number = await link(env).fetch("https://link/number", { method: "POST" }).then((r) => r.json());
      const id = await start({ discord, fill }, env, {
        channel: all.find((c) => c.name === "help"), roles: own.filter((r) => TEAM.includes(r.name)), user, number, given,
      });
      done = `Your ticket is open: <#${id}>`;
      await link(env).fetch(`https://link/ticket?user=${user.id}&id=${id}`, { method: "POST" });
      await tellTeam(`${ticketLink(`Ticket ${number}`, id, env)} from **${clean(user)}**: ${KINDS[given.kind].label}.`, env);
    }
  } catch (e) {
    console.error("ticket", e.message);
    done ??= "That did not work, no ticket was opened. Please try again in a minute.";
  }
  await reply(call, done, env);
}

async function close(call, owner, kind, env) {
  const name = clean(call.member.user);
  const ticket = ticketLink(call.channel?.name ?? "a ticket", call.channel_id, env);
  try {
    // First the words, because a closed ticket takes no more messages.
    await reply(call, `Closed by **${name}**. You can still read it. If there is more, open a new ticket.`, env);
    await discord(env, "PATCH", `/channels/${call.channel_id}`, { archived: true, locked: true });
    await link(env).fetch(`https://link/ticket?user=${owner}`, { method: "DELETE" });
  } catch (e) {
    console.error("close", e.message);
    return reply(call, "That did not work, the ticket is still open. Please try again in a minute.", env);
  }
  let missing = "";
  try {
    await copy(call, owner, kind, ticket, env);
  } catch (e) {
    console.error("transcript", e.message);
    missing = " The transcript did not work, but the ticket can still be read.";
  }
  await tellTeam(`**${name}** closed ${ticket}.${missing}`, env);
}

/** Puts what was written in a ticket into the channel for transcripts, which only the team can see. */
async function copy(call, owner, kind, ticket, env) {
  const { id } = (await channels(env)).find((c) => c.name === "transcripts");
  const messages = await history(discord, env, call.channel_id);
  const about = KINDS[kind]?.label ?? "Something else";
  const name = call.channel?.name ?? "ticket";
  const number = /\d+/.exec(name)?.[0] ?? call.channel_id;
  await discord(env, "POST", `/channels/${id}/messages`, {
    content: `${ticket} from <@${owner}>: ${about}\n-# ${messages.length} messages, closed by <@${call.member.user.id}> <t:${Math.floor(Date.now() / 1000)}:f>. Pictures and files are in the ticket.`,
    allowed_mentions: { parse: [] },
  }, [new Blob([transcript(`${name}: ${about}`, messages)], { type: "text/plain" }), `ticket-${number}.txt`]);
}

/** Discord's own mention of a closed thread turns into "unknown-channel" after a while, so the name stays with the link. */
const ticketLink = (name, id, env) => `[${name}](https://discord.com/channels/${env.GUILD}/${id})`;

/** A line in the log of the team. It is only extra, so nothing else stops when it fails. */
async function tellTeam(content, env) {
  try {
    const { id } = (await channels(env)).find((c) => c.name === "mod-log");
    await discord(env, "POST", `/channels/${id}/messages`, { content, allowed_mentions: { parse: [] } });
  } catch (e) {
    console.error("log", e.message);
  }
}

/** Below the card, because a ping inside it is easy to miss. */
const ping = (role) => role ? [{ type: 10, content: `<@&${role.id}>` }] : [];

async function status(env) {
  const start = Date.now();
  const [now, up] = await Promise.all([
    release(env),
    env.WARDROBE.fetch("https://wardrobe/hello").then((r) => r.status < 500, () => false),
  ]);
  const took = Date.now() - start;
  return `Newest version: ${now ? `**${now.version}** for Minecraft ${now.games.join(", ")}` : "GitHub does not answer right now"}
Server for cosmetics: ${up ? `**up**, answered in ${took} ms` : "**down**. Others may not see your cosmetics until it is back."}`;
}

async function toggle(member, name, env) {
  if (!PINGS.includes(name) && !/^Minecraft [\d.]+$/.test(name)) {
    return "I can't give you that role.";
  }
  try {
    const role = (await roles(env)).find((r) => r.name === name);
    // Whatever somebody turns these roles into later, nobody can click their way to more rights.
    if (role.permissions !== "0") {
      return "I can't give you that role.";
    }
    const has = member.roles.includes(role.id);
    await discord(env, has ? "DELETE" : "PUT", `/guilds/${env.GUILD}/members/${member.user.id}/roles/${role.id}`);
    return has ? `**${name}** is off.` : `You now have **${name}**.`;
  } catch (e) {
    console.error("role", name, e.message);
    return "That did not work. Please try again in a minute.";
  }
}

// Asked rarely and kept for a while, so that a busy day does not run into the limits of Discord or GitHub.
const kept = new Map();
async function keep(key, find) {
  const old = kept.get(key);
  if (old && Date.now() - old.time < 5 * MINUTE) {
    return old.value;
  }
  const value = await find();
  if (value) {
    kept.set(key, { value, time: Date.now() });
  }
  return value;
}

const roles = (env) => keep("roles", () => discord(env, "GET", `/guilds/${env.GUILD}/roles`));
/** The names start with a line that joins the channels of a group. The bot goes by what comes after it. */
const plain = (name) => name.replace(/^[^\p{L}\d]+/u, "");
const channels = (env) => keep("channels", async () => {
  const all = await discord(env, "GET", `/guilds/${env.GUILD}/channels`);
  return all.map((c) => ({ ...c, name: plain(c.name) }));
});

const emojis = (env) => keep("emojis", () => discord(env, "GET", `/guilds/${env.GUILD}/emojis`));

/** Puts the links to the channels and the server's own emojis into a message. */
async function fill(message, env) {
  const [all, own] = await Promise.all([channels(env), emojis(env)].map((list) => list.catch(() => [])));
  const words = JSON.stringify(message).replace(/\{(#?)([a-z0-9-]+)\}/g, (_, address, name) => {
    const id = all.find((c) => c.name === name)?.id;
    const url = `https://discord.com/channels/${env.GUILD}${id ? `/${id}` : ""}`;
    return address ? url : `[#${name}](${url})`;
  }).replace(/,"emoji":"(\w+)"/g, (_, name) => {
    const id = own.find((e) => e.name === name)?.id;
    return id ? `,"emoji":{"id":"${id}","name":"${name}"}` : "";
  });
  return JSON.parse(words);
}

/** GitHub turns away the shared addresses of Cloudflare now and then, so the object that watches it says what it saw last. */
const release = (env) => keep("release", async () => {
  const known = await link(env).fetch("https://link/now").then((r) => r.json(), () => null);
  return known ?? find();
});
const link = (env) => env.LINK.get(env.LINK.idFromName("one"));

/** The newest version and the Minecraft versions it has files for. These pages do not have the hourly limit of GitHub's API. */
async function find() {
  try {
    const headers = { "User-Agent": "halation-bot" };
    const page = await fetch(`${PAGE}/releases/latest`, { redirect: "manual", headers });
    const version = /\/releases\/tag\/v(\d+\.\d+\.\d+)$/.exec(page.headers.get("Location") ?? "")?.[1];
    const list = version && await fetch(`${PAGE}/releases/expanded_assets/v${version}`, { headers });
    if (!list?.ok) {
      return null;
    }
    const names = (await list.text()).matchAll(/\/halation-mc([\d.]+)-(\d+\.\d+\.\d+)\.jar"/g);
    const games = [...new Set(Array.from(names, (m) => m[2] === version && m[1]).filter(Boolean))].sort(compare);
    return games.length ? { version, games } : null;
  } catch {
    // GitHub is down now and then. Whoever asked says so, and the next look comes soon.
    return null;
  }
}

async function discord(env, method, path, body, file, signal) {
  let form;
  if (file) {
    form = new FormData();
    form.set("payload_json", JSON.stringify(body));
    form.set("files[0]", ...file);
  }
  for (let turn = 0; ; turn++) {
    const reply = await fetch(API + path, {
      method,
      headers: {
        Authorization: `Bot ${env.DISCORD_TOKEN}`,
        "User-Agent": `DiscordBot (${PAGE}, 1.0)`,
        ...(body && !form && { "Content-Type": "application/json" }),
      },
      body: form ?? (body && JSON.stringify(body)),
      signal,
    });
    if (reply.ok) {
      return reply.status === 204 ? null : reply.json();
    }
    const wait = Number(reply.headers.get("Retry-After"));
    if (reply.status !== 429 || turn > 0 || !(wait <= 1)) {
      throw Object.assign(new Error(`${method} ${path} ${reply.status}`), { status: reply.status });
    }
    await new Promise((go) => setTimeout(go, wait * 1000));
  }
}

/** The lines under "New in ..." from the notes of a release. */
export function news(notes) {
  const part = /\*\*New in [^*]+\*\*\s*\n([\s\S]*?)(?=\n\*\*|$)/.exec(notes)?.[1].trim() ?? "";
  if (part.length <= 1300) {
    return part;
  }
  return part.slice(0, part.lastIndexOf("\n", 1300));
}

export class Link {
  constructor(state, env) {
    this.state = state;
    this.store = state.storage;
    this.env = env;
    this.socket = null;
    this.answered = true;
    this.every = 41_250;
    this.tries = 0;
  }

  /** Called every minute from outside. It starts the bot after an upload and if the chain of alarms ever breaks. */
  async fetch(request) {
    const { pathname, searchParams } = new URL(request.url ?? request);
    if (pathname === "/now") {
      return Response.json(await this.store.get("now") ?? null);
    }
    if (pathname === "/plus") {
      return Response.json(await this.store.get("plus") ?? null);
    }
    if (pathname === "/number") {
      const number = (await this.store.get("tickets") ?? 0) + 1;
      await this.store.put("tickets", number);
      return Response.json(number);
    }
    if (pathname === "/ticket") {
      const key = `ticket ${searchParams.get("user")}`;
      if (request.method === "POST") {
        await this.store.put(key, searchParams.get("id"));
      } else if (request.method === "DELETE") {
        await this.store.delete(key);
      }
      return Response.json(await this.store.get(key) ?? null);
    }
    const token = this.env.DISCORD_TOKEN;
    const started = this.started;
    this.started = true;
    if (token && (!started || await this.store.getAlarm() === null)
        && await this.store.get("refused") !== await print(token)) {
      await this.alarm();
    }
    return new Response("");
  }

  async alarm() {
    this.started = true;
    // Set first, so that a mistake further down can never leave the bot asleep.
    await this.store.setAlarm(Date.now() + this.every);
    if (this.socket && this.answered) {
      this.beat();
    } else {
      this.drop();
      await this.connect();
    }
    await this.chores();
  }

  async connect() {
    const old = await this.store.get("session");
    const host = old?.url ?? "wss://gateway.discord.gg";
    const reply = await fetch(`${host.replace(/^ws/, "http")}/?v=10&encoding=json`, { headers: { Upgrade: "websocket" } })
      .catch(() => null);
    const socket = reply?.webSocket;
    if (!socket) {
      console.error("no connection", reply?.status);
      return this.later();
    }
    this.socket = socket;
    this.answered = true;
    socket.addEventListener("message", (e) => this.state.waitUntil(this.hear(socket, JSON.parse(e.data))));
    socket.addEventListener("close", (e) => this.state.waitUntil(this.closed(socket, e.code)));
    socket.addEventListener("error", () => this.state.waitUntil(this.closed(socket, 0)));
    socket.accept();
  }

  async hear(socket, { op, d, s, t }) {
    if (socket !== this.socket) {
      return;
    }
    this.last = s ?? this.last;
    switch (op) {
      case 10:
        this.every = d.heartbeat_interval;
        await this.store.setAlarm(Date.now() + this.every * Math.random());
        return this.greet();
      case 11:
        this.answered = true;
        return;
      case 1:
        return this.beat();
      case 7:
        this.drop();
        return this.store.setAlarm(Date.now() + 1000);
      case 9:
        if (!d) {
          await this.forget();
        }
        this.drop();
        return this.store.setAlarm(Date.now() + 2000 + 3000 * Math.random());
      case 0:
        this.tries = 0;
        if (t === "READY") {
          this.session = { id: d.session_id, url: d.resume_gateway_url };
          await this.remember();
        }
        if ((t === "GUILD_MEMBER_ADD" || t === "GUILD_MEMBER_REMOVE") && d.guild_id === this.env.GUILD) {
          // Kept first, or a new connection could bring the same news a second time.
          await this.remember();
          return this.member(d, t === "GUILD_MEMBER_ADD").catch((e) => console.error("member", e.message));
        }
        if (t === "GUILD_MEMBER_UPDATE" && d.guild_id === this.env.GUILD) {
          return this.changed(d).catch((e) => this.missed(e));
        }
    }
  }

  remember() {
    return this.store.put("session", { ...this.session, last: this.last });
  }

  /** Tells the cosmetics server when somebody got or lost Halation Plus. Other changes of a member do not matter. */
  async changed({ user, roles: has }) {
    const role = await this.store.get("plus");
    const plus = Boolean(role) && has.includes(role);
    this.plus ??= new Map();
    if (role && this.plus.get(user.id) !== plus) {
      await told(club(this.env, "member", `${user.id} ${plus ? 1 : 0}`));
      this.plus.set(user.id, plus);
    }
  }

  /** The whole list goes out with the next chores then. */
  missed(e) {
    console.error("plus", e.message);
    this.compared = 0;
  }

  /** The role is known by its id, so the team can give it another name. A role that is gone is made again. */
  async role(there) {
    const known = await this.store.get("plus");
    let role = there.find((r) => r.id === known) ?? there.find((r) => r.name === PLUS);
    if (!role) {
      role = await discord(this.env, "POST", `/guilds/${this.env.GUILD}/roles`, { name: PLUS, permissions: "0" });
      // The list is kept for a few minutes. Without the new role in it, the next rounds would make it again.
      there.push(role);
    }
    if (role.id !== known) {
      await this.store.put("plus", role.id);
      this.compared = 0;
    }
  }

  /** Sends the whole list of people with Halation Plus, for whatever happened while the bot was away. */
  async compare() {
    const role = await this.store.get("plus");
    if (!role || Date.now() < (this.compared ?? 0) + COMPARE) {
      return;
    }
    const all = [];
    for (let after = "0", page; page === undefined || page.length === 1000; after = page.at(-1)?.user.id) {
      page = await discord(this.env, "GET", `/guilds/${this.env.GUILD}/members?limit=1000&after=${after}`);
      all.push(...page.filter((m) => m.roles.includes(role)).map((m) => m.user.id));
    }
    await told(club(this.env, "members", all.join(" ")));
    this.compared = Date.now();
  }

  /** Greets who is new, and tells the team who came and went. */
  async member({ user }, came) {
    const env = this.env;
    const { id: log } = (await channels(env)).find((c) => c.name === "mod-log");
    const name = clean(user);
    if (came && !user.bot) {
      // The team hears of it even when the greeting fails.
      await greet(user, env).catch((e) => console.error("greet", e.message));
    }
    if (!came) {
      this.plus?.delete(user.id);
      await club(env, "unlink", user.id).catch((e) => this.missed(e));
    }
    // The first bits of an id are the time it was made, in milliseconds since 2015.
    const made = Math.floor(Number((BigInt(user.id) >> 22n) + 1420070400000n) / 1000);
    await discord(env, "POST", `/channels/${log}/messages`, {
      content: `**${name}** (${user.username.replaceAll("_", "\\_")}) ${came ? "joined" : "left"}. Account made <t:${made}:R>.`,
      allowed_mentions: { parse: [] },
    });
  }

  /** Picks up the old connection if there was one, else signs in. Discord allows 1000 sign-ins a day. */
  async greet() {
    const token = this.env.DISCORD_TOKEN;
    const old = await this.store.get("session");
    if (old) {
      this.session = { id: old.id, url: old.url };
      this.last = old.last;
      return this.send(6, { token, session_id: old.id, seq: old.last });
    }
    const now = (await this.store.get("now")) ?? (await find());
    this.send(2, {
      token,
      intents: MEMBERS,
      properties: { os: "linux", browser: "halation", device: "halation" },
      presence: presence(now ?? undefined),
    });
  }

  beat() {
    this.answered = false;
    this.send(1, this.last ?? null);
    if (this.session) {
      this.remember();
    }
  }

  send(op, d) {
    this.socket?.send(JSON.stringify({ op, d }));
  }

  /** Any code but 1000 and 1001 lets the bot pick the connection up again. */
  drop() {
    const socket = this.socket;
    this.socket = null;
    try {
      socket?.close(4000);
    } catch {
      // It was closed already.
    }
  }

  async closed(socket, code) {
    if (socket !== this.socket) {
      return;
    }
    this.socket = null;
    console.error("closed", code);
    if (HOPELESS.has(code)) {
      // Rests until there is another token. Too many refused sign-ins would make Discord throw this one away.
      await this.forget();
      await this.store.put("refused", await print(this.env.DISCORD_TOKEN));
      return this.store.deleteAlarm();
    }
    if (code === 4007 || code === 4009) {
      await this.forget();
    }
    return this.later();
  }

  forget() {
    this.session = null;
    return this.store.delete("session");
  }

  /** Waits longer each time: 2 seconds, 4, 8, up to 5 minutes. */
  later() {
    this.tries++;
    return this.store.setAlarm(Date.now() + Math.min(5 * MINUTE, 1000 * 2 ** this.tries));
  }

  /** Everything that is not the connection, every two minutes. */
  async chores() {
    if (Date.now() < (this.next ?? 0)) {
      return;
    }
    this.next = Date.now() + 2 * MINUTE;
    try {
      const now = await find();
      if (now) {
        // Files are uploaded one after the other. Only a list that did not change for one round is complete.
        const seen = JSON.stringify(now);
        const known = await this.store.get("version");
        const complete = this.seen === seen;
        this.seen = seen;
        if (!known || complete) {
          await this.store.put("now", now);
          await this.look(now, known);
        }
      }
    } catch (e) {
      console.error("chores", e.message);
    }
    await this.compare().catch((e) => console.error("compare", e.message));
  }

  /** Brings the server up to date with a release, and tells about it once if it is new. */
  async look(now, known) {
    const { version, games } = now;
    if (known && newer(version, known)) {
      await this.tell(now);
    }
    if (version !== known) {
      await this.store.put("version", version);
    }
    // A connection that is picked up again still shows what the last version of the bot wrote there.
    const status = JSON.stringify(presence(now));
    if (await this.store.get("status") !== status) {
      this.send(3, presence(now));
      await this.store.put("status", status);
    }
    const env = this.env;
    if (await this.store.get("commands") !== JSON.stringify(COMMANDS)) {
      await discord(env, "PUT", `/applications/${env.APP}/guilds/${env.GUILD}/commands`, COMMANDS);
      await this.store.put("commands", JSON.stringify(COMMANDS));
    }
    const wanted = [...PINGS, ...games.map((game) => `Minecraft ${game}`)];
    const there = await roles(env);
    for (const name of wanted.filter((n) => !there.some((r) => r.name === n))) {
      there.push(await discord(env, "POST", `/guilds/${env.GUILD}/roles`, { name, permissions: "0" }));
    }
    await this.role(there);
    await this.dress().catch((e) => console.error("profile", e.message));
    // Without them every link would be missing, so it is better to wait for the next round.
    await channels(env);
    const log = shorter(await this.store.get("log") ?? LOG);
    for (const [name, parts] of Object.entries(PANELS)) {
      await this.pinned(name, await fill(card(parts({ now, wanted, log })), env))
        .catch((e) => console.error("panel", name, e.message));
    }
  }

  /** The bot's own profile. Discord is slow to forgive changes to it, so a refused one waits for an hour. */
  async dress() {
    const looks = `${BIO} ${FACE}`;
    if (await this.store.get("profile") === looks || Date.now() < (this.dressed ?? 0) + 60 * MINUTE) {
      return;
    }
    this.dressed = Date.now();
    const picture = await fetch(FACE);
    if (!picture.ok) {
      throw new Error(`banner ${picture.status}`);
    }
    const bytes = Array.from(new Uint8Array(await picture.arrayBuffer()), (b) => String.fromCharCode(b)).join("");
    await discord(this.env, "PATCH", "/users/@me", { banner: `data:image/png;base64,${btoa(bytes)}` });
    await discord(this.env, "PATCH", "/applications/@me", { description: BIO });
    await this.store.put("profile", looks);
  }

  /** One message in a channel that is changed instead of posted again. */
  async pinned(name, message) {
    const env = this.env;
    const words = JSON.stringify(message);
    const old = await this.store.get(`post ${name}`);
    if (old?.words === words) {
      return;
    }
    const channel = (await channels(env)).find((c) => c.name === name);
    let id = old?.id;
    if (id) {
      try {
        await discord(env, "PATCH", `/channels/${old.channel}/messages/${id}`, { content: null, ...message });
      } catch (e) {
        if (e.status !== 404) {
          throw e;
        }
        id = null;
      }
    }
    id ??= (await discord(env, "POST", `/channels/${channel.id}/messages`, message)).id;
    await this.store.put(`post ${name}`, { channel: old?.id === id ? old.channel : channel.id, id, words });
  }

  async tell(now) {
    const env = this.env;
    const page = await fetch(`${PAGE.replace("github.com", "raw.githubusercontent.com")}/v${now.version}/release-notes.md`);
    const notes = page.ok ? news(await page.text()) : "";
    const role = (await roles(env)).find((r) => r.name === PING.announcements);
    const to = (await channels(env)).find((c) => c.name === "announcements").id;
    const day = new Date().toLocaleDateString("en-GB", { day: "numeric", month: "long", year: "numeric" });
    // Kept before posting: should that fail, nobody gets pinged twice.
    await this.store.put("log", [{ version: now.version, day, notes }, ...await this.store.get("log") ?? LOG].slice(0, 10));
    await this.store.put("version", now.version);
    const message = await fill(card(update(now, notes), ping(role)), env);
    message.allowed_mentions = { roles: [role.id] };
    await discord(env, "POST", `/channels/${to}/messages`, message);
  }
}

/** Fails when the cosmetics server did not take the news. */
async function told(asked) {
  const { status } = await asked;
  if (status !== 204) {
    throw new Error(`club ${status}`);
  }
}

function face({ id, avatar }) {
  return avatar ? `https://cdn.discordapp.com/avatars/${id}/${avatar}.png?size=256`
    : `https://cdn.discordapp.com/embed/avatars/${(BigInt(id) >> 22n) % 6n}.png`;
}

/** Tells two tokens apart without keeping one. */
async function print(token) {
  const sum = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(token));
  return Array.from(new Uint8Array(sum), (b) => b.toString(16).padStart(2, "0")).join("");
}

/** What stands under the bot's name. A bot can only set a name and one more line, pictures and buttons are for players. */
function presence({ version, games = [] } = {}) {
  const state = version && (games.length > 1 ? `${version} for ${games[0]} to ${games.at(-1)}` : `Version ${version}`);
  return { since: null, afk: false, status: "online", activities: [{ type: 0, name: "Minecraft with Halation", ...(state && { state }) }] };
}

function compare(a, b) {
  const [x, y] = [a, b].map((v) => v.split(".").map(Number));
  for (let i = 0; i < Math.max(x.length, y.length); i++) {
    const d = (x[i] ?? 0) - (y[i] ?? 0);
    if (d) {
      return d;
    }
  }
  return 0;
}

export const newer = (a, b) => compare(a, b) > 0;
