/** Memory Match pictures, stages and the 20 levels — port of mobile `MemoryLevels.kt`. */

/** One picture on a card face: a colour emoji drawn on an illustrated tile. `key` is unique within a theme. */
export interface MemoryPicture {
  readonly key: string;
  readonly glyph: string;
}

export type MemoryThemeName =
  | "BabyAnimals"
  | "Fruits"
  | "ColorfulToys"
  | "FarmAnimals"
  | "SeaAnimals"
  | "Vehicles"
  | "Nature"
  | "ShapesAndColors"
  | "Space"
  | "Dinosaurs"
  | "Insects"
  | "MusicalInstruments"
  | "Food"
  | "UnderwaterWorld"
  | "MagicalCreatures"
  | "MixedAnimals"
  | "MixedObjects"
  | "AdvancedMixed"
  | "UltimateChallenge";

export interface MemoryTheme {
  readonly name: MemoryThemeName;
  readonly pictures: readonly MemoryPicture[];
  /** Picture shown on the level tile. */
  readonly icon: MemoryPicture;
}

/**
 * Picture collections per level theme. Later themes deliberately contain look-alike pictures (moon phases,
 * dog / poodle, red / green apple) to raise the difficulty.
 */
const GLYPHS: Record<MemoryThemeName, string> = {
  BabyAnimals: "🐣 🐥 🐶 🐱 🐰 🐻 🐼 🐨 🐷",
  Fruits: "🍎 🍌 🍇 🍓 🍊 🍉 🍍 🍒 🥝 🍑 🍐",
  ColorfulToys: "🧸 🎈 🎲 🧩 ⚽ 🏀 🎨 🎯 🛴 🎁 🚂 🎠 🏐",
  FarmAnimals: "🐄 🐖 🐑 🐐 🐓 🐎 🦆 🐕 🐈 🐇 🦃 🐂",
  SeaAnimals: "🐠 🐟 🐡 🐬 🐳 🐙 🦀 🦞 🦐 🦑 🐢 🦈 🐚",
  Vehicles: "🚗 🚕 🚌 🚓 🚑 🚒 🚜 🚲 🚀 🚂 🚁 🚤 🚢 🛵 🚛 🚚",
  Nature: "🌳 🌲 🌴 🌵 🌻 🌷 🌹 🍄 🍁 🍀 🌈 🌸 🌼 🌾",
  ShapesAndColors: "🔴 🔵 🔶 🔷 🔺 🔻 ⭐ 💛 💚 💙 💜 🧡 ⚫ ⚪",
  Space: "🚀 🌍 🌙 ⭐ 🛸 👽 🌟 🌕 🌑 🔭 🌠 🌌 🌞 🌛 🌎",
  Dinosaurs: "🦕 🦖 🥚 🐣 🌋 🦴 🐊 🦎 🐢 🌿 🌴 🐉 🐲 🍃",
  Insects: "🐝 🐞 🦋 🐛 🐜 🦗 🦟 🐌 🦂 🍯 🌼 🌺 🍂 🍃 🌸",
  MusicalInstruments: "🎹 🎸 🎺 🎻 🥁 🎷 🎤 🎧 🎵 🎶 🔔 📯 🎼 📻",
  Food: "🍕 🍔 🍟 🌭 🍩 🍪 🎂 🍰 🧁 🍦 🍿 🥞 🥨 🍞 🧀 🥕 🌽 🍫 🍭",
  UnderwaterWorld: "🐠 🐟 🐡 🐬 🐳 🐋 🐙 🦀 🦞 🦐 🦑 🐢 🦈 🐚 🌊 ⚓ 🧜",
  MagicalCreatures: "🦄 🐉 🐲 🧚 🧞 🧜 🧙 🧝 👻 🔮 🌈 ✨ 👑 🏰 💎 🌟 🎃 🍄 🧿",
  MixedAnimals: "🐶 🐱 🐭 🐹 🐰 🦊 🐻 🐼 🐨 🐯 🦁 🐮 🐷 🐸 🐵 🐔 🐧 🦉 🦒 🦓 🐘 🦛 🦘 🦔",
  MixedObjects: "⏰ 📚 🎒 👟 🧢 👓 🔑 🔦 💡 🧲 📷 ⌚ 🎁 🧦 🧤 🛁 🧽 🧺 🔨 🧹 📦 🔔",
  AdvancedMixed: "🐶 🐕 🐱 🐈 🐭 🐁 🐰 🐇 🐮 🐄 🐷 🐖 🐵 🐒 🐔 🐓 🐸 🐢 🦎 🐊 🍎 🍏 🍊 🍋",
  UltimateChallenge: "🍎 🍏 🍅 🍒 🍓 🌕 🌖 🌗 🌘 🌑 🌒 🌓 🌔 🔴 🔶 🔷 🐶 🐕 🐩 🐱 🐈 ⭐ 🌟 💫 ✨",
};

function theme(name: MemoryThemeName): MemoryTheme {
  const pictures = GLYPHS[name]
    .split(" ")
    .filter((g) => g.trim() !== "")
    .map((glyph, i) => ({ key: `${name.toLowerCase()}-${i}`, glyph }));
  return { name, pictures, icon: pictures[0] };
}

export const MemoryThemes = Object.fromEntries((Object.keys(GLYPHS) as MemoryThemeName[]).map((n) => [n, theme(n)])) as Record<MemoryThemeName, MemoryTheme>;
export const MEMORY_THEME_LIST: readonly MemoryTheme[] = Object.values(MemoryThemes);

/**
 * Star thresholds relative to the minimum possible moves (one move per pair).
 * 3 stars: moves ≤ pairs + ceil(pairs × threeStarFactor); 2 stars: ≤ pairs + ceil(pairs × twoStarFactor); otherwise 1.
 * Finishing a level always earns at least one star.
 */
export interface MemoryStarRule {
  readonly threeStarFactor: number;
  readonly twoStarFactor: number;
}
export const threeStarMaxMoves = (rule: MemoryStarRule, pairs: number): number => pairs + Math.ceil(pairs * rule.threeStarFactor);
export const twoStarMaxMoves = (rule: MemoryStarRule, pairs: number): number => pairs + Math.ceil(pairs * rule.twoStarFactor);
export function starsForMoves(rule: MemoryStarRule, pairs: number, moves: number): number {
  if (moves <= threeStarMaxMoves(rule, pairs)) return 3;
  if (moves <= twoStarMaxMoves(rule, pairs)) return 2;
  return 1;
}

export type MemoryStageName = "Starter" | "Explorer" | "Champion" | "Master";

/** Difficulty groups (colour on the level grid and star leniency). */
export interface MemoryStage {
  readonly name: MemoryStageName;
  readonly first: number;
  readonly last: number;
  readonly starRule: MemoryStarRule;
}

export const MEMORY_STAGES: readonly MemoryStage[] = [
  // Very young players: generous thresholds.
  { name: "Starter", first: 1, last: 3, starRule: { threeStarFactor: 1.0, twoStarFactor: 2.5 } },
  { name: "Explorer", first: 4, last: 9, starRule: { threeStarFactor: 0.4, twoStarFactor: 1.2 } },
  { name: "Champion", first: 10, last: 15, starRule: { threeStarFactor: 0.5, twoStarFactor: 1.4 } },
  // Big boards with short previews: a little more room again.
  { name: "Master", first: 16, last: 20, starRule: { threeStarFactor: 0.6, twoStarFactor: 1.6 } },
];

export const stageOf = (level: number): MemoryStage => MEMORY_STAGES.find((s) => level >= s.first && level <= s.last) ?? MEMORY_STAGES[3];

/** One level. rows × columns is the logical board; the screen may reflow it to fit (see boardLayout). */
export interface MemoryLevel {
  readonly number: number;
  readonly pairs: number;
  readonly rows: number;
  readonly columns: number;
  readonly theme: MemoryTheme;
  readonly previewMs: number;
  readonly cardCount: number;
  readonly stage: MemoryStage;
  readonly starRule: MemoryStarRule;
}

/** Preview time by level band: 5 s for the youngest down to 1.5 s for the last two levels. */
export function previewMsFor(level: number): number {
  if (level >= 1 && level <= 3) return 5_000;
  if (level >= 4 && level <= 6) return 4_000;
  if (level >= 7 && level <= 9) return 3_500;
  if (level >= 10 && level <= 12) return 3_000;
  if (level >= 13 && level <= 15) return 2_500;
  if (level >= 16 && level <= 18) return 2_000;
  return 1_500;
}

export function makeMemoryLevel(number: number, pairs: number, rows: number, columns: number, themeName: MemoryThemeName, previewMs = previewMsFor(number)): MemoryLevel {
  const stage = stageOf(number);
  return { number, pairs, rows, columns, theme: MemoryThemes[themeName], previewMs, cardCount: pairs * 2, stage, starRule: stage.starRule };
}

const lv = makeMemoryLevel;

const ALL: readonly MemoryLevel[] = [
  lv(1, 2, 2, 2, "BabyAnimals"),
  lv(2, 3, 2, 3, "BabyAnimals"),
  lv(3, 4, 2, 4, "Fruits"),
  lv(4, 5, 2, 5, "ColorfulToys"),
  lv(5, 6, 3, 4, "FarmAnimals"),
  lv(6, 7, 2, 7, "SeaAnimals"),
  lv(7, 8, 4, 4, "Vehicles"),
  lv(8, 9, 3, 6, "Nature"),
  lv(9, 10, 4, 5, "ShapesAndColors"),
  lv(10, 11, 2, 11, "Space"),
  lv(11, 12, 4, 6, "Dinosaurs"),
  lv(12, 13, 2, 13, "Insects"),
  lv(13, 14, 4, 7, "MusicalInstruments"),
  lv(14, 15, 5, 6, "Food"),
  lv(15, 16, 4, 8, "UnderwaterWorld"),
  lv(16, 17, 2, 17, "MagicalCreatures"),
  lv(17, 18, 6, 6, "MixedAnimals"),
  lv(18, 19, 2, 19, "MixedObjects"),
  lv(19, 20, 5, 8, "AdvancedMixed"),
  lv(20, 22, 4, 11, "UltimateChallenge"),
];

/** The 20 levels, in order. */
export const MemoryLevels = {
  all: ALL,
  count: ALL.length,
  byNumber: (n: number): MemoryLevel | undefined => (Number.isInteger(n) ? ALL[n - 1] : undefined),
};
