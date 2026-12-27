// Halation's cosmetics server, a Cloudflare Worker. It keeps who wears what, so that players with the mod see each
// other's cosmetics on every Minecraft server. Written down are the id of the account, the outfit and the day.
// No name, no address and no Minecraft server is kept.

import { KEYS } from "./mojang.js";

const LONGEST = 240;
const WORDS = /^([a-z]+(=[A-Za-z0-9_]+)?( [a-z]+(=[A-Za-z0-9_]+)?)*)?$/;
const ID = /^[0-9a-f]{32}$/;
const BASE64 = /^[A-Za-z0-9+/]{300,800}={0,2}$/;
const MINUTE = 60_000;
const DAY = 24 * 60 * MINUTE;
/** An outfit is thrown away when its player has not been back for so many days. */
const KEEP = 60;

export default {
  fetch(request, env) {
    return env.WARDROBE.get(env.WARDROBE.idFromName("all")).fetch(request);
  },
};

export class Wardrobe {
  constructor(state, env) {
    this.sql = state.storage.sql;
    this.mojang = env.KEYS ?? KEYS;
    this.now = env.NOW ?? Date.now;
    this.counts = new Map();
    this.minute = 0;
    this.cleaned = 0;
    this.sql.exec("CREATE TABLE IF NOT EXISTS outfits (who TEXT PRIMARY KEY, words TEXT NOT NULL, day INTEGER NOT NULL)");
    this.sql.exec("CREATE TABLE IF NOT EXISTS secret (word TEXT NOT NULL)");
    if (this.sql.exec("SELECT word FROM secret").toArray().length === 0) {
      this.sql.exec("INSERT INTO secret VALUES (?)", hex(crypto.getRandomValues(new Uint8Array(32))));
    }
    this.secret = this.sql.exec("SELECT word FROM secret").toArray()[0].word;
  }

  async fetch(request) {
    const from = request.headers.get("CF-Connecting-IP") ?? "";
    switch (`${request.method} ${new URL(request.url).pathname}`) {
      case "GET /hello":
        return this.often(`hello ${from}`, 20) ?? answer(200, await this.sign(`hello.${this.now() + 2 * MINUTE}`));
      case "POST /login":
        return this.often(`login ${from}`, 10) ?? this.login(await words(request, 3000));
      case "PUT /mine":
        return this.wear(request);
      case "POST /see":
        return this.often(`see ${from}`, 60) ?? this.see(await words(request));
      default:
        return answer(404, "");
    }
  }

  /**
   * Mojang gives every game a key for a day or two and signs it together with the id of the account, so that Minecraft
   * servers can check who wrote a message. The game signs our greeting with it, and that shows whose game it is without
   * asking Mojang. The player's login has no part in it and never comes here.
   */
  async login(text) {
    const [who, until, key, seal, hello, sign, more] = (text ?? "").split("\n");
    if (more !== undefined || !ID.test(who) || !/^\d{13}$/.test(until ?? "") || ![key, seal, sign].every((part) => BASE64.test(part ?? ""))
        || (await this.signed(hello, "hello")) === null) {
      return answer(400, "");
    }
    const card = new Uint8Array([...numbers(who), ...numbers(Number(until).toString(16).padStart(16, "0")), ...plain(key)]);
    let known = false;
    for (const mojang of this.mojang) {
      known ||= await checked(mojang, "SHA-1", seal, card);
    }
    if (!known || Number(until) <= this.now() || !(await checked(key, "SHA-256", sign, bytes(`halation wardrobe ${hello}`)))) {
      return answer(403, "");
    }
    return answer(200, await this.sign(`${who}.${this.now() + DAY}`));
  }

  async wear(request) {
    const who = await this.signed((request.headers.get("Authorization") ?? "").replace("Bearer ", ""));
    if (who === null || !ID.test(who)) {
      return answer(401, "");
    }
    const outfit = await words(request);
    if (outfit === null || outfit.length > LONGEST || !WORDS.test(outfit)) {
      return answer(400, "");
    }
    const today = Math.floor(this.now() / DAY);
    const before = this.sql.exec("SELECT words, day FROM outfits WHERE who = ?", who).toArray()[0];
    if (outfit === "") {
      // Taking an outfit back always works, however often something was changed before.
      this.sql.exec("DELETE FROM outfits WHERE who = ?", who);
    } else if (before?.words !== outfit || before.day !== today) {
      const wait = this.often(`wear ${who}`, 20);
      if (wait) {
        return wait;
      }
      this.sql.exec("INSERT OR REPLACE INTO outfits VALUES (?, ?, ?)", who, outfit, today);
    }
    this.clean(today);
    return answer(204, null);
  }

  /** Asked for by the first two signs of the ids, so that this server does not learn who somebody is playing with. */
  see(text) {
    const starts = new Set((text ?? "").split(" "));
    if (starts.size > 64 || [...starts].some((start) => !/^[0-9a-f]{2}$/.test(start))) {
      return answer(400, "");
    }
    const lines = [];
    for (const start of starts) {
      for (const one of this.sql.exec("SELECT who, words FROM outfits WHERE who >= ? AND who < ? LIMIT 300", start, `${start}g`)) {
        lines.push(`${one.who} ${one.words}`);
      }
    }
    return answer(200, lines.join("\n"));
  }

  clean(today) {
    if (this.cleaned !== today) {
      this.cleaned = today;
      this.sql.exec("DELETE FROM outfits WHERE day < ?", today - KEEP);
    }
  }

  /** Counted in memory for the running minute only. Gives the answer for someone who asks too often, or nothing. */
  often(what, most) {
    const minute = Math.floor(this.now() / MINUTE);
    if (minute !== this.minute) {
      this.minute = minute;
      this.counts.clear();
    }
    const count = (this.counts.get(what) ?? 0) + 1;
    this.counts.set(what, count);
    return count > most ? answer(429, "") : undefined;
  }

  /** What is signed ends with the time until which it counts. */
  async sign(text) {
    return `${text}.${await this.seal(text)}`;
  }

  async signed(text, start) {
    const [what, until, seal, more] = text.split(".");
    const fine = more === undefined && seal !== undefined && (start === undefined || what === start)
      && same(seal, await this.seal(`${what}.${until}`)) && Number(until) > this.now();
    return fine ? what : null;
  }

  async seal(text) {
    this.key ??= await crypto.subtle.importKey("raw", bytes(this.secret), { name: "HMAC", hash: "SHA-256" }, false, ["sign"]);
    return hex(await crypto.subtle.sign("HMAC", this.key, bytes(text)));
  }
}

/** Null for more than the question needs. */
async function words(request, most = 1000) {
  if (Number(request.headers.get("Content-Length") ?? 0) > most) {
    return null;
  }
  const text = await request.text();
  return text.length > most ? null : text;
}

async function checked(key, hash, sign, data) {
  const kind = { name: "RSASSA-PKCS1-v1_5", hash };
  try {
    return await crypto.subtle.verify(kind, await crypto.subtle.importKey("spki", plain(key), kind, false, ["verify"]), plain(sign), data);
  } catch {
    // Not a key at all.
    return false;
  }
}

function plain(base64) {
  return Uint8Array.from(atob(base64), (sign) => sign.charCodeAt(0));
}

function numbers(hexes) {
  return hexes.match(/../g).map((two) => parseInt(two, 16));
}

function same(a, b) {
  let different = a.length ^ b.length;
  for (let i = 0; i < b.length; i++) {
    different |= a.charCodeAt(i) ^ b.charCodeAt(i);
  }
  return different === 0;
}

function bytes(text) {
  return new TextEncoder().encode(text);
}

function hex(data) {
  return [...new Uint8Array(data)].map((b) => b.toString(16).padStart(2, "0")).join("");
}

function answer(status, text) {
  return new Response(text, { status, headers: { "Content-Type": "text/plain", "Cache-Control": "no-store" } });
}
