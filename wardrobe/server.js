// Halation's cosmetics server, a Cloudflare Worker. It keeps who wears what, so that players with the mod see each
// other's cosmetics on every Minecraft server. Written down are the id of the account, the outfit and the day, and for
// players who linked Discord the id of that account and whether it has Halation Plus.
// No name, no address and no Minecraft server is kept.

import { KEYS } from "./mojang.js";
import { plain as withoutPlus } from "./plus.js";

const LONGEST = 240;
const WORDS = /^([a-z]+(=[A-Za-z0-9_]+)?( [a-z]+(=[A-Za-z0-9_]+)?)*)?$/;
const ID = /^[0-9a-f]{32}$/;
const BASE64 = /^[A-Za-z0-9+/]{300,800}={0,2}$/;
const MINUTE = 60_000;
/** The id of a Discord account. */
const DISCORD = /^\d{15,20}$/;
/** Without letters and digits that look alike. Each one stands for five bits. */
const SIGNS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
const CODE = 8;
const CODE_LASTS = 10 * MINUTE;
const DAY = 24 * 60 * MINUTE;
/** An outfit is thrown away when its player has not been back for so many days. */
const KEEP = 60;

export default {
  fetch(request, env) {
    // What starts with /club is only for the bot, which comes in through the other door below.
    return new URL(request.url).pathname.startsWith("/club") ? answer(404, "") : open(request, env);
  },
};

/**
 * The door for the Discord bot, which says who has the role for Halation Plus. It has no address on the internet: only
 * Workers in the same Cloudflare account can be connected to it, so it needs no password.
 */
export const club = {
  fetch(request, env) {
    return new URL(request.url).pathname.startsWith("/club/") ? open(request, env) : answer(404, "");
  },
};

const open = (request, env) => env.WARDROBE.get(env.WARDROBE.idFromName("all")).fetch(request);

export class Wardrobe {
  constructor(state, env) {
    this.sql = state.storage.sql;
    this.mojang = env.KEYS ?? KEYS;
    this.now = env.NOW ?? Date.now;
    this.counts = new Map();
    this.minute = 0;
    this.cleaned = 0;
    this.sql.exec("CREATE TABLE IF NOT EXISTS outfits (who TEXT PRIMARY KEY, words TEXT NOT NULL, day INTEGER NOT NULL)");
    this.sql.exec("CREATE TABLE IF NOT EXISTS links (who TEXT PRIMARY KEY, discord TEXT NOT NULL UNIQUE, plus INTEGER NOT NULL)");
    this.sql.exec("CREATE TABLE IF NOT EXISTS codes (code TEXT PRIMARY KEY, who TEXT NOT NULL UNIQUE, until INTEGER NOT NULL)");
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
      case "GET /plus":
        return this.mine(request, 30, (who) => answer(200, this.state(who)));
      case "POST /code":
        return this.mine(request, 6, (who) => answer(200, this.code(who)));
      case "DELETE /link":
        return this.mine(request, 6, (who) => {
          this.sql.exec("DELETE FROM links WHERE who = ?", who);
          this.sql.exec("DELETE FROM codes WHERE who = ?", who);
          return answer(204, null);
        });
      case "POST /club/link":
        return this.link(await words(request));
      case "POST /club/unlink":
        return this.unlink(await words(request));
      case "POST /club/member":
        return this.member(await words(request));
      case "POST /club/members":
        return this.members(await words(request, 1_000_000));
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

  /** Whose game asks, or null. */
  async player(request) {
    const who = await this.signed((request.headers.get("Authorization") ?? "").replace("Bearer ", ""));
    return who !== null && ID.test(who) ? who : null;
  }

  /** Something players may only ask about themselves. */
  async mine(request, most, then) {
    const who = await this.player(request);
    return who === null ? answer(401, "") : this.often(`${new URL(request.url).pathname} ${who}`, most) ?? then(who);
  }

  /** "none" without Discord, "linked" without the role, or "plus". */
  state(who) {
    const link = this.sql.exec("SELECT plus FROM links WHERE who = ?", who).toArray()[0];
    return !link ? "none" : link.plus ? "plus" : "linked";
  }

  /** A code to type into Discord. It works once, and only the newest one of a player counts. */
  code(who) {
    this.sql.exec("DELETE FROM codes WHERE who = ? OR until < ?", who, this.now());
    const code = [...crypto.getRandomValues(new Uint8Array(CODE))].map((n) => SIGNS[n % SIGNS.length]).join("");
    this.sql.exec("INSERT INTO codes VALUES (?, ?, ?)", code, who, this.now() + CODE_LASTS);
    return code;
  }

  /** "discord code 1" from the bot, with 1 for somebody who has the role. A new link takes the place of older ones. */
  link(text) {
    const [discord, code, plus] = (text ?? "").split(" ");
    if (!DISCORD.test(discord) || !/^[01]$/.test(plus ?? "")) {
      return answer(400, "");
    }
    const wait = this.often(`link ${discord}`, 8);
    if (wait) {
      return wait;
    }
    const found = this.sql.exec("SELECT who FROM codes WHERE code = ? AND until >= ?", code, this.now()).toArray()[0];
    if (!found) {
      return answer(404, "");
    }
    this.sql.exec("DELETE FROM codes WHERE code = ?", code);
    this.sql.exec("DELETE FROM links WHERE who = ? OR discord = ?", found.who, discord);
    this.sql.exec("INSERT INTO links VALUES (?, ?, ?)", found.who, discord, Number(plus));
    return answer(204, null);
  }

  /** Also when somebody leaves the Discord server, so that nothing is kept about them. */
  unlink(discord) {
    const there = this.sql.exec("SELECT who FROM links WHERE discord = ?", discord ?? "").toArray().length > 0;
    this.sql.exec("DELETE FROM links WHERE discord = ?", discord ?? "");
    return answer(there ? 204 : 404, there ? null : "");
  }

  /** "discord 1" when somebody got the role, "discord 0" when it is gone. */
  member(text) {
    const [discord, plus] = (text ?? "").split(" ");
    if (!DISCORD.test(discord) || !/^[01]$/.test(plus ?? "")) {
      return answer(400, "");
    }
    this.sql.exec("UPDATE links SET plus = ? WHERE discord = ? AND plus != ?", Number(plus), discord, Number(plus));
    return answer(204, null);
  }

  /** Everybody who has the role right now, in case a change was missed. */
  members(text) {
    const all = new Set((text ?? "?").split(" ").filter(Boolean));
    if ([...all].some((discord) => !DISCORD.test(discord))) {
      return answer(400, "");
    }
    for (const { discord, plus } of this.sql.exec("SELECT discord, plus FROM links").toArray()) {
      if (Boolean(plus) !== all.has(discord)) {
        this.sql.exec("UPDATE links SET plus = ? WHERE discord = ?", all.has(discord) ? 1 : 0, discord);
      }
    }
    return answer(204, null);
  }

  async wear(request) {
    const who = await this.player(request);
    if (who === null) {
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

  /**
   * Asked for by the first two signs of the ids, so that this server does not learn who somebody is playing with. Pieces of
   * Halation Plus are left out for everybody who is not a member, whatever their game sent.
   */
  see(text) {
    const starts = new Set((text ?? "").split(" "));
    if (starts.size > 64 || [...starts].some((start) => !/^[0-9a-f]{2}$/.test(start))) {
      return answer(400, "");
    }
    const lines = [];
    for (const start of starts) {
      const found = this.sql.exec("SELECT outfits.who, words, plus FROM outfits LEFT JOIN links ON links.who = outfits.who"
        + " WHERE outfits.who >= ? AND outfits.who < ? LIMIT 300", start, `${start}g`);
      for (const one of found) {
        const seen = one.plus ? one.words : withoutPlus(one.words);
        if (seen) {
          lines.push(`${one.who} ${seen}`);
        }
      }
    }
    return answer(200, lines.join("\n"));
  }

  clean(today) {
    if (this.cleaned !== today) {
      this.cleaned = today;
      this.sql.exec("DELETE FROM outfits WHERE day < ?", today - KEEP);
      this.sql.exec("DELETE FROM codes WHERE until < ?", this.now());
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
