/**
 * The hands-on tasks of a Learn with Tamixa story (கதையோடு விளையாடு), following the Android app's activities, in
 * the site's look. Each calls `onWrong` for a wrong try (the player says Tamixa's hint and the task stays open)
 * and `onDone` when it is finished:
 * - choice: tap the right option (one, or every right one when several are right);
 * - drag_and_drop: put each piece in its place (tap a piece, then a place; or drag it);
 * - fill_form: put the right card in each box of the form (same way);
 * - floor_plan: tap the right place on the map (the walker goes there);
 * - calendar_date: tap the right day on the calendar;
 * - catalogue_search: search the catalogue, then pick the right record.
 * Unknown types show a "Next" button, so the story never gets stuck.
 */
import { useMemo, useState, type DragEvent } from "react";
import { Check, ChevronRight, Search } from "lucide-react";
import { resolveCoverUrl } from "../../lib/api";
import type { StoryActivity } from "./playStories";

type Props = {
  activity: StoryActivity;
  lang: string;
  onDone: () => void;
  onWrong: () => void;
};

type Option = { id: string; label: string; emoji?: string; correct?: boolean };
type Piece = { id: string; label: string; emoji?: string };
type Slot = { id: string; label: string; emoji?: string; accepts: string[] };
type Zone = {
  id: string;
  label: string;
  emoji?: string;
  color?: string;
  x: number;
  y: number;
  w: number;
  h: number;
};
type CatalogueRecord = {
  id: string;
  title: string;
  author?: string;
  callNumber?: string;
  shelf?: string;
  status?: string;
  keywords?: string[];
  correct?: boolean;
};

const cfg = <T,>(a: StoryActivity, key: string, fallback: T): T =>
  (a.config?.[key] as T | undefined) ?? fallback;

export function LearnActivity(props: Props) {
  const { activity } = props;
  const question = cfg<string>(activity, "question", "");
  const picture = resolveCoverUrl(activity.imageUrl ?? null);
  let body;
  switch (activity.type) {
    case "choice":
      body = <ChoiceTask {...props} />;
      break;
    case "drag_and_drop":
      body = (
        <PlaceTask
          {...props}
          pieces={cfg<Piece[]>(activity, "pieces", [])}
          slots={cfg<Slot[]>(activity, "slots", [])}
          columns={cfg<number>(activity, "columns", 3)}
        />
      );
      break;
    case "fill_form": {
      const fields =
        activity.fields ??
        cfg<NonNullable<StoryActivity["fields"]>>(activity, "fields", []);
      const cards =
        activity.cards ??
        cfg<NonNullable<StoryActivity["cards"]>>(activity, "cards", []);
      body = (
        <PlaceTask
          {...props}
          form
          pieces={cards}
          slots={fields.map((f) => ({
            id: f.id,
            label: f.label,
            accepts: [f.answer],
            hint: f.hint,
          }))}
          columns={1}
        />
      );
      break;
    }
    case "floor_plan":
      body = <MapTask {...props} />;
      break;
    case "calendar_date":
      body = <CalendarTask {...props} />;
      break;
    case "catalogue_search":
      body = <CatalogueTask {...props} />;
      break;
    default:
      body = (
        <button type="button" className="rs-start" onClick={props.onDone}>
          Next <ChevronRight size={18} aria-hidden />
        </button>
      );
  }
  return (
    <section className="la" aria-label={activity.title ?? "Your turn"}>
      <div className="la-head">
        {picture ? <img className="la-pic" src={picture} alt="" /> : null}
        <div>
          {activity.title ? (
            <p className="la-title" lang={props.lang}>
              {activity.title}
            </p>
          ) : null}
          {question ? (
            <p className="la-question" lang={props.lang}>
              {question}
            </p>
          ) : null}
        </div>
      </div>
      {body}
    </section>
  );
}

/** Tap the right option; when several are right, tap each of them. */
function ChoiceTask({ activity, lang, onDone, onWrong }: Props) {
  const options = cfg<Option[]>(activity, "options", []);
  const right = options.filter((o) => o.correct);
  const [picked, setPicked] = useState<string[]>([]);
  const [shake, setShake] = useState<string | null>(null);

  const tap = (o: Option) => {
    if (picked.includes(o.id)) return;
    if (right.length === 0) return onDone();
    if (!o.correct) {
      setShake(o.id);
      window.setTimeout(() => setShake(null), 500);
      return onWrong();
    }
    const now = [...picked, o.id];
    setPicked(now);
    if (now.length >= right.length) onDone();
  };

  return (
    <>
      {right.length > 1 ? (
        <p className="la-note">Find all {right.length} right ones.</p>
      ) : null}
      <div className="la-options">
        {options.map((o, i) => (
          <button
            key={o.id}
            style={{ "--i": i } as React.CSSProperties}
            type="button"
            className={`la-option${picked.includes(o.id) ? " is-right" : ""}${shake === o.id ? " is-wrong" : ""}`}
            onClick={() => tap(o)}
            aria-pressed={picked.includes(o.id)}
            lang={lang}
          >
            {o.emoji ? (
              <span className="la-emoji" aria-hidden>
                {o.emoji}
              </span>
            ) : null}
            <span className="la-label">{o.label}</span>
            {picked.includes(o.id) ? (
              <Check className="la-tick" size={20} aria-hidden />
            ) : null}
          </button>
        ))}
      </div>
    </>
  );
}

/**
 * Put pieces into places (drag_and_drop) or cards into a form's boxes (fill_form): tap a piece, then its place, or
 * drag it there. A piece in the wrong place is a wrong try; the task is done when every place is filled.
 */
function PlaceTask({
  lang,
  onDone,
  onWrong,
  pieces,
  slots,
  columns,
  form = false,
  activity,
}: Props & {
  pieces: Piece[];
  slots: (Slot & { hint?: string })[];
  columns: number;
  form?: boolean;
}) {
  const [placed, setPlaced] = useState<Record<string, string>>({});
  const [selected, setSelected] = useState<string | null>(null);
  const [wrongSlot, setWrongSlot] = useState<string | null>(null);
  const [hinted, setHinted] = useState<string[]>([]);
  const used = new Set(Object.values(placed));
  const pieceById = (id: string) => pieces.find((p) => p.id === id);

  const put = (slot: Slot & { hint?: string }, pieceId: string | null) => {
    if (!pieceId || placed[slot.id]) return;
    if (!slot.accepts.includes(pieceId)) {
      setWrongSlot(slot.id);
      if (slot.hint)
        setHinted((h) => (h.includes(slot.id) ? h : [...h, slot.id]));
      window.setTimeout(() => setWrongSlot(null), 500);
      setSelected(null);
      return onWrong();
    }
    const next = { ...placed, [slot.id]: pieceId };
    setPlaced(next);
    setSelected(null);
    if (slots.every((s) => next[s.id])) onDone();
  };

  const onDrop = (slot: Slot) => (e: DragEvent) => {
    e.preventDefault();
    put(slot, e.dataTransfer.getData("text/plain") || selected);
  };

  return (
    <div className={form ? "la-form-wrap" : undefined}>
      <ul
        className={form ? "la-form" : "la-slots"}
        style={
          form
            ? undefined
            : {
                gridTemplateColumns: `repeat(${Math.max(1, Math.min(columns, 5))}, minmax(0, 1fr))`,
              }
        }
        aria-label={form ? (activity.title ?? "Form") : "Places"}
      >
        {slots.map((slot) => {
          const piece = placed[slot.id]
            ? pieceById(placed[slot.id])
            : undefined;
          return (
            <li key={slot.id} className={form ? "la-form-row" : undefined}>
              {form ? (
                <span className="la-form-label" lang={lang}>
                  {slot.label}
                </span>
              ) : null}
              <button
                type="button"
                className={`la-slot${piece ? " is-filled" : ""}${wrongSlot === slot.id ? " is-wrong" : ""}`}
                onClick={() => put(slot, selected)}
                onDragOver={(e) => e.preventDefault()}
                onDrop={onDrop(slot)}
                aria-label={
                  piece
                    ? `${slot.label}: ${piece.label}`
                    : `${slot.label}: empty`
                }
                lang={lang}
              >
                {piece ? (
                  <>
                    {piece.emoji ? (
                      <span aria-hidden>{piece.emoji} </span>
                    ) : null}
                    {piece.label}
                  </>
                ) : form ? (
                  <span className="la-slot-empty">
                    {selected ? "Put it here" : "…"}
                  </span>
                ) : (
                  <span className="la-slot-empty">
                    {slot.emoji ? <span aria-hidden>{slot.emoji} </span> : null}
                    {slot.label}
                  </span>
                )}
              </button>
              {form && slot.hint && hinted.includes(slot.id) && !piece ? (
                <span className="la-hint" lang={lang}>
                  {slot.hint}
                </span>
              ) : null}
            </li>
          );
        })}
      </ul>
      <p className="la-note">
        {selected
          ? "Now tap where it goes."
          : "Tap a card, then tap where it goes. You can also drag it."}
      </p>
      <div className="la-pieces" aria-label="Cards">
        {pieces
          .filter((p) => !used.has(p.id))
          .map((p) => (
            <button
              key={p.id}
              type="button"
              draggable
              onDragStart={(e) => {
                e.dataTransfer.setData("text/plain", p.id);
                setSelected(p.id);
              }}
              className={`la-piece${selected === p.id ? " is-selected" : ""}`}
              onClick={() => setSelected((s) => (s === p.id ? null : p.id))}
              aria-pressed={selected === p.id}
              lang={lang}
            >
              {p.emoji ? <span aria-hidden>{p.emoji} </span> : null}
              {p.label}
            </button>
          ))}
      </div>
    </div>
  );
}

/** Tap the right place on the map; the walker walks there. */
function MapTask({ activity, lang, onDone, onWrong }: Props) {
  const zones = cfg<Zone[]>(activity, "zones", []);
  const answer = cfg<string>(activity, "answerId", "");
  const hint = cfg<string>(activity, "hint", "");
  const walker = cfg<string>(activity, "walkerEmoji", "🧒");
  const aspect = cfg<number>(activity, "aspect", 1) || 1;
  const [at, setAt] = useState({
    x: cfg<number>(activity, "startX", 0.5),
    y: cfg<number>(activity, "startY", 0.95),
  });
  const [wrong, setWrong] = useState<string | null>(null);
  const [tries, setTries] = useState(0);
  const [done, setDone] = useState(false);

  const tap = (z: Zone) => {
    if (done) return;
    setAt({ x: z.x + z.w / 2, y: z.y + z.h / 2 });
    if (z.id === answer) {
      setDone(true);
      window.setTimeout(onDone, 700);
    } else {
      setWrong(z.id);
      setTries((n) => n + 1);
      window.setTimeout(() => setWrong(null), 600);
      onWrong();
    }
  };

  return (
    <>
      <div className="la-map" style={{ aspectRatio: String(aspect) }}>
        {zones.map((z) => (
          <button
            key={z.id}
            type="button"
            className={`la-zone${wrong === z.id ? " is-wrong" : ""}${done && z.id === answer ? " is-right" : ""}`}
            style={{
              left: `${z.x * 100}%`,
              top: `${z.y * 100}%`,
              width: `${z.w * 100}%`,
              height: `${z.h * 100}%`,
              background: z.color ?? "#2E5A7A",
            }}
            onClick={() => tap(z)}
            lang={lang}
          >
            {z.emoji ? (
              <span className="la-zone-emoji" aria-hidden>
                {z.emoji}
              </span>
            ) : null}
            <span>{z.label}</span>
          </button>
        ))}
        <span
          className="la-walker"
          style={{ left: `${at.x * 100}%`, top: `${at.y * 100}%` }}
          aria-hidden
        >
          {walker}
        </span>
      </div>
      {hint && tries > 0 && !done ? (
        <p className="la-hint" lang={lang}>
          {hint}
        </p>
      ) : null}
    </>
  );
}

const WEEKDAYS = ["ஞா", "தி", "செ", "பு", "வி", "வெ", "ச"];

/** Tap the right day on the month's calendar. */
function CalendarTask({ activity, lang, onDone, onWrong }: Props) {
  const year = cfg<number>(activity, "year", new Date().getFullYear());
  const month = cfg<number>(activity, "month", new Date().getMonth() + 1);
  const answer = cfg<number>(activity, "answerDay", 0);
  const marked = cfg<number>(activity, "markedDay", 0);
  const markedEmoji = cfg<string>(activity, "markedEmoji", "📌");
  const label = cfg<string>(activity, "monthLabel", `${month}/${year}`);
  const hint = cfg<string>(activity, "hint", "");
  const explanation = cfg<string>(activity, "explanation", "");
  const [wrong, setWrong] = useState<number | null>(null);
  const [tries, setTries] = useState(0);
  const [done, setDone] = useState(false);
  const first = new Date(year, month - 1, 1).getDay();
  const days = new Date(year, month, 0).getDate();

  const tap = (d: number) => {
    if (done) return;
    if (d === answer) {
      setDone(true);
      window.setTimeout(onDone, explanation ? 2200 : 600);
    } else {
      setWrong(d);
      setTries((n) => n + 1);
      window.setTimeout(() => setWrong(null), 600);
      onWrong();
    }
  };

  return (
    <>
      <div className="la-cal" role="group" aria-label={label}>
        <p className="la-cal-month" lang={lang}>
          {label}
        </p>
        {WEEKDAYS.map((w) => (
          <span key={w} className="la-cal-wd" lang="ta">
            {w}
          </span>
        ))}
        {Array.from({ length: first }, (_, i) => (
          <span key={`e${i}`} />
        ))}
        {Array.from({ length: days }, (_, i) => i + 1).map((d) => (
          <button
            key={d}
            type="button"
            className={`la-day${d === marked ? " is-marked" : ""}${wrong === d ? " is-wrong" : ""}${done && d === answer ? " is-right" : ""}`}
            onClick={() => tap(d)}
          >
            {d}
            {d === marked ? (
              <span className="la-day-mark" aria-hidden>
                {markedEmoji}
              </span>
            ) : null}
          </button>
        ))}
      </div>
      {done && explanation ? (
        <p className="la-note la-note--ok" lang={lang}>
          {explanation}
        </p>
      ) : hint && tries > 0 ? (
        <p className="la-hint" lang={lang}>
          {hint}
        </p>
      ) : null}
    </>
  );
}

/** Search the catalogue, then pick the right record. */
function CatalogueTask({ activity, lang, onDone, onWrong }: Props) {
  const records = cfg<CatalogueRecord[]>(activity, "records", []);
  const suggestions = cfg<string[]>(activity, "suggestions", []);
  const hint = cfg<string>(activity, "hint", "");
  const [query, setQuery] = useState("");
  const [tries, setTries] = useState(0);
  const [wrong, setWrong] = useState<string | null>(null);
  const q = query.trim().toLowerCase();
  const found = useMemo(
    () =>
      q
        ? records.filter((r) =>
            [r.title, r.author, r.callNumber, ...(r.keywords ?? [])].some((t) =>
              t?.toLowerCase().includes(q),
            ),
          )
        : [],
    [q, records],
  );

  const pick = (r: CatalogueRecord) => {
    if (r.correct) return onDone();
    setWrong(r.id);
    setTries((n) => n + 1);
    window.setTimeout(() => setWrong(null), 600);
    onWrong();
  };

  return (
    <div className="la-cat">
      <label className="la-search">
        <Search size={18} aria-hidden />
        <input
          type="search"
          value={query}
          onChange={(e) => setQuery(e.target.value)}
          placeholder={cfg<string>(activity, "placeholder", "Search…")}
          aria-label="Search the catalogue"
          lang={lang}
        />
      </label>
      {suggestions.length ? (
        <div className="la-chips">
          {suggestions.map((s) => (
            <button
              key={s}
              type="button"
              className="la-chip"
              onClick={() => setQuery(s)}
            >
              {s}
            </button>
          ))}
        </div>
      ) : null}
      {!q ? (
        <p className="la-note" lang={lang}>
          {cfg<string>(activity, "emptyText", "Type a word to search.")}
        </p>
      ) : found.length === 0 ? (
        <p className="la-note" lang={lang}>
          {cfg<string>(
            activity,
            "noMatchText",
            "Nothing found. Try another word.",
          )}
        </p>
      ) : (
        <ul className="la-records" aria-label="Results">
          {found.map((r) => (
            <li key={r.id}>
              <button
                type="button"
                className={`la-record${wrong === r.id ? " is-wrong" : ""}`}
                onClick={() => pick(r)}
              >
                <strong>{r.title}</strong>
                <span>
                  {[r.author, r.callNumber, r.shelf]
                    .filter(Boolean)
                    .join(" · ")}
                  {r.status ? ` · ${r.status}` : ""}
                </span>
              </button>
            </li>
          ))}
        </ul>
      )}
      {hint && tries > 0 ? (
        <p className="la-hint" lang={lang}>
          {hint}
        </p>
      ) : null}
    </div>
  );
}
