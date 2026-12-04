/**
 * Activity (game) types Admin can put after a story scene. Mirrors the app's activity registry
 * (mobile `ui/edu/activity/ActivityRegistry.kt`): same type ids, same settings (`config`) and the same checks, so an
 * activity that passes here plays in the app. Adding a game: implement it in the app, then add one entry here — the
 * story editor's form and checks come from this description; no editor code changes.
 */

export type FieldKind =
  | "text"
  | "textarea"
  | "number"
  | "boolean"
  | "color"
  /** Comma-separated words, stored as a string array. */
  | "stringList"
  /** Comma-separated numbers, stored as a number array. */
  | "numberList"
  /** Comma-separated colours, stored as a string array. */
  | "colorList"
  /** One line per entry, stored as a string array (maze rows). */
  | "lines"
  /** Rows of objects, each edited with [itemFields]. */
  | "list";

export type FieldDef = {
  key: string;
  label: string;
  kind: FieldKind;
  help?: string;
  placeholder?: string;
  itemFields?: FieldDef[];
  /** New row for a list (its id is filled in automatically). */
  newItem?: () => Record<string, unknown>;
};

export type ActivityTypeDef = {
  type: string;
  label: string;
  description: string;
  /** The game needs (or can use) the activity picture. */
  image: "required" | "optional" | "none";
  imageHelp?: string;
  fields: FieldDef[];
  defaultConfig: () => Record<string, unknown>;
  /** Problems that would make the app skip the activity (empty = playable). */
  validate: (config: Record<string, unknown>, imageUrl: string) => string[];
};

type Json = Record<string, unknown>;
const arr = (v: unknown): Json[] => (Array.isArray(v) ? (v.filter((x) => x && typeof x === "object") as Json[]) : []);
const str = (v: unknown) => (typeof v === "string" ? v : "");
const num = (v: unknown, d = NaN) => (typeof v === "number" && Number.isFinite(v) ? v : d);
export const isHexColor = (v: unknown) => /^#?([0-9a-f]{6}|[0-9a-f]{8})$/i.test(str(v).trim());

const SHAPES = "star, moon, heart, circle, square, triangle, diamond, rose";

const pieceFields: FieldDef[] = [
  { key: "id", label: "Id", kind: "text" },
  { key: "label", label: "Label", kind: "text" },
  { key: "emoji", label: "Emoji", kind: "text" },
  { key: "shape", label: "Shape", kind: "text", help: SHAPES },
  { key: "color", label: "Colour", kind: "color" },
  { key: "imageUrl", label: "Picture URL", kind: "text" },
];
const slotFields = (withPosition: boolean, withGiven: boolean): FieldDef[] => [
  { key: "id", label: "Id", kind: "text" },
  { key: "label", label: "Label", kind: "text" },
  { key: "emoji", label: "Emoji hint", kind: "text" },
  { key: "shape", label: "Shape outline", kind: "text", help: SHAPES },
  { key: "accepts", label: "Right piece ids", kind: "stringList", placeholder: "leaf1, leaf2" },
  ...(withGiven ? [{ key: "given", label: "Given piece id (already filled)", kind: "text" as FieldKind }] : []),
  ...(withPosition
    ? [
        { key: "x", label: "x (0–1)", kind: "number" as FieldKind },
        { key: "y", label: "y (0–1)", kind: "number" as FieldKind },
      ]
    : []),
];

/** Same checks as the app's BoardConfig.problems(). */
function boardProblems(c: Json): string[] {
  const pieces = arr(c.pieces);
  const slots = arr(c.slots);
  const ids = new Set(pieces.map((p) => str(p.id)));
  const open = slots.filter((s) => !str(s.given));
  const out: string[] = [];
  if (pieces.length === 0) out.push("add at least one piece");
  if (open.length === 0) out.push("add at least one empty place to fill");
  if (ids.size !== pieces.length) out.push("two pieces share an id");
  if (pieces.some((p) => !str(p.id))) out.push("every piece needs an id");
  for (const s of slots) {
    const accepts = Array.isArray(s.accepts) ? (s.accepts as unknown[]).map(str) : [];
    if (str(s.given) && !ids.has(str(s.given))) out.push(`place ${str(s.id)}: given piece "${str(s.given)}" doesn't exist`);
    if (!str(s.given) && !accepts.some((a) => ids.has(a))) out.push(`place ${str(s.id) || "?"}: no right piece`);
  }
  if (c.reusablePieces !== true && open.length > pieces.length) out.push("more places than pieces (or make pieces reusable)");
  return out;
}

const board = (type: string, label: string, description: string, opts: { position: boolean; given: boolean; image: ActivityTypeDef["image"] }): ActivityTypeDef => ({
  type,
  label,
  description,
  image: opts.image,
  fields: [
    { key: "pieces", label: "Pieces the child places", kind: "list", itemFields: pieceFields, newItem: () => ({ label: "", emoji: "" }) },
    { key: "slots", label: "Places to fill", kind: "list", itemFields: slotFields(opts.position, opts.given), newItem: () => ({ accepts: [] }) },
    ...(opts.given
      ? [
          { key: "columns", label: "Grid columns", kind: "number" as FieldKind },
          { key: "reusablePieces", label: "Pieces can be used more than once", kind: "boolean" as FieldKind },
        ]
      : []),
  ],
  defaultConfig: () => ({ pieces: [], slots: [] }),
  validate: (c) => boardProblems(c),
});

export const ACTIVITY_TYPES: ActivityTypeDef[] = [
  {
    type: "fill_form",
    label: "Fill a form (படிவம் நிரப்பு)",
    description: "Drag the right card into each box of a form, e.g. a bank slip or a pass.",
    image: "none",
    fields: [],
    defaultConfig: () => ({}),
    validate: () => [], // the form's boxes and cards are checked by activityProblems()
  },
  {
    type: "hidden_object",
    label: "Hidden object (மறைந்ததைக் கண்டுபிடி)",
    description: "Find and tap something hidden in a picture.",
    image: "required",
    imageHelp: "The picture to search. Target positions are fractions of its width/height (0–1).",
    fields: [
      {
        key: "targets",
        label: "Hidden things",
        kind: "list",
        itemFields: [
          { key: "id", label: "Id", kind: "text" },
          { key: "label", label: "Name", kind: "text" },
          { key: "x", label: "x (0–1)", kind: "number" },
          { key: "y", label: "y (0–1)", kind: "number" },
          { key: "r", label: "Radius (0.01–0.5)", kind: "number" },
        ],
        newItem: () => ({ x: 0.5, y: 0.5, r: 0.08 }),
      },
      { key: "findAll", label: "Find every one (off = any one is enough)", kind: "boolean" },
      { key: "imageAspect", label: "Picture width ÷ height (0 = 4:5)", kind: "number" },
    ],
    defaultConfig: () => ({ targets: [], findAll: true, imageAspect: 0.8 }),
    validate: (c, image) => {
      const out: string[] = [];
      if (!image.trim()) out.push("add the picture to search");
      const targets = arr(c.targets);
      if (targets.length === 0) out.push("add at least one hidden thing");
      for (const t of targets) {
        const x = num(t.x), y = num(t.y), r = num(t.r, 0.08);
        if (!(x >= 0 && x <= 1 && y >= 0 && y <= 1 && r >= 0.01 && r <= 0.5)) out.push(`${str(t.id) || "target"}: position must be 0–1, radius 0.01–0.5`);
      }
      return out;
    },
  },
  board("drag_and_drop", "Drag and drop (இழுத்து வை)", "Drag each piece to its box.", { position: false, given: false, image: "none" }),
  board("path_building", "Path building (பாதை அமை)", "Place pieces as stepping stones along a path over a picture.", { position: true, given: false, image: "optional" }),
  board("shape_matching", "Shape matching (வடிவம் பொருத்து)", "Fit shapes into matching outlines around a picture.", { position: true, given: false, image: "optional" }),
  board("logic_puzzle", "Logic puzzle (புதிர்)", "Fill the empty cells of a pattern grid; given cells are already filled.", { position: false, given: true, image: "none" }),
  board("object_matching", "Object matching (ஜோடி சேர்)", "Give each person/thing its pair.", { position: false, given: false, image: "none" }),
  {
    type: "maze",
    label: "Maze (வழி கண்டுபிடி)",
    description: "Guide a character to the goal with arrows or swipes.",
    image: "none",
    fields: [
      { key: "rows", label: "Maze rows (# wall, . path, S start, G goal)", kind: "lines", placeholder: "#######\n#S..#G#\n#######" },
      { key: "player", label: "Player emoji", kind: "text" },
      { key: "goal", label: "Goal emoji", kind: "text" },
    ],
    defaultConfig: () => ({ rows: ["#######", "#S....#", "#.###.#", "#...#G#", "#######"], player: "🧒", goal: "⭐" }),
    validate: (c) => mazeProblems(Array.isArray(c.rows) ? (c.rows as unknown[]).map(str) : []),
  },
  {
    type: "color_matching",
    label: "Coloring (நிறம் தீட்டு)",
    description: "Pick the right colour and paint every shape with it.",
    image: "optional",
    imageHelp: "Optional backdrop behind the shapes.",
    fields: [
      { key: "targetColor", label: "Right colour", kind: "color" },
      { key: "palette", label: "Colours to choose from", kind: "colorList", placeholder: "#E53935, #FDD835, #1E88E5" },
      {
        key: "items",
        label: "Shapes to paint",
        kind: "list",
        itemFields: [
          { key: "id", label: "Id", kind: "text" },
          { key: "shape", label: "Shape", kind: "text", help: SHAPES },
          { key: "x", label: "x (0–1, empty = grid)", kind: "number" },
          { key: "y", label: "y (0–1)", kind: "number" },
        ],
        newItem: () => ({ shape: "rose" }),
      },
      { key: "startColor", label: "Starting colour", kind: "color" },
    ],
    defaultConfig: () => ({ targetColor: "#E53935", palette: ["#E53935", "#FDD835", "#1E88E5"], items: [], startColor: "#FFFFFF" }),
    validate: (c) => {
      const out: string[] = [];
      const palette = (Array.isArray(c.palette) ? (c.palette as unknown[]) : []).map((p) => str(p).toUpperCase().replace(/^#?/, "#"));
      if (!isHexColor(c.targetColor)) out.push("the right colour must be a colour like #E53935");
      if (palette.filter((p) => isHexColor(p)).length < 2) out.push("give at least 2 colours to choose from");
      if (isHexColor(c.targetColor) && !palette.includes(str(c.targetColor).toUpperCase().replace(/^#?/, "#"))) out.push("the colours to choose from must include the right colour");
      if (arr(c.items).length === 0) out.push("add at least one shape to paint");
      return out;
    },
  },
  {
    type: "jigsaw_puzzle",
    label: "Jigsaw puzzle (படப் புதிர்)",
    description: "Swap tiles until the picture is whole.",
    image: "required",
    imageHelp: "The picture to cut into tiles.",
    fields: [
      { key: "rows", label: "Rows (2–5)", kind: "number" },
      { key: "cols", label: "Columns (2–5)", kind: "number" },
      { key: "imageAspect", label: "Picture width ÷ height (0 = square)", kind: "number" },
    ],
    defaultConfig: () => ({ rows: 3, cols: 3, imageAspect: 1 }),
    validate: (c, image) => {
      const out: string[] = [];
      if (!image.trim()) out.push("add the picture to cut into tiles");
      const rows = num(c.rows, 3), cols = num(c.cols, 3);
      if (!(rows >= 2 && rows <= 5 && cols >= 2 && cols <= 5)) out.push("rows and columns must be 2 to 5");
      return out;
    },
  },
  {
    type: "memory_game",
    label: "Memory game (ஞாபக விளையாட்டு)",
    description: "Turn over cards two at a time to find the pairs.",
    image: "none",
    fields: [
      {
        key: "pairs",
        label: "Pairs (each appears twice)",
        kind: "list",
        itemFields: [
          { key: "id", label: "Id", kind: "text" },
          { key: "emoji", label: "Emoji", kind: "text" },
          { key: "label", label: "Label", kind: "text" },
          { key: "imageUrl", label: "Picture URL", kind: "text" },
        ],
        newItem: () => ({ emoji: "" }),
      },
    ],
    defaultConfig: () => ({ pairs: [] }),
    validate: (c) => {
      const pairs = arr(c.pairs);
      const out: string[] = [];
      if (pairs.length < 2 || pairs.length > 8) out.push("use 2 to 8 pairs");
      if (new Set(pairs.map((p) => str(p.id))).size !== pairs.length) out.push("two pairs share an id");
      if (pairs.some((p) => !str(p.emoji).trim() && !str(p.label).trim() && !str(p.imageUrl).trim())) out.push("every card needs an emoji, label or picture");
      return out;
    },
  },
  {
    type: "choice",
    label: "Choice (சரியானதைத் தேர்ந்தெடு)",
    description: "A question with answers; one or more are right.",
    image: "optional",
    imageHelp: "Optional picture above the question.",
    fields: [
      { key: "question", label: "Question", kind: "text" },
      {
        key: "options",
        label: "Answers",
        kind: "list",
        itemFields: [
          { key: "id", label: "Id", kind: "text" },
          { key: "label", label: "Answer", kind: "text" },
          { key: "emoji", label: "Emoji", kind: "text" },
          { key: "correct", label: "Right answer", kind: "boolean" },
        ],
        newItem: () => ({ label: "", correct: false }),
      },
    ],
    defaultConfig: () => ({ question: "", options: [] }),
    validate: (c) => {
      const options = arr(c.options);
      const out: string[] = [];
      if (options.length < 2) out.push("add at least 2 answers");
      if (!options.some((o) => o.correct === true)) out.push("mark the right answer");
      if (options.some((o) => !str(o.label).trim() && !str(o.emoji).trim() && !str(o.imageUrl).trim())) out.push("every answer needs text, an emoji or a picture");
      return out;
    },
  },
  {
    type: "counting",
    label: "Counting (எண்ணு)",
    description: "Count the things shown and tap the number.",
    image: "none",
    fields: [
      { key: "emoji", label: "What to count (emoji)", kind: "text" },
      { key: "count", label: "How many (1–20)", kind: "number" },
      { key: "question", label: "Question", kind: "text" },
      { key: "options", label: "Numbers to choose from (empty = answer ±1)", kind: "numberList" },
    ],
    defaultConfig: () => ({ emoji: "⭐", count: 5, question: "", options: [] }),
    validate: (c) => {
      const out: string[] = [];
      const count = num(c.count);
      if (!(count >= 1 && count <= 20)) out.push("how many must be 1 to 20");
      if (!str(c.emoji).trim()) out.push("add an emoji to count");
      const options = Array.isArray(c.options) ? (c.options as unknown[]).map((o) => num(o)) : [];
      if (options.length > 0 && !options.includes(count)) out.push("the numbers to choose from must include the answer");
      return out;
    },
  },
  {
    type: "catalogue_search",
    label: "Catalogue search (புத்தகம் தேடு)",
    description: "The child types a word into a library catalogue, sees the matching books and taps the right one.",
    image: "none",
    fields: [
      { key: "question", label: "Question", kind: "text" },
      { key: "placeholder", label: "Search box placeholder", kind: "text" },
      { key: "suggestions", label: "Suggested search words", kind: "stringList", help: "Tap-to-fill chips, e.g. Solar System, Planets, Space" },
      {
        key: "records",
        label: "Catalogue records",
        kind: "list",
        itemFields: [
          { key: "id", label: "Id", kind: "text" },
          { key: "title", label: "Title", kind: "text" },
          { key: "author", label: "Author", kind: "text" },
          { key: "callNumber", label: "Call number", kind: "text" },
          { key: "shelf", label: "Shelf", kind: "text" },
          { key: "status", label: "Status", kind: "text" },
          { key: "keywords", label: "Search words", kind: "stringList" },
          { key: "correct", label: "Right book", kind: "boolean" },
        ],
        newItem: () => ({ title: "", correct: false }),
      },
      { key: "emptyText", label: "Text before searching", kind: "text" },
      { key: "noMatchText", label: "Text when nothing matches", kind: "text" },
      { key: "hint", label: "Hint after 2 wrong tries", kind: "text" },
    ],
    defaultConfig: () => ({ question: "", suggestions: [], records: [] }),
    validate: (c) => {
      const records = arr(c.records);
      const out: string[] = [];
      if (records.length < 2) out.push("add at least 2 catalogue records");
      if (!records.some((r) => r.correct === true)) out.push("mark the right book");
      if (records.some((r) => !str(r.title).trim())) out.push("every record needs a title");
      return out;
    },
  },
  {
    type: "floor_plan",
    label: "Floor plan (இடத்தைக் கண்டுபிடி)",
    description: "A room seen from above with labelled areas; the child taps the right one and a marker walks there.",
    image: "none",
    fields: [
      { key: "question", label: "Question", kind: "text" },
      {
        key: "zones",
        label: "Areas",
        kind: "list",
        help: "x, y, w, h are fractions (0–1) of the plan's width and height.",
        itemFields: [
          { key: "id", label: "Id", kind: "text" },
          { key: "label", label: "Label", kind: "text" },
          { key: "emoji", label: "Emoji", kind: "text" },
          { key: "x", label: "x", kind: "number" },
          { key: "y", label: "y", kind: "number" },
          { key: "w", label: "Width", kind: "number" },
          { key: "h", label: "Height", kind: "number" },
          { key: "color", label: "Colour", kind: "color" },
        ],
        newItem: () => ({ label: "", x: 0.1, y: 0.1, w: 0.25, h: 0.2 }),
      },
      { key: "answerId", label: "Right area id", kind: "text" },
      { key: "walkerEmoji", label: "Walker emoji", kind: "text" },
      { key: "hint", label: "Hint after 2 wrong tries", kind: "text" },
    ],
    defaultConfig: () => ({ question: "", zones: [], answerId: "", walkerEmoji: "🧒" }),
    validate: (c) => {
      const zones = arr(c.zones);
      const out: string[] = [];
      if (zones.length < 2) out.push("add at least 2 areas");
      if (!zones.some((z) => str(z.id) === str(c.answerId))) out.push("the right area id is not one of the areas");
      if (zones.some((z) => !(num(z.w) > 0) || !(num(z.h) > 0) || !(num(z.x) >= 0 && num(z.x) <= 1) || !(num(z.y) >= 0 && num(z.y) <= 1))) out.push("an area is outside the plan");
      return out;
    },
  },
  {
    type: "calendar_date",
    label: "Calendar date (தேதியைக் கண்டுபிடி)",
    description: "One month of a calendar; the child taps the right day (dates come from the story, not the phone).",
    image: "none",
    fields: [
      { key: "question", label: "Question", kind: "text" },
      { key: "year", label: "Year", kind: "number" },
      { key: "month", label: "Month (1–12)", kind: "number" },
      { key: "monthLabel", label: "Month title", kind: "text", placeholder: "ஆகஸ்ட் 2026" },
      { key: "markedDay", label: "Marked day (e.g. borrow date)", kind: "number" },
      { key: "answerDay", label: "Right day", kind: "number" },
      { key: "explanation", label: "Explanation shown on the right day", kind: "textarea" },
      { key: "hint", label: "Hint after 2 wrong tries", kind: "text" },
    ],
    defaultConfig: () => ({ question: "", year: 2026, month: 1, markedDay: 0, answerDay: 1 }),
    validate: (c) => {
      const year = num(c.year), month = num(c.month), day = num(c.answerDay);
      const out: string[] = [];
      if (!(year >= 1900 && year <= 2100) || !(month >= 1 && month <= 12)) out.push("year/month are not a real month");
      else if (!(day >= 1 && day <= new Date(year, month, 0).getDate())) out.push("the right day is not in the month");
      return out;
    },
  },
];

const BY_TYPE = new Map(ACTIVITY_TYPES.map((d) => [d.type, d]));

export function activityType(type: string): ActivityTypeDef | undefined {
  return BY_TYPE.get(type);
}

/** Same rules as the app's MazeConfig.problems(): rectangle, one S and one G, only # . S G, goal reachable. */
export function mazeProblems(rows: string[]): string[] {
  const out: string[] = [];
  if (rows.length < 3 || rows[0].length < 3 || rows.some((r) => r.length !== rows[0].length)) out.push("rows must form a rectangle of at least 3×3");
  const all = rows.join("");
  if ((all.match(/S/g) ?? []).length !== 1) out.push("needs exactly one start S");
  if ((all.match(/G/g) ?? []).length !== 1) out.push("needs exactly one goal G");
  if (/[^#.SG]/.test(all)) out.push("only # . S G are allowed");
  if (out.length > 0) return out;
  const find = (ch: string) => {
    const r = rows.findIndex((row) => row.includes(ch));
    return [r, rows[r].indexOf(ch)] as const;
  };
  const [sr, sc] = find("S");
  const [gr, gc] = find("G");
  const seen = new Set([`${sr},${sc}`]);
  const queue: [number, number][] = [[sr, sc]];
  while (queue.length) {
    const [r, c] = queue.shift()!;
    if (r === gr && c === gc) return out;
    for (const [dr, dc] of [[0, 1], [1, 0], [0, -1], [-1, 0]]) {
      const nr = r + dr, nc = c + dc;
      if (rows[nr]?.[nc] && rows[nr][nc] !== "#" && !seen.has(`${nr},${nc}`)) {
        seen.add(`${nr},${nc}`);
        queue.push([nr, nc]);
      }
    }
  }
  return ["the goal can't be reached from the start"];
}
