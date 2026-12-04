/**
 * A short sample story for visitors who are not signed in. Story generation needs a parent account,
 * so the home page shows this taster (built here, no server call) and invites them to sign up for the real one.
 */
export type GuestStory = { title: string; paragraphs: string[] };

/** Child names: letters (any script), spaces, apostrophes, dots and hyphens; up to 30 characters. */
export const NAME_MAX = 30;
export const IDEA_MAX = 120;
const NAME_PATTERN = /^[\p{L}\p{M}][\p{L}\p{M} '.-]*$/u;

export function cleanName(raw: string): string {
  return raw.replace(/\s+/g, " ").trim();
}

export function isValidName(name: string): boolean {
  return name.length > 0 && name.length <= NAME_MAX && NAME_PATTERN.test(name);
}

type Template = (name: string, idea: string | null) => GuestStory;

const TEMPLATES: Template[] = [
  (name, idea) => ({
    title: `${name} and the Singing Banyan Tree`,
    paragraphs: [
      `In a small village near the river, there lived a curious child called ${name}. Every evening, ${name} sat under the old banyan tree and listened to the wind in its leaves.`,
      idea
        ? `One evening ${name} whispered a wish to the tree: “${idea}.” The leaves rustled, and a tiny green parrot flew down with a twinkle in its eye.`
        : `One evening a tiny green parrot flew down from the branches with a twinkle in its eye.`,
      `“Follow me,” said the parrot. Together they hopped over stepping stones, waved to the fishermen and counted the lotus flowers on the pond: ஒன்று, இரண்டு, மூன்று!`,
      `When the stars came out, ${name} walked home smiling. Some adventures are big and some are small, but every one begins with a brave first step.`,
    ],
  }),
  (name, idea) => ({
    title: `${name}'s Lantern of Kindness`,
    paragraphs: [
      `On the night of the festival of lights, ${name} was given a little clay lantern by Paati. “This lamp glows brighter each time you are kind,” she said.`,
      idea ? `${name} thought about it all evening: ${idea}. Could a small lamp really help with that?` : `${name} wondered whether a small lamp could really do that.`,
      `On the way to the temple, ${name} shared sweets with a shy neighbour, helped a puppy out of a ditch and carried Thatha's bag. Each time, the lantern glowed a little brighter.`,
      `By the end of the night it shone like a tiny sun. ${name} learned that kindness is a light you can share without ever running out.`,
    ],
  }),
  (name, idea) => ({
    title: `${name} and the Moonlit Kolam`,
    paragraphs: [
      `Every morning ${name}'s Amma drew a kolam of white dots and curling lines on the doorstep. One night, under the full moon, the kolam began to glow.`,
      `The lines lifted off the ground and became a silver path. ${name} took a deep breath and stepped onto it.`,
      idea
        ? `The path led to a garden where the stars were asking for help: ${idea}. ${name} listened carefully and found a clever way to help.`
        : `The path led to a garden where the stars were playing hide-and-seek, and ${name} found every single one.`,
      `At sunrise the path curled back into a kolam on the doorstep. Amma smiled. “You look like someone who had a wonderful dream,” she said, and ${name} just winked.`,
    ],
  }),
];

/** Same name and idea always give the same story, so reopening the popup does not reshuffle it. */
export function buildGuestStory(name: string, idea: string): GuestStory {
  const ideaText = idea.trim().replace(/[.!?]+$/, "") || null;
  let hash = 0;
  for (const ch of `${name}|${ideaText ?? ""}`) hash = (hash * 31 + (ch.codePointAt(0) ?? 0)) >>> 0;
  return TEMPLATES[hash % TEMPLATES.length](name, ideaText);
}
