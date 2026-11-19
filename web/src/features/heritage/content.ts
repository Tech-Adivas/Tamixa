/**
 * Heritage library content for the signed-in Home page.
 *
 * One reusable shape (HeritageItem) for every piece of material, grouped into eight collections.
 * Items are built from the reviewed reference data in `pages/home/reference.ts` (works, verses, eras,
 * landscapes, culture topics), so facts live in one place. To add material later, either extend
 * `reference.ts` or append to `EXTRA_ITEMS` below; the page picks new items up automatically.
 */
import { COLLECTIONS, CULTURE, ERAS, THINAI, type Verse, type Work } from "../../pages/home/reference";

export type CollectionId = "stories" | "songs" | "history" | "traditions" | "festivals" | "arts" | "practices" | "study";

export type HeritageCollection = {
  id: CollectionId;
  title: string;
  tamil: string;
  blurb: string;
};

export type ItemFormat = "read" | "listen" | "study";
export type ItemLevel = "intro" | "deeper";

export type HeritageItem = {
  id: string;
  collection: CollectionId;
  format: ItemFormat;
  level: ItemLevel;
  title: string;
  tamil: string;
  /** Small line above the title, e.g. "Classical epic · Ilango Adigal". */
  kicker: string;
  summary: string;
  /** Extra points shown in the reader. */
  points: string[];
  /** A verse with Tamil, transliteration and English; items with a verse can be listened to. */
  verse?: Verse;
  /** Curated order within the library (lower first). */
  order: number;
};

export const HERITAGE_COLLECTIONS: HeritageCollection[] = [
  { id: "stories", title: "Stories", tamil: "கதைகள்", blurb: "The great Tamil epics and the tales they tell." },
  { id: "songs", title: "Songs & verse", tamil: "பாடல்கள்", blurb: "Poems and hymns to read and listen to." },
  { id: "history", title: "History", tamil: "வரலாறு", blurb: "Two thousand years of Tamil writing, age by age." },
  { id: "traditions", title: "Traditions", tamil: "மரபுகள்", blurb: "The five landscapes of Sangam poetry." },
  { id: "festivals", title: "Festivals", tamil: "விழாக்கள்", blurb: "Celebrations through the Tamil year." },
  { id: "arts", title: "Arts", tamil: "கலைகள்", blurb: "Dance, music, instruments and temple architecture." },
  { id: "practices", title: "Practices", tamil: "நடைமுறைகள்", blurb: "Everyday customs that carry the culture forward." },
  { id: "study", title: "Study books", tamil: "கல்வி நூல்கள்", blurb: "Classics and grammar to support your studies." },
];

const allWorks = (): { work: Work; collectionId: string; collectionTitle: string }[] =>
  COLLECTIONS.flatMap((c) => c.works.map((work) => ({ work, collectionId: c.id, collectionTitle: c.title })));

const WORK = new Map(allWorks().map((w) => [w.work.id, w]));

function fromWork(id: string, collection: CollectionId, order: number, level: ItemLevel = "intro", format?: ItemFormat): HeritageItem | null {
  const found = WORK.get(id);
  if (!found) return null;
  const { work, collectionTitle } = found;
  return {
    id: `work-${work.id}`,
    collection,
    format: format ?? (work.verse ? "listen" : "read"),
    level,
    title: work.title,
    tamil: work.tamil,
    kicker: `${work.form} · ${work.author}`,
    summary: work.summary,
    points: [`Part of: ${collectionTitle}`, ...(work.size ? [`Length: ${work.size}`] : []), ...(work.highlights ?? [])],
    verse: work.verse,
    order,
  };
}

function build(): HeritageItem[] {
  const items: (HeritageItem | null)[] = [];

  // Stories: the epics and story-telling classics.
  ["silappathikaram", "manimekalai", "kamba-ramayanam", "periya-puranam", "civaka-cintamani"].forEach((id, i) =>
    items.push(fromWork(id, "stories", 10 + i, i < 2 ? "intro" : "deeper")),
  );

  // Songs & verse: works that come with a verse to read and hear.
  ["kurunthogai", "purananuru", "thevaram", "thiruvasagam", "thiruppavai", "bharathiyar", "paripadal"].forEach((id, i) =>
    items.push(fromWork(id, "songs", 20 + i, i < 3 ? "intro" : "deeper")),
  );

  // History: the ages of Tamil literature.
  ERAS.forEach((era, i) =>
    items.push({
      id: `era-${era.id}`,
      collection: "history",
      format: "read",
      level: "intro",
      title: era.name,
      tamil: era.tamil,
      kicker: era.span,
      summary: era.note,
      points: [`Key works: ${era.works.join(", ")}`, "Early dates are approximate and scholars sometimes differ."],
      order: 30 + i,
    }),
  );

  // Traditions: the five landscapes (thinai) of akam poetry.
  THINAI.forEach((t, i) =>
    items.push({
      id: `thinai-${t.id}`,
      collection: "traditions",
      format: "read",
      level: "intro",
      title: `${t.name}: ${t.land.toLowerCase()}`,
      tamil: t.tamil,
      kicker: "The five landscapes · Sangam poetry",
      summary: `In Sangam love poetry, ${t.name} stands for ${t.land.toLowerCase()} and the mood of ${t.mood.toLowerCase()}.`,
      points: [`Land: ${t.land}`, `Mood: ${t.mood}`, `Deity: ${t.deity}`, `Flower: ${t.flower}`, `Way of life: ${t.life}`],
      order: 40 + i,
    }),
  );

  // Festivals, arts and practices come from the culture topics.
  const topicTo: Record<string, CollectionId> = {
    festivals: "festivals",
    arts: "arts",
    instruments: "arts",
    architecture: "arts",
    traditions: "practices",
  };
  CULTURE.forEach((topic, ti) =>
    topic.items.forEach((it, i) => {
      const collection = topicTo[topic.id];
      if (!collection) return;
      items.push({
        id: `culture-${topic.id}-${it.name.toLowerCase().replace(/[^a-z0-9]+/g, "-")}`,
        collection,
        format: "read",
        level: "intro",
        title: it.name,
        tamil: it.tamil,
        kicker: topic.title,
        summary: it.text,
        points: [],
        order: 50 + ti * 10 + i,
      });
    }),
  );

  // Study books: grammar, ethics and the great collections, as study guides.
  ["thirukkural", "tolkappiyam", "nannul", "naladiyar", "aathichoodi", "kondrai-vendhan"].forEach((id, i) =>
    items.push(fromWork(id, "study", 100 + i, i < 2 || i > 3 ? "intro" : "deeper", "study")),
  );

  return [...items.filter((x): x is HeritageItem => x !== null), ...EXTRA_ITEMS];
}

/** Hand-written items that are not in the reference data. Add new material here. */
export const EXTRA_ITEMS: HeritageItem[] = [];

export const HERITAGE_ITEMS: HeritageItem[] = build();

/** Rough reading time in minutes for an item. */
export function readingMinutes(item: HeritageItem): number {
  const words = [item.summary, ...item.points, item.verse?.en ?? "", item.verse?.tr ?? ""].join(" ").split(/\s+/).filter(Boolean).length;
  return Math.max(1, Math.round(words / 120) + (item.verse ? 1 : 0));
}

export function collectionById(id: CollectionId): HeritageCollection {
  return HERITAGE_COLLECTIONS.find((c) => c.id === id) ?? HERITAGE_COLLECTIONS[0];
}
