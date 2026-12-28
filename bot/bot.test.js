import assert from "node:assert/strict";
import { beforeEach, test } from "node:test";
import { generateKeyPairSync, sign } from "node:crypto";
import bot, { Link, news, newer } from "./bot.js";
import { PANELS, card, shorter } from "./cards.js";
import { COMMANDS, HELP, KINDS, PINGS, PLUS } from "./texts.js";

const { publicKey, privateKey } = generateKeyPairSync("ed25519");
const PUBLIC_KEY = publicKey.export({ format: "der", type: "spki" }).subarray(-32).toString("hex");
const GUILD = "77";
const ROLE_LIST = [...PINGS, "Minecraft 1.21.11", "Minecraft 26.3"].map((name, i) => ({ name, id: String(100 + i), permissions: "0" }))
  .concat({ name: PLUS, id: "600", permissions: "0" }, { name: "Developer", id: "997", permissions: "8" }, { name: "Helper", id: "996", permissions: "17179869184" }, { name: "Moderator", id: "999", permissions: "8" }, { name: "Minecraft 1.0", id: "998", permissions: "8" });
const CHANNELS = ["announcements", "roles", "changelog", "older-versions", "bug-reports", "download", "welcome", "mod-log", "sneak-peeks", "how-to-install",
  "rules", "general", "help", "ideas", "faq", "start-here", "known-bugs", "presets", "screenshots", "transcripts"].map((name, i) => ({ name, id: String(200 + i) }));
const LINES = ["╭╴", "├╴", "╰╴", ""];

let calls, release, games, extra, wardrobe, refuse, watched, threads, keeper, written, club, clubSays, people;
const env = {
  PUBLIC_KEY, GUILD, APP: "55", DISCORD_TOKEN: "test-token",
  LINK: { idFromName: (name) => name, get: () => ({ fetch: async (url, options) =>
    new URL(url).pathname === "/now" ? Response.json(watched) : keeper.fetch(new Request(url, options)) }) },
  CLUB: { fetch: async (url, { body }) => {
    club.push(`${new URL(url).pathname} ${body}`);
    if (clubSays instanceof Error) throw clubSays;
    return new Response(null, { status: clubSays });
  } },
  WARDROBE: { fetch: async () => { if (wardrobe instanceof Error) throw wardrobe; return new Response("", { status: wardrobe }); } },
};

/** Stands in for Discord, GitHub and the gateway. */
let time = 1_800_000_000_000;
beforeEach(() => {
  calls = []; release = "0.9.0"; games = ["26.3", "1.21.11"]; extra = []; wardrobe = 200; refuse = () => null; watched = null; threads = {}; written = []; club = []; clubSays = 204; people = [];
  keeper = makeLink().link;
  // What the bot remembers for five minutes is old again for every test.
  time += 3_600_000;
  Date.now = () => time;
  Math.random = () => 0.5;
  globalThis.fetch = async (url, options = {}) => {
    const { pathname, host } = new URL(url);
    const call = { url: String(url), host, path: pathname, method: options.method ?? "GET", body: options.body instanceof FormData ? options.body : options.body && JSON.parse(options.body), headers: options.headers };
    calls.push(call);
    const no = refuse(call);
    if (no) return no;
    if (host.startsWith("gateway") || host.startsWith("resume")) {
      sockets.push(new Socket(host));
      return { status: 101, webSocket: sockets.at(-1) };
    }
    if (pathname.endsWith("/releases/latest")) {
      return new Response("", { status: 302, headers: { Location: `https://github.com/vinixy0132/Halation/releases/tag/v${release}` } });
    }
    if (host === "raw.githubusercontent.com") return new Response("Intro\n\n**New in 1.0.0**\n\n- One\n- Two\n\n**Good to know**\n\n- Three\n");
    if (pathname.includes("/expanded_assets/")) {
      return new Response(games.map((g) => `<a href="/vinixy0132/Halation/releases/download/v${release}/halation-mc${g}-${release}.jar" rel="nofollow">`).join("\n"));
    }
    const thread = /\/channels\/(9\d{3})$/.exec(pathname)?.[1];
    if (thread) {
      if (!threads[thread]) return Response.json({}, { status: 404 });
      if (call.method === "PATCH") Object.assign(threads[thread], call.body);
      if (call.method === "DELETE") { delete threads[thread]; return Response.json({}); }
      return Response.json({ id: thread, thread_metadata: threads[thread] });
    }
    if (pathname.endsWith("/threads")) {
      const id = String(9000 + Object.keys(threads).length);
      threads[id] = { archived: false, locked: false };
      return Response.json({ id });
    }
    if (host === "cdn.test") return new Response("picture");
    if (pathname.endsWith("/roles") && call.method === "GET") return Response.json([...ROLE_LIST, ...extra]);
    if (pathname.endsWith("/roles")) { extra.push({ ...call.body, id: String(500 + extra.length) }); return Response.json(extra.at(-1)); }
    if (/\/channels\/9\d{3}\/messages$/.test(pathname) && call.method === "GET") {
      const { searchParams: ask } = new URL(url);
      const from = written.findIndex((m) => m.id === ask.get("before")) + 1;
      return Response.json(written.slice(from, from + Number(ask.get("limit"))));
    }
    if (pathname.endsWith("/members")) {
      const from = people.findIndex((p) => p.user.id === new URL(url).searchParams.get("after")) + 1;
      return Response.json(people.slice(from, from + 1000));
    }
    if (pathname.endsWith("/emojis")) return Response.json([{ id: "31", name: "download" }]);
    if (pathname.endsWith("/channels")) return Response.json(CHANNELS.map((c, i) => ({ ...c, name: LINES[i % 4] + c.name })));
    if (call.method === "PUT" && /\/(thread-)?members\//.test(pathname) || call.method === "DELETE") return new Response(null, { status: 204 });
    return Response.json({ id: "4242" });
  };
});

const later = [];
function send(body, { bad, time = "1800000000" } = {}) {
  const text = JSON.stringify(body);
  const signature = bad ?? sign(null, Buffer.from(time + text), privateKey).toString("hex");
  return bot.fetch(new Request("https://bot/", { method: "POST", body: text, headers: { "X-Signature-Ed25519": signature, "X-Signature-Timestamp": time } }), env,
    { waitUntil: (p) => later.push(p) });
}
const at = (name) => CHANNELS.find((c) => c.name === name).id;
const said = (name, method = "POST") => calls.filter((c) => c.method === method && c.path.startsWith(`/api/v10/channels/${at(name)}/messages`)).map((c) => c.body);

/** Everything Discord checks on a designed message. Gives back its words. */
function checked(message) {
  assert.equal(message.flags & 32768, 32768);
  assert.ok(!message.content && !message.embeds);
  let parts = 0;
  const words = [];
  const walk = (c, inside) => {
    parts++;
    assert.ok({ 0: [17, 10], 17: [1, 9, 10, 12, 14, 24], 24: [10] }[inside].includes(c.type), `${c.type} in ${inside}`);
    if (c.type === 10) { assert.ok(c.content.trim()); words.push(c.content); }
    if (c.type === 1) {
      assert.ok(c.components.length >= 1 && c.components.length <= 5);
      c.components.forEach(button);
    }
    if (c.type === 9) {
      assert.ok(c.components.length >= 1 && c.components.length <= 3);
      c.components.forEach((t) => walk(t, 24));
      if (c.accessory.type === 2) button(c.accessory); else { parts++; assert.match(c.accessory.media.url, /^https:/); }
    }
    if (c.type === 12) { assert.ok(c.items.length >= 1 && c.items.length <= 10); c.items.forEach((i) => assert.match(i.media.url, /^(https|attachment):/)); }
    if (c.type === 17) c.components.forEach((t) => walk(t, 17));
    if (c.type === 24) {
      assert.ok(c.items.length >= 1 && c.items.length <= 10);
      for (const { label, components } of c.items) { assert.ok(label.length <= 100); words.push(label); components.forEach((t) => walk(t, 24)); }
    }
  };
  const button = (b) => {
    parts++;
    assert.ok(b.type === 2 && b.label.length <= 80 && (b.style === 5 ? b.url.startsWith("https://") : b.custom_id.length <= 100));
    words.push(`[${b.label}](${b.url ?? b.custom_id})`);
  };
  message.components.forEach((c) => walk(c, 0));
  const all = words.join("\n");
  assert.ok(parts <= 40, `${parts} parts`);
  assert.ok(all.length <= 4000, `${all.length} letters`);
  assert.ok(!/\{#?[a-z-]+\}|channels\/77[)"]|undefined/.test(all), all);
  return all;
}

const command = async (name, options) => (await (await send({ type: 2, guild_id: GUILD, data: { name, options } })).json()).data;
const click = async (name, have = []) => (await (await send({ type: 3, guild_id: GUILD, data: { custom_id: `role:${name}` }, member: { user: { id: "9" }, roles: have } })).json()).data;

test("answers Discord's check and turns away what is not signed", async () => {
  assert.deepEqual(await (await send({ type: 1 })).json(), { type: 1 });
  for (const bad of ["", "zz", "00".repeat(64), "00".repeat(63)]) {
    assert.equal((await send({ type: 1 }, { bad })).status, 401);
  }
  assert.equal((await bot.fetch(new Request("https://bot/", { method: "POST", body: "{}" }), env)).status, 401);
  assert.equal((await bot.fetch(new Request("https://bot/"), env)).status, 404);
  assert.equal(calls.length, 0);
});

test("every command has an answer that Discord takes and that pings nobody", async () => {
  for (const { name, options } of COMMANDS.filter((c) => !["post", "ticket", "greet", "link", "unlink"].includes(c.name))) {
    for (const { value } of options?.[0].choices ?? [{}]) {
      const data = await command(name, value && [{ name: "topic", value }]);
      if (name === "invite") {
        assert.match(data.content, /^https:\/\/discord\.gg\//);
      } else {
        checked(data);
        assert.deepEqual(data.allowed_mentions, { parse: [] });
      }
    }
  }
  assert.equal((await command("nonsense")).flags, 64);
  assert.ok(Object.keys(HELP).length <= 25);
});

test("download leads to the files of the newest version", async () => {
  release = "1.2.3";
  const words = checked(await command("download"));
  assert.match(words, /Halation 1\.2\.3/);
  assert.ok(words.indexOf("/v1.2.3/halation-mc1.21.11-1.2.3.jar)") < words.indexOf("/v1.2.3/halation-mc26.3-1.2.3.jar)"));
  release = "nothing"; time += 3_600_000;
  assert.match(checked(await command("download")), /does not answer/);
  // GitHub is still gone, but the watching object knows.
  watched = { version: "1.2.4", games: ["26.3"] };
  assert.match(checked(await command("download")), /v1\.2\.4\/halation-mc26\.3-1\.2\.4\.jar/);
});

test("many Minecraft versions fit, in the right order", async () => {
  games = ["26.3", "1.21.4", "1.21.11", "1.20.1", "26.1", "1.21.1", "1.8.9"];
  const data = await command("download");
  const found = [...checked(data).matchAll(/\[Minecraft ([\d.]+)\]/g)].map((m) => m[1]);
  assert.deepEqual(found, ["1.8.9", "1.20.1", "1.21.1", "1.21.4", "1.21.11", "26.1", "26.3"]);
  assert.deepEqual(data.components[0].components.find((c) => c.type === 1).components[0].emoji, { id: "31", name: "download" });
});

test("status tells a busy server from one that is down", async () => {
  assert.match(checked(await command("status")), /\*\*up\*\*/);
  wardrobe = 429;
  assert.match(checked(await command("status")), /\*\*up\*\*/);
  for (wardrobe of [500, new Error("gone")]) {
    assert.match(checked(await command("status")), /\*\*down\*\*/);
  }
});

test("buttons give and take only roles without rights", async () => {
  assert.match((await click("Update pings")).content, /now have/);
  assert.deepEqual([calls.at(-1).method, calls.at(-1).path], ["PUT", "/api/v10/guilds/77/members/9/roles/100"]);
  const off = await click("Update pings", ["100"]);
  assert.match(off.content, /is off/);
  assert.equal(off.flags & 64, 64);
  assert.equal(calls.at(-1).method, "DELETE");
  const before = calls.length;
  for (const no of ["Moderator", "Minecraft 1.0"]) {
    assert.match((await click(no)).content, /can't give/);
  }
  assert.equal(calls.length, before);
  refuse = ({ method }) => method === "PUT" && new Response("", { status: 403 });
  assert.match((await click("Update pings")).content, /did not work/);
});

const person = (id, name, permissions = "0") => ({ user: { id, username: name.toLowerCase(), global_name: name }, roles: [], permissions });
const ANN = person("9", "Ann_[x]");
const ask = async (body) => {
  const data = await (await send({ guild_id: GUILD, token: "abc", member: ANN, ...body })).json();
  await Promise.all(later);
  return data;
};
const press = (member = ANN) => ask({ type: 3, member, data: { custom_id: "ticket" } });
const fillIn = (kind = "crash", text = "It closes when I join", versions = "", member = ANN) => ask({ type: 5, member, data: { custom_id: "ticket", components: [
  { type: 18, component: { type: 3, custom_id: "kind", values: [kind] } }, { type: 18, component: { type: 4, custom_id: "text", value: text } },
  { type: 18, component: { type: 4, custom_id: "versions", value: versions } }] } });
const told = () => calls.filter((c) => c.path === "/api/v10/webhooks/55/abc/messages/@original").at(-1).body.content;
const inTicket = (id) => calls.filter((c) => c.method === "POST" && c.path === `/api/v10/channels/${id}/messages`).map((c) => c.body);

test("the form for a ticket is one Discord takes, from the button and from the command", async () => {
  const { type, data } = await press();
  assert.equal(type, 9);
  assert.ok(data.title.length <= 45 && data.components.length <= 5);
  for (const { type, label, description = "", component } of data.components) {
    assert.ok(type === 18 && label.length <= 45 && description.length <= 100 && (component.placeholder ?? "").length <= 100);
    assert.ok([3, 4].includes(component.type));
  }
  assert.ok(data.components[0].component.options.every((o) => o.label.length <= 100 && KINDS[o.value]));
  assert.deepEqual(await ask({ type: 2, data: { name: "ticket" } }), { type, data });
});

test("a ticket is a private thread with the person in it, and only the team hears of it", async () => {
  assert.deepEqual(await fillIn("crash", "It [closes](http://bad.test) at {rules}\n@everyone", "1.21.11"), { type: 5, data: { flags: 64 } });
  const made = calls.find((c) => c.path === `/api/v10/channels/${at("help")}/threads`).body;
  assert.deepEqual(made, { name: "ticket 1 Annx", type: 12, invitable: false, auto_archive_duration: 10080 });
  assert.ok(calls.some((c) => c.method === "PUT" && c.path === "/api/v10/channels/9000/thread-members/9"));
  const [message] = inTicket("9000");
  assert.deepEqual(message.allowed_mentions, { users: ["9"], roles: ["997", "996", "999"] });
  // What the person wrote stays as it is, apart from links that hide where they lead.
  assert.equal(message.components[0].components[1].content, ">>> It [closes] (http://bad.test) at {rules}\n@everyone");
  assert.equal(message.components[0].components[2].content, "-# 1.21.11");
  assert.match(message.components[1].content, /^<@9> <@&997>/);
  assert.match(told(), /open: <#9000>/);
  const [log] = said("mod-log");
  assert.equal(log.content, `[Ticket 1](https://discord.com/channels/${GUILD}/9000) from **Annx**: The game crashes.`);
  assert.deepEqual(log.allowed_mentions, { parse: [] });
  for (const kind of Object.keys(KINDS)) {
    threads["9000"].archived = true;
    await fillIn(kind, "x".repeat(1200), "y".repeat(100));
    checked(inTicket(`${9000 + Object.keys(threads).length - 1}`)[0]);
  }
  assert.ok(COMMANDS.some((c) => c.name === "ticket"));
});

test("one open ticket for each person", async () => {
  await fillIn();
  assert.match((await press()).data.content, /already have a ticket: <#9000>/);
  await fillIn();
  assert.match(told(), /already have a ticket/);
  assert.equal(Object.keys(threads).length, 1);
  assert.equal((await press(person("10", "Ben"))).type, 9);
  // Closed by hand, left alone for a week or deleted: a new one may be opened.
  threads["9000"].archived = true;
  assert.equal((await press()).type, 9);
  delete threads["9000"];
  assert.equal((await press()).type, 9);
});

const end = (member, archived = false, id = "close:9:crash") => ask({ type: 3, member, channel_id: "9000", channel: { name: "ticket 1 Annx", thread_metadata: { archived } }, data: { custom_id: id } });

test("the person and the team can close a ticket, nobody else", async () => {
  await fillIn();
  assert.match((await end(person("10", "Ben"))).data.content, /Only the team/);
  assert.equal(threads["9000"].archived, false);
  for (const who of [person("12", "Cat", "8"), person("11", "Dan", String(1n << 34n)), ANN]) {
    threads["9000"] = { archived: false };
    assert.deepEqual(await end(who), { type: 5 });
    assert.deepEqual(threads["9000"], { archived: true, locked: true });
    const [word, shut] = calls.filter((c) => c.method === "PATCH").slice(-2);
    assert.match(word.body.content, /^Closed by/);
    assert.equal(shut.path, "/api/v10/channels/9000");
  }
  assert.equal(said("mod-log").at(-1).content, `**Annx** closed [ticket 1 Annx](https://discord.com/channels/${GUILD}/9000).`);
  assert.equal(await keeper.store.get("ticket 9"), undefined);
  assert.match((await end(ANN, true)).data.content, /closed already/);
});

const line = (id, more) => ({ id: String(id), type: 0, timestamp: "2026-12-27T10:30:15.123000+00:00", author: { id: "9", username: "ann_x", global_name: "Ann" }, content: "", ...more });

test("a closed ticket leaves a transcript for the team that pings nobody", async () => {
  await fillIn("crash", "It closes", "1.21.11");
  const opening = { ...inTicket("9000")[0], content: "" };
  written = [
    line(6, { content: "Closed by **Dan**." }),
    line(5, { attachments: [{ filename: "crash.txt" }], content: "" }),
    line(4, { type: 6 }),
    line(3, { content: "<@9> try <a:wave:123> this, <@55>", edited_timestamp: "2026-12-27T10:40:00+00:00", mentions: [{ id: "9", username: "ann_x", global_name: "Ann" }] }),
    line(2, {}),
    line(1, { ...opening, author: { id: "55", username: "Halation" } }),
  ];
  assert.match(opening.components[0].components.at(-1).components[0].custom_id, /^close:9:crash$/);
  await end(person("11", "Dan", "8"));
  const [form] = said("transcripts");
  const { content, allowed_mentions: pings } = JSON.parse(form.get("payload_json"));
  assert.match(content, /^\[ticket 1 Annx\]\(https:\/\/discord\.com\/channels\/77\/9000\) from <@9>: The game crashes\n-# 5 messages, closed by <@11> <t:\d+:f>/);
  assert.deepEqual(pings, { parse: [] });
  assert.equal(form.get("files[0]").name, "ticket-1.txt");
  const text = await form.get("files[0]").text();
  assert.ok(text.startsWith("ticket 1 Annx: The game crashes\nAll times are UTC.\n\n[2026-12-27 10:30] Halation\nTicket 1\n"), text);
  assert.ok(text.includes("\nIt closes\n1.21.11\n"), text);
  assert.ok(text.includes("[2026-12-27 10:30] Ann (edited)\n@Ann try :wave: this, <@55>\n"), text);
  assert.ok(text.includes("Ann\n[nothing that can be shown as text]\n") && text.includes("Ann\n[file: crash.txt]\n"), text);
  assert.ok(text.indexOf("It closes") < text.indexOf("try :wave:") && text.endsWith("Closed by Dan.\n"));
});

test("a long ticket is written down whole", async () => {
  await fillIn();
  written = Array.from({ length: 250 }, (_, i) => line(1000 - i, { content: `line ${1000 - i}` }));
  await end(ANN);
  const text = await said("transcripts")[0].get("files[0]").text();
  assert.deepEqual([...text.matchAll(/^line (\d+)$/gm)].map((m) => Number(m[1])), Array.from({ length: 250 }, (_, i) => 751 + i));
  assert.equal(calls.filter((c) => c.method === "GET" && c.path.endsWith("/9000/messages")).length, 3);
});

test("a ticket closes without a transcript when that fails, and the team hears of it", async () => {
  await fillIn();
  refuse = ({ method, path }) => method === "POST" && path.includes(`/${at("transcripts")}/`) && Response.json({}, { status: 403 });
  await end(ANN, false, "close:9");
  assert.equal(threads["9000"].locked, true);
  assert.match(told(), /^Closed by/);
  assert.match(said("mod-log").at(-1).content, /closed \[ticket 1 Annx\].*transcript did not work/);
});

test("the team can greet someone by hand", async () => {
  const greet = () => ask({ type: 2, data: { name: "greet", options: [{ name: "who", value: "10" }], resolved: { users: { 10: { id: "10", username: "ben", avatar: "abc" } } } } });
  assert.deepEqual(await greet(), { type: 5, data: { flags: 64 } });
  assert.match(checked(said("welcome")[0]), /Welcome, <@10>/);
  assert.deepEqual(said("welcome")[0].allowed_mentions, { users: ["10"] });
  assert.match(told(), /\*\*ben\*\* was greeted/);
  refuse = ({ method, path }) => method === "POST" && path.includes(`/${at("welcome")}/`) && Response.json({}, { status: 403 });
  await greet();
  assert.match(told(), /nobody was greeted/);
  assert.equal(COMMANDS.find((c) => c.name === "greet").default_member_permissions, "0");
});

test("a ticket that fails halfway leaves nothing behind and says so", async () => {
  refuse = ({ method, path }) => method === "POST" && path === "/api/v10/channels/9000/messages" && Response.json({}, { status: 500 });
  await fillIn();
  assert.match(told(), /no ticket was opened/);
  assert.deepEqual(threads, {});
  assert.equal(said("mod-log").length, 0);
  refuse = ({ method, path }) => path === "/api/v10/channels/9000" && method === "PATCH" && Response.json({}, { status: 403 });
  await fillIn();
  assert.match(told(), /ticket is open/);
  await ask({ type: 3, channel_id: "9000", data: { custom_id: "close:9" } });
  assert.match(told(), /still open/);
  assert.equal(await keeper.store.get("ticket 9"), "9000");
});

test("does nothing on another server", async () => {
  const reply = await (await send({ type: 2, guild_id: "1", data: { name: "download" } })).json();
  assert.match(reply.data.content, /only work on/);
});

test("the team posts with a picture and a ping", async () => {
  const ask = (more, size, type = "image/png") => send({ type: 2, guild_id: GUILD, token: "abc", data: { name: "post", options: [{ name: "where", value: "sneak-peeks" }, { name: "text", value: "New\\nhat" }, ...more],
    resolved: size && { attachments: { 7: { url: "https://cdn.test/a.png", filename: "my hat.png", content_type: type, size } } } } });
  const picture = { name: "picture", value: "7" };
  const answer = () => calls.at(-1).body.content;
  assert.deepEqual(await (await ask([picture, { name: "ping", value: true }], 100)).json(), { type: 5, data: { flags: 64 } });
  await Promise.all(later);
  const [form] = said("sneak-peeks");
  const message = JSON.parse(form.get("payload_json"));
  assert.match(checked(message), /^New\nhat\n<@&101>$/);
  assert.equal(message.components[0].components[1].items[0].media.url, "attachment://picture.png");
  assert.equal(form.get("files[0]").name, "picture.png");
  assert.deepEqual(message.allowed_mentions, { roles: ["101"] });
  assert.equal(await form.get("files[0]").text(), "picture");
  assert.equal(calls.find((c) => c.body === form).headers["Content-Type"], undefined);
  assert.match(answer(), new RegExp(`channels/77/${at("sneak-peeks")}/4242`));
  for (const [size, type, why] of [[11 * 1024 * 1024, "image/png", /10 MB/], [100, "application/zip", /Only pictures/]]) {
    await ask([picture], size, type);
    await Promise.all(later);
    assert.match(answer(), why);
  }
  assert.equal(said("sneak-peeks").length, 1);
  await ask([]);
  await Promise.all(later);
  assert.equal(checked(said("sneak-peeks")[1]), "New\nhat");
  assert.deepEqual(said("sneak-peeks")[1].allowed_mentions, { roles: [] });
  assert.equal(COMMANDS.find((c) => c.name === "post").default_member_permissions, "0");
});

class Socket {
  constructor(host) { this.host = host; this.sent = []; this.on = {}; }
  accept() { this.open = true; }
  addEventListener(name, run) { this.on[name] = run; }
  send(text) { this.sent.push(JSON.parse(text)); }
  close(code) { this.closedWith = code; }
  async get(op, d = null, more = {}) { this.on.message({ data: JSON.stringify({ op, d, s: null, t: null, ...more }) }); await settle(); }
  async lose(code) { this.on.close({ code }); await settle(); }
}
let sockets = [];
const settle = async () => { for (let i = 0; i < 20; i++) await new Promise((go) => setImmediate(go)); };

function makeLink(more = {}) {
  sockets = [];
  const kept = new Map(Object.entries({ version: "0.9.0", ...more }));
  const store = {
    alarm: null, kept,
    get: async (k) => kept.get(k), put: async (k, v) => void kept.set(k, v), delete: async (k) => kept.delete(k),
    setAlarm: async (t) => { store.alarm = t; }, getAlarm: async () => store.alarm, deleteAlarm: async () => { store.alarm = null; },
  };
  return { store, link: new Link({ storage: store, waitUntil: (p) => p.catch((e) => { throw e; }) }, env) };
}
async function online(more) {
  const made = makeLink(more);
  await made.link.fetch("https://link/wake");
  const socket = sockets.at(-1);
  await socket.get(10, { heartbeat_interval: 40_000 });
  return { ...made, socket };
}
const ready = (socket) => socket.get(0, { session_id: "abc", resume_gateway_url: "wss://resume.example" }, { s: 1, t: "READY" });

test("signs in, shows itself online and keeps the connection alive", async () => {
  const { link, store, socket } = await online();
  assert.equal(socket.sent[0].op, 2);
  assert.equal(socket.sent[0].d.intents, 2);
  assert.deepEqual([socket.sent[0].d.presence.status, socket.sent[0].d.presence.activities[0].name], ["online", "Minecraft with Halation"]);
  assert.equal(socket.sent[0].d.presence.activities[0].state, "0.9.0 for 1.21.11 to 26.3");
  assert.equal(store.alarm, time + 20_000);
  await ready(socket);
  await link.alarm();
  assert.deepEqual(socket.sent.at(-1), { op: 1, d: 1 });
  await socket.get(11);
  await link.alarm();
  assert.equal(sockets.length, 1);
  assert.equal(store.alarm, time + 40_000);
});

test("picks up the old connection when an answer is missing", async () => {
  const { link, socket } = await online();
  await ready(socket);
  await link.alarm();
  await link.alarm();
  assert.equal(socket.closedWith, 4000);
  assert.equal(sockets.length, 2);
  assert.equal(sockets[1].host, "resume.example");
  await sockets[1].get(10, { heartbeat_interval: 40_000 });
  assert.deepEqual(sockets[1].sent[0], { op: 6, d: { token: "test-token", session_id: "abc", seq: 1 } });
});

test("signs in anew when Discord has forgotten the session", async () => {
  const { link, store, socket } = await online();
  await ready(socket);
  await socket.get(9, false);
  assert.equal(store.kept.has("session"), false);
  await link.alarm();
  await sockets[1].get(10, { heartbeat_interval: 40_000 });
  assert.equal(sockets[1].sent[0].op, 2);
  await link.alarm();
  assert.equal(store.kept.has("session"), false);
});

test("a new copy after an upload picks the connection up", async () => {
  const { store } = await online({ session: { id: "old", url: "wss://resume.example", last: 7 } });
  assert.equal(sockets[0].sent[0].op, 6);
  assert.ok(store.alarm);
});

test("rests when the token is refused, until there is another one", async () => {
  const { link, store, socket } = await online();
  await socket.lose(4004);
  assert.equal(store.alarm, null);
  await link.fetch("https://link/wake");
  const again = new Link({ storage: store, waitUntil() {} }, env);
  await again.fetch("https://link/wake");
  assert.equal(sockets.length, 1);
  assert.ok(!JSON.stringify([...store.kept]).includes("test-token"));
  await new Link({ storage: store, waitUntil() {} }, { ...env, DISCORD_TOKEN: "another" }).fetch("https://link/wake");
  assert.equal(sockets.length, 2);
});

test("waits longer after each failure and never sleeps for good", async () => {
  const { link, store } = makeLink();
  refuse = ({ host }) => host.startsWith("gateway") && new Response("", { status: 500 });
  const waits = [];
  for (let i = 0; i < 12; i++) {
    await link.alarm();
    waits.push(store.alarm - time);
  }
  assert.deepEqual(waits.slice(0, 3), [2000, 4000, 8000]);
  assert.equal(waits.at(-1), 300_000);
});

test("without a token it stays quiet", async () => {
  const { store } = makeLink();
  await new Link({ storage: store, waitUntil() {} }, { ...env, DISCORD_TOKEN: undefined }).fetch("https://link/wake");
  assert.equal(calls.length, 0);
});

const talk = () => calls.filter((c) => c.host === "discord.com" && c.method !== "GET").map((c) => `${c.method} ${c.path.replace("/api/v10", "")}`);
const turn = async (link) => { time += 3_600_000; await link.chores(); };

test("sets up commands and every panel once, and changes them when something is new", async () => {
  const { link, store } = await online();
  await turn(link);
  const names = Object.keys(PANELS);
  assert.deepEqual(talk(), ["PUT /applications/55/guilds/77/commands", "PATCH /users/@me", "PATCH /applications/@me", ...names.map((n) => `POST /channels/${at(n)}/messages`)]);
  for (const name of names) {
    checked(said(name)[0]);
    assert.deepEqual(said(name)[0].allowed_mentions, { parse: [] });
  }
  assert.match(calls.find((c) => c.host === "discord.com").headers["User-Agent"], /^DiscordBot \(/);
  assert.match(checked(said("roles")[0]), /\[Update pings\]\(role:Update pings\)[^]*\[Minecraft 26\.3\]\(role:Minecraft 26\.3\)/);
  const before = talk().length;
  await turn(link);
  assert.equal(talk().length, before);
  // A new Minecraft version: a role for it, and both posts change.
  games.push("1.21.4");
  await turn(link);
  await turn(link);
  assert.deepEqual(talk().slice(before), ["POST /guilds/77/roles", `PATCH /channels/${at("roles")}/messages/4242`, `PATCH /channels/${at("download")}/messages/4242`]);
  assert.deepEqual(extra.map((r) => [r.name, r.permissions]), [["Minecraft 1.21.4", "0"]]);
  // A post from before the designed ones still has a text, and that has to go.
  assert.equal(said("roles", "PATCH")[0].content, null);
  // Somebody deleted the post by hand.
  refuse = ({ method }) => method === "PATCH" && new Response("", { status: 404 });
  store.kept.set("post roles", { ...store.kept.get("post roles"), words: "" });
  await turn(link);
  assert.equal(talk().at(-1), `POST /channels/${at("roles")}/messages`);
});

test("one channel that is missing does not stop the others", async () => {
  const { link } = await online();
  refuse = ({ method, path }) => method === "POST" && path.includes(`/${at("rules")}/`) && new Response("", { status: 403 });
  await turn(link);
  assert.equal(said("faq").length, 1);
  refuse = () => null;
  await turn(link);
  assert.equal(said("rules").length, 2);
});

test("tells about a new version once and pings only the role for it", async () => {
  const { link, store } = await online();
  await turn(link);
  const news = () => said("announcements");
  release = "1.0.0";
  await turn(link);
  assert.equal(news().length, 0);
  await turn(link);
  assert.equal(news().length, 1);
  const words = checked(news()[0]);
  assert.match(words, /1\.0\.0 is out\n- One\n- Two\n/);
  assert.match(words, /<@&100>$/);
  assert.ok(!words.includes("Three"));
  assert.deepEqual(news()[0].allowed_mentions, { roles: ["100"] });
  assert.deepEqual(await (await link.fetch("https://link/now")).json(), { version: "1.0.0", games: ["1.21.11", "26.3"] });
  const log = said("changelog", "PATCH")[0].components[0].components.find((c) => c.type === 24).items;
  assert.deepEqual(log.map((i) => [i.label, i.expanded]), [["1.0.0", true], ["0.9.0", false], ["0.8.0", false], ["0.7.0", false]]);
  assert.match(log[0].description, /^\d+ \w+ \d{4}$/);
  assert.match(checked(said("download", "PATCH")[0]), /v1\.0\.0/);
  await turn(link);
  await turn(link);
  release = "0.9.0";
  await turn(link);
  await turn(link);
  assert.equal(news().length, 1);
  assert.equal(store.kept.get("log").length, 4);
});

test("the changelog never gets too long for one message", () => {
  const log = shorter(Array.from({ length: 30 }, (_, i) => ({ version: `1.${30 - i}.0`, day: "1 May 2027", notes: "- A line of the notes\n".repeat(30) })));
  assert.equal(log[0].version, "1.30.0");
  assert.ok(log.length >= 4 && log.length <= 10);
  checked(card(PANELS.changelog({ log })));
});

test("waits until all files are uploaded, and never pings twice", async () => {
  const { link } = await online();
  await turn(link);
  release = "1.0.0"; games = ["26.3"];
  await turn(link);
  games = ["26.3", "1.21.11"];
  await turn(link);
  assert.equal(said("announcements").length, 0);
  refuse = ({ method, path }) => method === "POST" && path.includes(`/${at("announcements")}/`) && new Response("", { status: 500 });
  await turn(link);
  await turn(link);
  await turn(link);
  assert.equal(said("announcements").length, 1);
});

test("greets a new member once and tells the team", async () => {
  const { socket, store } = await online();
  await ready(socket);
  const user = { id: "1586564609492652154", username: "some_one", global_name: "So**me** [x](y)", avatar: null };
  await socket.get(0, { guild_id: GUILD, user }, { s: 2, t: "GUILD_MEMBER_ADD" });
  assert.equal(store.kept.get("session").last, 2);
  const [hello] = said("welcome");
  assert.match(checked(hello), new RegExp(`^## Welcome, <@${user.id}>[^]*\\[Get the mod\\]`));
  assert.deepEqual(hello.allowed_mentions, { users: [user.id] });
  assert.match(hello.components[0].components[0].accessory.media.url, /embed\/avatars\/[0-5]\.png$/);
  assert.match(said("mod-log")[0].content, /^\*\*Some xy\*\* \(some\\_one\) joined\. Account made <t:1798\d{6}:R>/);
  await socket.get(0, { guild_id: GUILD, user }, { s: 3, t: "GUILD_MEMBER_REMOVE" });
  await socket.get(0, { guild_id: GUILD, user: { ...user, bot: true } }, { s: 4, t: "GUILD_MEMBER_ADD" });
  await socket.get(0, { guild_id: "1", user }, { s: 5, t: "GUILD_MEMBER_ADD" });
  assert.equal(said("welcome").length, 1);
  assert.deepEqual(said("mod-log").map((m) => / (joined|left)\./.exec(m.content)[1]), ["joined", "left", "joined"]);
  refuse = ({ method, path }) => method === "POST" && path.includes(`/${at("welcome")}/`) && Response.json({}, { status: 403 });
  await socket.get(0, { guild_id: GUILD, user }, { s: 6, t: "GUILD_MEMBER_ADD" });
  assert.equal(said("mod-log").length, 4);
});

test("long notes are cut at a line, versions are compared as numbers", () => {
  const long = news(`**New in 2.0.0**\n\n${"- A line of the notes\n".repeat(200)}`);
  assert.ok(long.length <= 1300 && long.endsWith("notes"));
  assert.equal(news("nothing here"), "");
  assert.ok(newer("0.10.0", "0.9.9") && !newer("0.9.0", "0.9.0") && !newer("0.8.9", "0.9.0"));
});

const LEA = "1586564609492652155";
const typed = async (name, code, have = []) => (await (await send({
  type: 2, guild_id: GUILD, data: { name, options: code && [{ name: "code", value: code }] }, member: { user: { id: LEA }, roles: have },
})).json()).data;

test("a code links the accounts and says whether the person has Halation Plus", async () => {
  keeper = makeLink({ plus: "600" }).link;
  const yes = await typed("link", " abcd-efgh ", ["1", "600"]);
  assert.match(yes.content, /^Linked\. You have/);
  assert.equal(yes.flags, 64);
  assert.match((await typed("link", "ABCDEFGH", ["1"])).content, /^Linked\. You don't have/);
  assert.deepEqual(club, [`/club/link ${LEA} ABCDEFGH 1`, `/club/link ${LEA} ABCDEFGH 0`]);
  for (const [status, words] of [[404, /does not work/], [429, /too many/], [500, /did not work/], [new Error("away"), /did not work/]]) {
    clubSays = status;
    assert.match((await typed("link", "ABCDEFGH", ["600"])).content, words);
  }
  clubSays = 204;
  assert.match((await typed("unlink")).content, /not linked any more/);
  assert.equal(club.at(-1), `/club/unlink ${LEA}`);
  clubSays = 404;
  assert.match((await typed("unlink")).content, /was not linked/);
});

test("without the role on the server nobody has Halation Plus", async () => {
  assert.match((await typed("link", "ABCDEFGH", ["600"])).content, /You don't have/);
  assert.deepEqual(club, [`/club/link ${LEA} ABCDEFGH 0`]);
});

test("the bot never hands out Halation Plus itself", async () => {
  assert.match((await click(PLUS)).content, /can't give you/);
  assert.ok(!calls.some((c) => c.path.includes("/members/")));
});

test("getting and losing the role reaches the cosmetics server once each", async () => {
  const { socket } = await online({ plus: "600" });
  await ready(socket);
  const change = (roles, s, guild_id = GUILD) => socket.get(0, { guild_id, user: { id: LEA }, roles }, { s, t: "GUILD_MEMBER_UPDATE" });
  await change(["1"], 2);
  await change(["1", "600"], 3);
  await change(["1", "600", "2"], 4);
  await change([], 5);
  await change(["600"], 6, "1");
  assert.deepEqual(club.filter((c) => c.startsWith("/club/member ")), [`/club/member ${LEA} 0`, `/club/member ${LEA} 1`, `/club/member ${LEA} 0`]);
  clubSays = 500;
  await change(["600"], 7);
  clubSays = 204;
  await change(["600"], 8);
  assert.equal(club.at(-1), `/club/member ${LEA} 1`, "told again after it failed");
});

test("someone who leaves is unlinked", async () => {
  const { socket } = await online({ plus: "600" });
  await ready(socket);
  await socket.get(0, { guild_id: GUILD, user: { id: LEA, username: "lea", global_name: "Lea", avatar: null } }, { s: 2, t: "GUILD_MEMBER_REMOVE" });
  assert.ok(club.includes(`/club/unlink ${LEA}`));
});

test("the whole list goes out at the start and every half hour, page by page", async () => {
  people = Array.from({ length: 1500 }, (_, i) => ({ user: { id: String(10n ** 17n + BigInt(i)) }, roles: i % 700 === 0 ? ["600"] : [] }));
  const { link } = await online();
  const lists = () => club.filter((c) => c.startsWith("/club/members"));
  await turn(link);
  assert.deepEqual(lists(), ["/club/members 100000000000000000 100000000000000700 100000000000001400"]);
  time += 20 * 60_000;
  await link.chores();
  assert.equal(lists().length, 1);
  people[0].roles = [];
  await turn(link);
  assert.deepEqual(lists().slice(1), ["/club/members 100000000000000700 100000000000001400"]);
  refuse = ({ path }) => path.endsWith("/members") && Response.json({}, { status: 500 });
  await turn(link);
  assert.equal(lists().length, 2, "no list is better than half a list");
});

test("the role is made when it is missing, and known by its id under any name", async () => {
  const role = ROLE_LIST.find((r) => r.name === PLUS);
  role.name = "Supporter";
  try {
    const made = await online();
    await turn(made.link);
    assert.deepEqual(extra.map((r) => [r.name, r.permissions]), [[PLUS, "0"]]);
    assert.equal(made.store.kept.get("plus"), extra[0].id);
    for (let round = 0; round < 2; round++) {
      time += 121_000;
      await made.link.chores();
    }
    assert.equal(extra.length, 1, "a list from before the role does not make it again");
    extra = [];
    const known = await online({ plus: "600" });
    await turn(known.link);
    assert.equal(known.store.kept.get("plus"), "600");
    assert.equal(extra.length, 0);
  } finally {
    role.name = PLUS;
  }
});

test("dresses its profile once, and leaves it alone for an hour when Discord says no", async () => {
  const dressed = () => calls.filter((c) => c.method === "PATCH" && /\/(users|applications)\/@me$/.test(c.path));
  refuse = ({ method, path }) => method === "PATCH" && path.endsWith("/users/@me") && Response.json({}, { status: 400 });
  const { link } = makeLink();
  await link.look({ version: release, games }, release);
  await link.look({ version: release, games }, release);
  assert.equal(dressed().length, 1);
  refuse = () => null;
  time += 3_600_000;
  await link.look({ version: release, games }, release);
  await link.look({ version: release, games }, release);
  const [, face, about] = dressed();
  assert.equal(dressed().length, 3);
  assert.match(face.body.banner, /^data:image\/png;base64,[A-Za-z0-9+/]+=*$/);
  assert.match(about.body.description, /\/download/);
  assert.ok(about.body.description.length <= 400);
});
