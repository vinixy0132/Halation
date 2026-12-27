// Private help: a button opens a form, and the answers start a thread that only its writer and the team can see.

import { card, ticket, words } from "./cards.js";
import { KINDS, TICKET } from "./texts.js";

/** Everyone with one of these roles hears about a new ticket. */
export const TEAM = ["Developer", "Moderator", "Helper"];
/** Whoever may tidy up threads belongs to the team. */
const MANAGE_THREADS = 1n << 34n;
const WEEK = 10080;

export const team = (member) => (BigInt(member.permissions ?? 0) & (MANAGE_THREADS | 8n)) !== 0n;

/** What Discord shows after a click on "Open a ticket". */
export const form = () => ({
  type: 9,
  data: {
    custom_id: "ticket",
    title: "Open a ticket",
    components: [
      {
        type: 18, label: TICKET.kind,
        component: { type: 3, custom_id: "kind", placeholder: "Pick one", options: Object.entries(KINDS).map(([value, { label }]) => ({ label, value })) },
      },
      {
        type: 18, label: TICKET.text, description: TICKET.hint,
        component: { type: 4, custom_id: "text", style: 2, min_length: 10, max_length: 1200 },
      },
      {
        type: 18, label: TICKET.versions,
        component: { type: 4, custom_id: "versions", style: 1, required: false, max_length: 100, placeholder: TICKET.example },
      },
    ],
  },
});

export const answers = ({ components }) => Object.fromEntries(components.map(({ component: c }) => [c.custom_id, (c.values?.[0] ?? c.value ?? "").trim()]));

/** Their name without anything Discord would read as formatting. */
export const clean = (user) => (user.global_name ?? user.username).replace(/[\\`*_~|<>@#[\]()]/g, "").trim() || user.username;

/** Opens the thread with the person in it. Whoever may manage threads sees it anyway, and the mention tells the team. */
export async function start({ discord, fill }, env, { channel, roles, user, number, given }) {
  const thread = await discord(env, "POST", `/channels/${channel.id}/threads`, {
    name: `ticket ${number} ${clean(user)}`.slice(0, 100), type: 12, invitable: false, auto_archive_duration: WEEK,
  });
  try {
    await discord(env, "PUT", `/channels/${thread.id}/thread-members/${user.id}`);
    const who = [`<@${user.id}>`, ...roles.map(({ id }) => `<@&${id}>`)].join(" ");
    const message = await fill(card(ticket(user.id, number, given), [{ type: 10, content: who }]), env);
    message.components[0].components.splice(1, 0, ...words(given));
    message.allowed_mentions = { users: [user.id], roles: roles.map(({ id }) => id) };
    await discord(env, "POST", `/channels/${thread.id}/messages`, message);
  } catch (e) {
    // An empty ticket that nobody knows of helps no one.
    await discord(env, "DELETE", `/channels/${thread.id}`).catch(() => {});
    throw e;
  }
  return thread.id;
}
