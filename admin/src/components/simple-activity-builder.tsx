"use client";

/**
 * The simple way to make one activity after a scene (2026-12-01): the editor writes what the child should do in a
 * prompt box and AI makes the activity (→ preview), or picks a game by hand. Then 2 the words → 3 Tamixa's lines →
 * 4 preview and save, each one screen with only the fields a non-coder needs. Everything else (instructions, start label, retries, pictures, other game types) stays in the full
 * StoryActivityEditor under "Advanced settings", which the caller passes in.
 */

import { useState, type ReactNode } from "react";
import { ArrowLeft, ArrowRight, CheckCircle2, Loader2, Plus, Save, Sparkles, Trash2, X, XCircle } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Textarea } from "@/components/ui/textarea";
import { emptyStoryActivity, storyActivityProblems, type StoryActivityEdit } from "@/lib/interactive-characters";

type Json = Record<string, unknown>;

export const SIMPLE_GAMES = [
  { type: "choice", emoji: "✅", ta: "சரியானதைத் தேர்ந்தெடு", en: "A question with answers. The child taps the right one.", example: "சிக்னல்ல எந்த லைட்டுக்கு நிக்கணும்? 🔴 🟡 🟢" },
  { type: "counting", emoji: "🔢", ta: "எண்ணு", en: "The child counts things and taps the number.", example: "எத்தனை மாம்பழம்? 🥭🥭🥭🥭🥭" },
  { type: "memory_game", emoji: "🃏", ta: "ஜோடி கண்டுபிடி", en: "Cards turn over; the child finds the matching pairs.", example: "🐦 பறவை · 🐇 முயல் · 🐶 நாய்" },
] as const;

const COUNT_EMOJIS = ["⭐", "🍎", "🥭", "🐟", "🚗", "🎈", "🌸", "⏰", "🐦", "🍌"];
const STEPS = ["What to do", "Words", "Tamixa's lines", "Preview & save"];

function arr(v: unknown): Json[] {
  return Array.isArray(v) ? (v.filter((x) => x && typeof x === "object") as Json[]) : [];
}
const str = (v: unknown) => (typeof v === "string" ? v : "");

function Preview({ a }: { a: StoryActivityEdit }) {
  const c = a.config as Json;
  return (
    <div className="mx-auto w-full max-w-xs overflow-hidden rounded-[28px] border-[6px] border-slate-800 bg-[#0d2b27] text-white shadow-lg">
      <div className="space-y-3 p-4">
        <div className="rounded-xl bg-white/10 p-3 text-xs">👧 Tamixa: {a.intro || "…"}</div>
        {a.title && <div className="text-center text-sm font-bold text-amber-200">{a.title}</div>}
        {a.type === "choice" && (
          <>
            <p className="text-sm font-semibold">{str(c.question) || "…"}</p>
            <div className="grid grid-cols-2 gap-2">
              {arr(c.options).map((o, i) => (
                <span key={i} className={`rounded-lg px-2 py-2 text-center text-sm text-slate-900 ${o.correct ? "bg-emerald-200" : "bg-white"}`}>
                  {str(o.emoji)} {str(o.label)}
                </span>
              ))}
            </div>
          </>
        )}
        {a.type === "counting" && (
          <>
            <p className="text-sm font-semibold">{str(c.question) || "…"}</p>
            <p className="text-center text-2xl leading-relaxed">{str(c.emoji || "⭐").repeat(Math.max(0, Math.min(20, Number(c.count) || 0)))}</p>
            <div className="flex justify-center gap-2">
              {[Number(c.count) - 1, Number(c.count), Number(c.count) + 1].filter((n) => n > 0).map((n) => (
                <span key={n} className={`rounded-full px-3 py-1 text-sm text-slate-900 ${n === Number(c.count) ? "bg-emerald-200" : "bg-white"}`}>{n}</span>
              ))}
            </div>
          </>
        )}
        {a.type === "memory_game" && (
          <div className="grid grid-cols-4 gap-1.5">
            {[...arr(c.pairs), ...arr(c.pairs)].map((p, i) => (
              <span key={i} className="flex aspect-square items-center justify-center rounded-md bg-white text-lg text-slate-900">{str(p.emoji)}</span>
            ))}
          </div>
        )}
        {!["choice", "counting", "memory_game"].includes(a.type) && <p className="text-xs text-white/70">This game is previewed in the app.</p>}
      </div>
    </div>
  );
}

export function SimpleActivityBuilder({
  sceneId,
  sceneLabel,
  sceneText,
  activity,
  onChange,
  onSave,
  saving,
  dirty,
  advanced,
  onMake,
}: {
  sceneId: string;
  /** How the scene is called on screen, e.g. "1"; defaults to its id. */
  sceneLabel?: string;
  sceneText: string;
  activity: StoryActivityEdit | undefined;
  /** null removes the activity. */
  onChange: (a: StoryActivityEdit | null) => void;
  onSave: () => void;
  saving: boolean;
  dirty: boolean;
  /** The full editor, shown under "Advanced settings". */
  advanced: ReactNode;
  /** AI makes the activity for this scene from the editor's words; throws with a message the editor can read. */
  onMake: (prompt: string) => Promise<StoryActivityEdit>;
}) {
  const [step, setStep] = useState(activity ? 3 : 0);
  const [prompt, setPrompt] = useState("");
  const [making, setMaking] = useState(false);
  const [makeError, setMakeError] = useState<string | null>(null);
  const [showGames, setShowGames] = useState(false);
  const a = activity;
  const c = (a?.config ?? {}) as Json;
  const isSimple = !!a && ["choice", "counting", "memory_game"].includes(a.type);
  const problems = a ? storyActivityProblems(sceneId, a) : [];

  const set = (patch: Partial<StoryActivityEdit>) => a && onChange({ ...a, ...patch });
  const setConfig = (patch: Json) => a && onChange({ ...a, config: { ...c, ...patch } });

  function pick(type: string) {
    const fresh = emptyStoryActivity(type);
    if (type === "choice") {
      fresh.config = { question: "", options: [{ id: "a", label: "", emoji: "", correct: true }, { id: "b", label: "", emoji: "", correct: false }] };
    }
    if (type === "counting") fresh.config = { emoji: "⭐", count: 5, question: "", options: [] };
    if (type === "memory_game") fresh.config = { pairs: [{ id: "p1", emoji: "", label: "" }, { id: "p2", emoji: "", label: "" }, { id: "p3", emoji: "", label: "" }] };
    onChange(fresh);
    setStep(1);
  }

  async function make() {
    if (!prompt.trim() || making) return;
    setMaking(true);
    setMakeError(null);
    try {
      onChange(await onMake(prompt.trim()));
      setStep(3);
    } catch (e) {
      setMakeError(e instanceof Error ? e.message : "The activity could not be made. Please try again.");
    } finally {
      setMaking(false);
    }
  }

  const options = arr(c.options);
  const pairs = arr(c.pairs);
  const nextId = (list: Json[], prefix: string) => {
    let n = list.length + 1;
    while (list.some((x) => str(x.id) === `${prefix}${n}`)) n++;
    return `${prefix}${n}`;
  };

  return (
    <div className="space-y-4">
      <div className="rounded-lg bg-muted/40 px-3 py-2 text-xs text-muted-foreground">
        <b className="text-foreground">After scene {sceneLabel ?? sceneId}:</b> {sceneText.slice(0, 160)}{sceneText.length > 160 ? "…" : ""}
      </div>

      <ol className="grid grid-cols-4 gap-1.5">
        {STEPS.map((s, i) => (
          <li key={s}>
            <button
              type="button"
              disabled={!a && i > 0}
              onClick={() => setStep(i)}
              className={`w-full rounded-lg border px-2 py-1.5 text-left text-[11px] leading-tight ${i === step ? "border-primary bg-primary text-primary-foreground" : "border-border bg-card text-muted-foreground disabled:opacity-50"}`}
            >
              <b className="block text-sm">{i + 1}</b>{s}
            </button>
          </li>
        ))}
      </ol>

      {step === 0 && (
        <div className="space-y-3">
          <h3 className="text-base font-semibold">1. குழந்தை இங்க என்ன செய்யணும்? What should the child do here?</h3>
          <Textarea
            rows={3}
            value={prompt}
            onChange={(e) => setPrompt(e.target.value)}
            onKeyDown={(e) => { if (e.key === "Enter" && (e.ctrlKey || e.metaKey)) make(); }}
            placeholder="e.g. சிக்னல்ல எந்த லைட்டுக்கு நிக்கணும்னு கேளுங்க · Ask the child to count the mangoes"
            disabled={making}
            autoFocus
          />
          <Button onClick={make} disabled={!prompt.trim() || making}>
            {making ? <Loader2 className="mr-2 h-4 w-4 animate-spin" /> : <Sparkles className="mr-2 h-4 w-4" />}
            {making ? "Making the activity…" : a ? "Make it again from this" : "Make activity"}
          </Button>
          <p className="text-xs text-muted-foreground">AI reads this scene and makes the question, answers and Tamixa&apos;s lines. You check it before saving.</p>
          {makeError && <p className="flex items-start gap-2 text-sm text-destructive"><XCircle className="mt-0.5 h-4 w-4 shrink-0" />{makeError}</p>}
          {a && <p className="text-xs text-amber-700">Making it again replaces this activity&apos;s words.</p>}
          <button type="button" onClick={() => setShowGames((v) => !v)} className="text-xs text-muted-foreground underline underline-offset-2 hover:text-primary">
            {showGames ? "Hide the games" : "or pick a game and write it yourself"}
          </button>
          {showGames && SIMPLE_GAMES.map((g) => (
            <button key={g.type} type="button" onClick={() => pick(g.type)} className={`flex w-full gap-3 rounded-xl border-2 p-3 text-left hover:border-primary ${a?.type === g.type ? "border-primary bg-primary/5" : ""}`}>
              <span className="text-3xl">{g.emoji}</span>
              <span>
                <span className="block font-semibold">{g.ta}</span>
                <span className="block text-xs text-muted-foreground">{g.en}</span>
                <span className="mt-1 block text-xs">{g.example}</span>
              </span>
            </button>
          ))}
          {a && <p className="text-xs text-amber-700">Picking a different game starts its words again.</p>}
        </div>
      )}

      {step === 1 && a && !isSimple && (
        <p className="rounded-lg bg-amber-50 px-3 py-2 text-sm text-amber-900 dark:bg-amber-950/30 dark:text-amber-200">
          This activity uses a picture game. Edit it in <b>Advanced settings</b> below, or pick a simple game in step 1.
        </p>
      )}

      {step === 1 && a?.type === "choice" && (
        <div className="space-y-3">
          <h3 className="text-base font-semibold">2. கேள்வியும் பதில்களும் · Question and answers</h3>
          <div><label className="mb-1 block text-xs font-semibold">Question</label>
            <Input value={str(c.question)} onChange={(e) => setConfig({ question: e.target.value })} placeholder="சிக்னல்ல எந்த லைட்டுக்கு நிக்கணும்?" /></div>
          <label className="block text-xs font-semibold">Answers: tap ✓ on the right one</label>
          {options.map((o, i) => (
            <div key={str(o.id) || i} className="flex items-center gap-2">
              <Input className="w-16 text-center" value={str(o.emoji)} onChange={(e) => setConfig({ options: options.map((x, j) => (j === i ? { ...x, emoji: e.target.value } : x)) })} placeholder="🙂" />
              <Input value={str(o.label)} onChange={(e) => setConfig({ options: options.map((x, j) => (j === i ? { ...x, label: e.target.value } : x)) })} placeholder={`Answer ${i + 1}`} />
              <button type="button" onClick={() => setConfig({ options: options.map((x, j) => ({ ...x, correct: j === i })) })}
                className={`shrink-0 rounded-lg border px-2.5 py-2 text-sm ${o.correct ? "border-emerald-500 bg-emerald-50 text-emerald-700 dark:bg-emerald-950/30" : "text-muted-foreground"}`} title="The right answer">✓</button>
              {options.length > 2 && <button type="button" onClick={() => setConfig({ options: options.filter((_, j) => j !== i) })} className="text-muted-foreground" title="Remove"><X className="h-4 w-4" /></button>}
            </div>
          ))}
          {options.length < 4 && (
            <Button variant="outline" size="sm" onClick={() => setConfig({ options: [...options, { id: nextId(options, "o"), label: "", emoji: "", correct: false }] })}><Plus className="mr-1 h-4 w-4" />Add an answer</Button>
          )}
        </div>
      )}

      {step === 1 && a?.type === "counting" && (
        <div className="space-y-3">
          <h3 className="text-base font-semibold">2. எதை எண்ணணும்? What to count</h3>
          <div className="flex flex-wrap gap-2">
            {COUNT_EMOJIS.map((e) => (
              <button key={e} type="button" onClick={() => setConfig({ emoji: e })} className={`rounded-lg border px-2.5 py-1.5 text-xl ${str(c.emoji) === e ? "border-primary bg-primary/10" : ""}`}>{e}</button>
            ))}
            <Input className="w-20 text-center" value={str(c.emoji)} onChange={(e) => setConfig({ emoji: e.target.value })} title="Or type any emoji" />
          </div>
          <label className="block text-xs font-semibold">How many</label>
          <div className="flex flex-wrap gap-1.5">
            {Array.from({ length: 10 }, (_, i) => i + 1).map((n) => (
              <button key={n} type="button" onClick={() => setConfig({ count: n, options: [] })} className={`h-9 w-9 rounded-full border text-sm ${Number(c.count) === n ? "border-primary bg-primary text-primary-foreground" : ""}`}>{n}</button>
            ))}
          </div>
          <div><label className="mb-1 block text-xs font-semibold">Question</label>
            <Input value={str(c.question)} onChange={(e) => setConfig({ question: e.target.value })} placeholder="எத்தனை மாம்பழம் இருக்கு?" /></div>
        </div>
      )}

      {step === 1 && a?.type === "memory_game" && (
        <div className="space-y-3">
          <h3 className="text-base font-semibold">2. ஜோடிகள் · Pairs (3 or 4 is best)</h3>
          {pairs.map((p, i) => (
            <div key={str(p.id) || i} className="flex items-center gap-2">
              <Input className="w-16 text-center" value={str(p.emoji)} onChange={(e) => setConfig({ pairs: pairs.map((x, j) => (j === i ? { ...x, emoji: e.target.value } : x)) })} placeholder="🐦" />
              <Input value={str(p.label)} onChange={(e) => setConfig({ pairs: pairs.map((x, j) => (j === i ? { ...x, label: e.target.value } : x)) })} placeholder="பறவை" />
              {pairs.length > 2 && <button type="button" onClick={() => setConfig({ pairs: pairs.filter((_, j) => j !== i) })} className="text-muted-foreground" title="Remove"><X className="h-4 w-4" /></button>}
            </div>
          ))}
          {pairs.length < 8 && (
            <Button variant="outline" size="sm" onClick={() => setConfig({ pairs: [...pairs, { id: nextId(pairs, "p"), emoji: "", label: "" }] })}><Plus className="mr-1 h-4 w-4" />Add a pair</Button>
          )}
        </div>
      )}

      {step === 2 && a && (
        <div className="space-y-3">
          <h3 className="text-base font-semibold">3. Tamixa என்ன சொல்லுவாங்க? Tamixa&apos;s lines</h3>
          <div><label className="mb-1 block text-xs font-semibold">Name of the activity (shown on top)</label>
            <Input value={a.title} onChange={(e) => set({ title: e.target.value })} placeholder="சிக்னல் விளையாட்டு" /></div>
          <div><label className="mb-1 block text-xs font-semibold">1 · Tamixa invites the child</label>
            <Textarea rows={2} value={a.intro} onChange={(e) => set({ intro: e.target.value })} placeholder="வாங்க, சிக்னல்ல எந்த லைட்டுக்கு நிக்கணும்னு தொட்டுக் காட்டுங்க!" /></div>
          <div><label className="mb-1 block text-xs font-semibold">2 · Praise when it&apos;s right</label>
            <Textarea rows={2} value={a.success} onChange={(e) => set({ success: e.target.value })} placeholder="சூப்பர்! சிவப்பு லைட்டுல எல்லாரும் நிக்கணும்." /></div>
          <div><label className="mb-1 block text-xs font-semibold">3 · Gentle help after a wrong try</label>
            <Textarea rows={2} value={a.retry} onChange={(e) => set({ retry: e.target.value })} placeholder="இன்னொரு தடவை பாருங்க. கதையில என்ன சொன்னாங்க?" /></div>
          <p className="text-xs text-muted-foreground">Use warm spoken Tamil and &quot;நீங்க&quot;. After saving, press &quot;Record Tamixa&apos;s lines&quot; at the top.</p>
        </div>
      )}

      {step === 3 && a && (
        <div className="space-y-3">
          <h3 className="text-base font-semibold">4. சரிபார்த்து சேமி · Preview and save</h3>
          <Preview a={a} />
          <div className="space-y-1">
            {problems.length === 0 ? (
              <p className="flex items-center gap-2 text-sm text-emerald-700"><CheckCircle2 className="h-4 w-4" />Everything is filled in. Ready to save.</p>
            ) : (
              problems.map((p, i) => <p key={i} className="flex items-start gap-2 text-sm text-destructive"><XCircle className="mt-0.5 h-4 w-4 shrink-0" />{p.replace(`${sceneId}: `, "")}</p>)
            )}
          </div>
          <div className="flex flex-wrap gap-2">
            <Button onClick={onSave} disabled={saving || !dirty}><Save className="mr-2 h-4 w-4" />{dirty ? "Save" : "Saved"}</Button>
            <Button variant="ghost" className="text-destructive" onClick={() => { onChange(null); setStep(0); }}><Trash2 className="mr-1 h-4 w-4" />Remove this activity</Button>
          </div>
        </div>
      )}

      {a && (
        <div className="flex justify-between">
          <Button variant="outline" size="sm" onClick={() => setStep((s) => Math.max(0, s - 1))} disabled={step === 0}><ArrowLeft className="mr-1 h-4 w-4" />Back</Button>
          {step < 3 && <Button size="sm" onClick={() => setStep((s) => s + 1)}>Next<ArrowRight className="ml-1 h-4 w-4" /></Button>}
        </div>
      )}

      {a && (
        <details className="rounded-lg border px-3 py-2 text-sm">
          <summary className="cursor-pointer text-xs font-semibold text-muted-foreground">Advanced settings (pictures, other games, retries)</summary>
          <div className="mt-3">{advanced}</div>
        </details>
      )}
    </div>
  );
}
