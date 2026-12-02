/**
 * Kids' app sections that are hidden on the site for now: their pages are not registered (the address shows "Not
 * found") and every link to them is left out. The code stays, so a section comes back by removing it from this list.
 */
const HIDDEN_SECTIONS = [
  // Fun and discovery
  "/fun",
  "/do-you-know",
  "/my-discoveries",
  "/world",
  "/quiz",
  // Activities
  "/activities",
  // Abacus
  "/abacus",
  // Puzzles
  "/memory-match",
  "/tangram",
  "/word-detective",
  // Rhymes
  "/rhymes",
  "/rhyme-catcher",
  // All games (its games are all in the hidden sections above)
  "/games",
];

/** Whether an address (with or without a query) is in a hidden section. */
export function isHiddenPath(path: string): boolean {
  const pathname = path.split(/[?#]/)[0];
  return HIDDEN_SECTIONS.some(
    (section) => pathname === section || pathname.startsWith(`${section}/`),
  );
}
