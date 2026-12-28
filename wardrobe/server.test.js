// node --test server.test.js : the server without Cloudflare, with a key of its own in place of Mojang's
import assert from "node:assert/strict";
import { createSign, generateKeyPairSync } from "node:crypto";
import { DatabaseSync } from "node:sqlite";
import { test } from "node:test";
import { KEYS } from "./mojang.js";
import { PLUS, plain } from "./plus.js";
import worker, { Wardrobe, club } from "./server.js";

const ANNA = "ab" + "1".repeat(30);
const BEN = "ab" + "2".repeat(30);
const DAY = 24 * 60 * 60_000;
let time = Date.UTC(2026, 11, 27, 12);

const pair = (size) => generateKeyPairSync("rsa", { modulusLength: size });
const spki = (keys) => keys.publicKey.export({ type: "spki", format: "der" });
const mojang = pair(4096);
const older = pair(4096);

/** What the game sends to sign in. Mojang signs the id, the time and the key, the player signs the greeting. */
function proof(who, hello, { signer = mojang, until = time + 2 * DAY, own = pair(2048), hand = own, say = `halation wardrobe ${hello}` } = {}) {
  const date = Buffer.alloc(8);
  date.writeBigInt64BE(BigInt(until));
  const card = createSign("sha1").update(Buffer.concat([Buffer.from(who, "hex"), date, spki(own)])).sign(signer.privateKey, "base64");
  return [who, until, spki(own).toString("base64"), card, hello, createSign("sha256").update(say).sign(hand.privateKey, "base64")].join("\n");
}

function open(db = new DatabaseSync(":memory:")) {
  const sql = { exec: (text, ...values) => {
    const rows = db.prepare(text).all(...values);
    return { toArray: () => rows, [Symbol.iterator]: () => rows[Symbol.iterator]() };
  } };
  const box = new Wardrobe({ storage: { sql } }, { KEYS: [older, mojang].map((k) => spki(k).toString("base64")), NOW: () => time });
  const env = { WARDROBE: { idFromName: () => 1, get: () => box } };
  const ask = async (method, path, body, token, from = "1") => {
    const headers = { "CF-Connecting-IP": from, ...(token && { Authorization: `Bearer ${token}` }) };
    const reply = await worker.fetch(new Request(`http://x${path}`, { method, body, headers }), env);
    return { status: reply.status, text: await reply.text() };
  };
  const login = async (who) => (await ask("POST", "/login", proof(who, (await ask("GET", "/hello")).text))).text;
  /** What only the bot can say. */
  const bot = async (path, body) => (await club.fetch(new Request(`https://wardrobe${path}`, { method: "POST", body }), env)).status;
  return { ask, login, db, bot };
}

test("an outfit is seen by others, changed and taken back", async () => {
  const { ask, login } = open();
  const anna = await login(ANNA);
  const ben = await login(BEN);
  assert.equal((await ask("PUT", "/mine", "head=TOP_HAT cape=WAVE", anna)).status, 204);
  assert.equal((await ask("PUT", "/mine", "tail=KITSUNE color=37dbe4", ben)).status, 204);
  assert.equal((await ask("POST", "/see", "ab 00")).text, `${ANNA} head=TOP_HAT cape=WAVE\n${BEN} tail=KITSUNE color=37dbe4`);
  assert.equal((await ask("POST", "/see", "ac")).text, "");
  await ask("PUT", "/mine", "head=CROWN", anna);
  assert.match((await ask("POST", "/see", "ab")).text, /head=CROWN/);
  assert.equal((await ask("PUT", "/mine", "", anna)).status, 204);
  assert.equal((await ask("POST", "/see", "ab")).text, `${BEN} tail=KITSUNE color=37dbe4`);
});

test("only the game of a player can sign in", async () => {
  const { ask } = open();
  const hello = (await ask("GET", "/hello")).text;
  const code = async (text) => (await ask("POST", "/login", text, undefined, String(Math.random()))).status;
  assert.equal(await code(proof(BEN, hello)), 200);
  assert.equal(await code(proof(BEN, hello, { signer: older })), 200, "Mojang has more than one key");
  assert.equal(await code(proof(BEN, hello, { signer: pair(4096) })), 403, "a key that Mojang did not sign");
  assert.equal(await code(proof(BEN, hello).replace(BEN, ANNA)), 403, "the key of somebody else");
  assert.equal(await code(proof(BEN, hello, { hand: pair(2048) })), 403, "a key that was only seen, as every Minecraft server does");
  assert.equal(await code(proof(BEN, hello, { say: hello })), 403, "signed for something else");
  assert.equal(await code(proof(BEN, hello, { until: time - 1 })), 403, "a key that is over");
  const lines = proof(BEN, hello).split("\n");
  assert.equal(await code(lines.with(1, String(time + 9 * DAY)).join("\n")), 403, "a key made to last longer");
  assert.equal(await code(lines.with(2, "A".repeat(392)).join("\n")), 403, "no key at all");
  assert.equal(await code(lines.with(3, "A").join("\n")), 400);
  assert.equal(await code(lines.slice(0, 5).join("\n")), 400);
  assert.equal(await code([...lines, ""].join("\n")), 400);
  assert.equal(await code("a".repeat(3001)), 400);
  assert.equal(await code(""), 400);
});

test("the keys of Mojang are keys", async () => {
  assert.equal(new Set(KEYS).size, 2);
  for (const key of KEYS) {
    const kind = { name: "RSASSA-PKCS1-v1_5", hash: "SHA-1" };
    assert.equal((await crypto.subtle.importKey("spki", Buffer.from(key, "base64"), kind, true, ["verify"])).algorithm.modulusLength, 4096);
  }
});

test("nobody can dress someone else", async () => {
  const { ask, login } = open();
  const anna = await login(ANNA);
  assert.equal((await ask("PUT", "/mine", "head=CROWN")).status, 401);
  assert.equal((await ask("PUT", "/mine", "head=CROWN", anna.replace(ANNA, BEN))).status, 401);
  assert.equal((await ask("PUT", "/mine", "head=CROWN", anna.slice(0, -1) + (anna.endsWith("0") ? "1" : "0"))).status, 401);
  const hello = (await ask("GET", "/hello")).text;
  assert.equal((await ask("PUT", "/mine", "head=CROWN", hello)).status, 401, "a greeting is no login");
  assert.equal((await ask("POST", "/login", proof(BEN, `hello.99999999999999.${"0".repeat(64)}`))).status, 400, "a greeting of one's own");
  assert.equal((await ask("POST", "/login", proof(BEN, anna))).status, 400, "a login is no greeting");
  time += 3 * 60_000;
  assert.equal((await ask("POST", "/login", proof(BEN, hello))).status, 400, "too late");
  time += DAY;
  assert.equal((await ask("PUT", "/mine", "head=CROWN", anna)).status, 401, "a login counts for a day");
});

test("nonsense is not kept", async () => {
  const { ask, login, db } = open();
  const anna = await login(ANNA);
  for (const bad of ["<red>", "head=TOP_HAT\n", "HEAD=x", "a".repeat(241), "a ".repeat(5000), "head='; DROP TABLE outfits"]) {
    assert.equal((await ask("PUT", "/mine", bad, anna)).status, 400, bad.slice(0, 20));
  }
  for (const bad of ["", "a", "abc", "AB", "%%", Array.from({ length: 65 }, (_, i) => (i + 16).toString(16)).join(" ")]) {
    assert.equal((await ask("POST", "/see", bad)).status, 400, bad.slice(0, 20));
  }
  assert.equal((await ask("GET", "/")).status, 404);
  assert.equal((await ask("DELETE", "/mine", undefined, anna)).status, 404);
  assert.equal(db.prepare("SELECT count(*) AS n FROM outfits").get().n, 0);
});

test("asking too often is stopped, taking back is not", async () => {
  time += 60_000;
  const { ask, login } = open();
  const anna = await login(ANNA);
  const codes = [];
  for (let i = 0; i < 30; i++) {
    codes.push((await ask("PUT", "/mine", `head=H${i}`, anna)).status);
  }
  assert.equal(codes.filter((c) => c === 204).length, 20);
  assert.equal(codes.at(-1), 429);
  assert.equal((await ask("PUT", "/mine", "", anna)).status, 204);
  assert.equal((await ask("POST", "/see", "ab")).text, "");
  const seen = [];
  for (let i = 0; i < 70; i++) {
    seen.push((await ask("POST", "/see", "ab")).status);
  }
  assert.equal(seen.at(-1), 429);
  assert.equal((await ask("POST", "/see", "ab", undefined, "2")).status, 200, "somebody else is not held up");
  time += 60_000;
  assert.equal((await ask("POST", "/see", "ab")).status, 200);
});

test("outfits outlast a restart and go after 60 days", async () => {
  const one = open();
  const anna = await one.login(ANNA);
  await one.ask("PUT", "/mine", "head=CROWN", anna);
  const two = open(one.db);
  assert.match((await two.ask("POST", "/see", "ab")).text, /CROWN/);
  assert.equal((await two.ask("PUT", "/mine", "head=TOP_HAT", anna)).status, 204, "the login still counts");
  assert.deepEqual(one.db.prepare("SELECT name FROM pragma_table_info('outfits')").all().map((c) => c.name), ["who", "words", "day"]);
  time += 61 * DAY;
  const ben = await two.login(BEN);
  await two.ask("PUT", "/mine", "tail=KITSUNE", ben);
  assert.equal((await two.ask("POST", "/see", "ab")).text, `${BEN} tail=KITSUNE`);
});

const LEA = "100000000000000001";
const MAX = "100000000000000002";

test("a code from the game links a Discord account, and the role decides about Plus", async () => {
  const { ask, login, bot } = open();
  const anna = await login(ANNA);
  const state = async (token = anna) => (await ask("GET", "/plus", undefined, token)).text;
  assert.equal(await state(), "none");
  const code = (await ask("POST", "/code", "", anna)).text;
  assert.match(code, /^[A-HJ-NP-Z2-9]{8}$/);
  assert.equal(await bot("/club/link", `${LEA} ${code} 0`), 204);
  assert.equal(await state(), "linked");
  assert.equal(await bot("/club/member", `${LEA} 1`), 204);
  assert.equal(await state(), "plus");
  assert.equal(await bot("/club/member", `${LEA} 0`), 204);
  assert.equal(await state(), "linked");
  assert.equal(await bot("/club/link", `${MAX} ${code} 1`), 404, "a code works once");
  assert.equal(await state(), "linked");
});

test("codes run out, and only the newest one counts", async () => {
  const { ask, login, bot } = open();
  const anna = await login(ANNA);
  const first = (await ask("POST", "/code", "", anna)).text;
  const second = (await ask("POST", "/code", "", anna)).text;
  assert.equal(await bot("/club/link", `${LEA} ${first} 1`), 404);
  time += 10 * 60_000 + 1;
  assert.equal(await bot("/club/link", `${LEA} ${second} 1`), 404);
  assert.equal(await bot("/club/link", `${LEA}  1`), 404);
  assert.equal(await bot("/club/link", `${LEA} ' 1`), 404);
  assert.equal(await bot("/club/link", `lea ${second} 1`), 400);
  assert.equal(await bot("/club/link", `${LEA} ${second}`), 400);
  assert.equal(await bot("/club/link", ""), 400);
});

test("guessing codes ends quickly", async () => {
  const { bot } = open();
  const all = [];
  for (let i = 0; i < 9; i++) {
    all.push(await bot("/club/link", `${LEA} AAAAAAA${i} 1`));
  }
  assert.deepEqual(all, [...Array(8).fill(404), 429]);
});

test("one Discord account belongs to one Minecraft account, the last link wins", async () => {
  const { ask, login, bot, db } = open();
  const [anna, ben] = [await login(ANNA), await login(BEN)];
  const state = async (token) => (await ask("GET", "/plus", undefined, token)).text;
  const code = async (token) => (await ask("POST", "/code", "", token)).text;
  await bot("/club/link", `${LEA} ${await code(anna)} 1`);
  await bot("/club/link", `${LEA} ${await code(ben)} 1`);
  assert.deepEqual([await state(anna), await state(ben)], ["none", "plus"]);
  await bot("/club/link", `${MAX} ${await code(ben)} 0`);
  assert.deepEqual([await state(anna), await state(ben)], ["none", "linked"]);
  assert.equal(db.prepare("SELECT count(*) AS n FROM links").get().n, 1);
});

test("others see pieces of Plus on members only, and right away", async () => {
  const { ask, login, bot } = open();
  const [anna, ben] = [await login(ANNA), await login(BEN)];
  await ask("PUT", "/mine", "head=ONI_MASK cape=EVENT_HORIZON tail=FOX suit=KINTSUGI still", anna);
  await ask("PUT", "/mine", "back=BLADE_WINGS friend=SPIRIT_KOI color=37dbe4", ben);
  const see = async () => (await ask("POST", "/see", "ab")).text;
  assert.equal(await see(), `${ANNA} tail=FOX still`, "Ben has nothing left to show");
  await bot("/club/link", `${LEA} ${(await ask("POST", "/code", "", anna)).text} 1`);
  assert.equal(await see(), `${ANNA} head=ONI_MASK cape=EVENT_HORIZON tail=FOX suit=KINTSUGI still`);
  await bot("/club/member", `${LEA} 0`);
  assert.equal(await see(), `${ANNA} tail=FOX still`);
  for (const [kind, pieces] of Object.entries(PLUS)) {
    for (const piece of pieces) {
      assert.equal(plain(`${kind}=${piece} rainbow`), "");
      assert.equal(plain(`${kind}=${piece} tail=CAT`), "tail=CAT");
    }
  }
});

test("the list of everybody with the role corrects what was missed", async () => {
  const { ask, login, bot } = open();
  const [anna, ben] = [await login(ANNA), await login(BEN)];
  await bot("/club/link", `${LEA} ${(await ask("POST", "/code", "", anna)).text} 0`);
  await bot("/club/link", `${MAX} ${(await ask("POST", "/code", "", ben)).text} 1`);
  const both = async () => [(await ask("GET", "/plus", undefined, anna)).text, (await ask("GET", "/plus", undefined, ben)).text];
  assert.equal(await bot("/club/members", `${LEA} 100000000000000009`), 204);
  assert.deepEqual(await both(), ["plus", "linked"]);
  assert.equal(await bot("/club/members", "nonsense"), 400);
  assert.deepEqual(await both(), ["plus", "linked"]);
  assert.equal(await bot("/club/members", ""), 204);
  assert.deepEqual(await both(), ["linked", "linked"]);
});

test("a link can be taken back from both sides", async () => {
  const { ask, login, bot, db } = open();
  const anna = await login(ANNA);
  const link = async () => bot("/club/link", `${LEA} ${(await ask("POST", "/code", "", anna)).text} 1`);
  await link();
  assert.equal((await ask("DELETE", "/link", undefined, anna)).status, 204);
  assert.equal((await ask("GET", "/plus", undefined, anna)).text, "none");
  await link();
  assert.equal(await bot("/club/unlink", LEA), 204);
  assert.equal(await bot("/club/unlink", LEA), 404);
  assert.equal(db.prepare("SELECT count(*) AS n FROM links").get().n, 0);
});

test("nobody gets to the door of the bot from the internet, or asks about somebody else", async () => {
  const { ask, login, db } = open();
  const anna = await login(ANNA);
  const code = (await ask("POST", "/code", "", anna)).text;
  for (const path of ["/club/link", "/club/member", "/club/members", "/club/unlink", "//club/link", "/x/../club/link", "/%63lub/link", "/CLUB/link"]) {
    assert.equal((await ask("POST", path, `${LEA} ${code} 1`, anna)).status, 404, path);
  }
  assert.equal(db.prepare("SELECT count(*) AS n FROM links").get().n, 0);
  assert.equal((await ask("GET", "/plus")).status, 401);
  assert.equal((await ask("POST", "/code", "", `${ANNA}.${time + DAY}.00`)).status, 401);
  assert.equal((await ask("DELETE", "/link", undefined, "x")).status, 401);
  const inside = await club.fetch(new Request("https://wardrobe/mine", { method: "PUT", body: "head=CROWN" }), {});
  assert.equal(inside.status, 404, "the bot has no business with outfits");
});
