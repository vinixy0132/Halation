// What only members of Halation Plus can wear. The mod has the same list in HalationPlus.java, and a test there compares both.

export const PLUS = {
  back: ["BLADE_WINGS"],
  cape: ["EVENT_HORIZON"],
  friend: ["SPIRIT_KOI"],
  head: ["ECLIPSE_HALO", "ONI_MASK"],
  suit: ["KINTSUGI"],
};

const KINDS = ["head", "back", "cape", "tail", "suit", "friend"];

/** The outfit without the pieces of Halation Plus. Empty when nothing to wear is left. */
export function plain(outfit) {
  const rest = outfit.split(" ").filter((word) => {
    const [kind, piece] = word.split("=");
    return !PLUS[kind]?.includes(piece);
  });
  return rest.some((word) => KINDS.includes(word.split("=")[0])) ? rest.join(" ") : "";
}
