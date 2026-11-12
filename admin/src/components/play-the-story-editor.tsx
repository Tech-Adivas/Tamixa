"use client";

import { useMemo, useState } from "react";
import { AlertTriangle, Brain, CheckCircle2, ImageIcon, Loader2, Plus, Sparkles, Trash2, Wand2 } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Textarea } from "@/components/ui/textarea";
import { api } from "@/lib/api";
import { cn } from "@/lib/utils";
import {
  addListItem,
  mergeGeneratedPictures,
  playTheStoryProblems,
  readList,
  readPlayCharacters,
  readPlayScenes,
  removeListItem,
  renameListItem,
  setCharacterField,
  setChoiceFact,
  setSceneField,
  type FactValue,
  type ListKey,
  type PlayCharacter,
  type PlayScene,
} from "@/lib/play-the-story";

type Props = {
  storyId: number;
  /** Graph JSON of the locale being edited (shared with the Characters editor and the JSON box). */
  graphJson: string;
  onChange: (nextJson: string) => void;
  disabled?: boolean;
  /** Story language and age, the defaults for an AI draft. */
  language?: string;
  age?: number;
  /** Shows a toast. */
  notify: (kind: "success" | "error", title: string, message?: string) => void;
};

type Busy = null | "draft" | "portraits" | "poses" | "scenes" | "options" | "turntable" | "front";

const BUSY_TEXT: Record<Exclude<Busy, null>, string> = {
  draft: "Writing the story draft… (1-3 minutes)",
  portraits: "Drawing character portraits…",
  poses: "Drawing thinking poses…",
  scenes: "Drawing decision scenes…",
  options: "Drawing option pictures… (about 30 s each)",
  turntable: "Drawing the character select 360° views…",
  front: "Drawing each character's front full-body picture (transparent background)…",
};

/**
 * Character select turntable, in drawing order: the front full-body view first (every other frame copies it), then
 * the other 7 angles 45° apart, then 3 greeting frames (waving hi / shaking feathers). Same names as the backend.
 */
const TURNTABLE_POSES = [0, 45, 90, 135, 180, 225, 270, 315].map((d) => `turn_${d}`).concat(["hello_1", "hello_2", "hello_3"]);

/**
 * "Play the story" editor (format play_the_story): AI draft from an idea, how each character looks and turns into
 * the child, facts / shared moments / endings, each decision's thought bubble and option cards (with what each
 * option remembers), a preview of the decision screen, picture generation and a list of what's still missing.
 * Narration, scene order and option texts stay in the Characters editor above; audio in the Segment Audio Studio.
 */
export function PlayTheStoryEditor({ storyId, graphJson, onChange, disabled, language, age, notify }: Props) {
  const [busy, setBusy] = useState<Busy>(null);
  const characters = useMemo(() => readPlayCharacters(graphJson), [graphJson]);
  const facts = useMemo(() => readList(graphJson, "facts"), [graphJson]);
  const moments = useMemo(() => readList(graphJson, "moments"), [graphJson]);
  const endings = useMemo(() => readList(graphJson, "endings"), [graphJson]);
  const problems = useMemo(() => playTheStoryProblems(graphJson), [graphJson]);
  const [characterId, setCharacterId] = useState<string | null>(null);
  const selected = characters.find((c) => c.id === characterId) ?? characters[0];
  const scenes = useMemo(() => (selected ? readPlayScenes(graphJson, selected.id) : []), [graphJson, selected]);
  const off = disabled || busy !== null;

  /** Pictures are drawn from the SAVED story and saved by the backend; only their URLs are merged in here. */
  const generate = async (kind: Exclude<Busy, null | "draft">, segmentIds?: string[]) => {
    setBusy(kind);
    try {
      const body =
        kind === "portraits"
          ? { characterImages: true }
          : kind === "poses"
            ? { characterImages: true, characterPose: "thinking" }
            : kind === "options"
              ? { choiceImages: true, segmentIds }
              : { segmentIds };
      const r = await api.admin.generateInteractiveQuestionImages(storyId, body);
      onChange(mergeGeneratedPictures(graphJson, r.interactiveGraph));
      const failed = r.failed ?? [];
      if (failed.length) notify("error", `${r.generated.length} drawn, ${failed.length} failed`, failed.map((f) => f.segmentId).join(", "));
      else notify("success", `${r.generated.length} pictures drawn`, "They are already saved with the story.");
    } catch (e) {
      notify("error", "Pictures could not be drawn", e instanceof Error ? e.message : String(e));
    } finally {
      setBusy(null);
    }
  };

  const [turntableStep, setTurntableStep] = useState(0);
  /**
   * 11 pictures per character, one request per frame (each draws that frame for every character), so a slow
   * provider never hits the request timeout and progress is visible. Each result is merged and shown right away.
   */
  const generateTurntable = async (poses: string[] = TURNTABLE_POSES) => {
    const frontOnly = poses.length === 1;
    setBusy(frontOnly ? "front" : "turntable");
    let current = graphJson;
    let drawn = 0;
    const failed: string[] = [];
    try {
      for (const [i, pose] of poses.entries()) {
        setTurntableStep(i + 1);
        const r = await api.admin.generateInteractiveQuestionImages(storyId, { characterImages: true, characterPose: pose });
        current = mergeGeneratedPictures(current, r.interactiveGraph);
        onChange(current);
        drawn += r.generated.length;
        failed.push(...(r.failed ?? []).map((f) => `${f.segmentId} ${pose}`));
        // Without the front view the other angles have nothing to copy: stop instead of drawing mismatched frames.
        if (pose === "turn_0" && r.generated.length === 0) break;
      }
      if (failed.length) notify("error", `${drawn} drawn, ${failed.length} failed`, failed.join(", "));
      else
        notify(
          "success",
          `${drawn} pictures drawn`,
          frontOnly
            ? "Each character now stands free (no background) on the app's character select and spins round."
            : "The character select 360° views are saved with the story."
        );
    } catch (e) {
      notify("error", "Pictures could not be drawn", e instanceof Error ? e.message : String(e));
    } finally {
      setBusy(null);
      setTurntableStep(0);
    }
  };

  const decisionSceneIds = useMemo(
    () => characters.flatMap((c) => readPlayScenes(graphJson, c.id).filter((s) => s.choices.length > 0).map((s) => s.id)),
    [characters, graphJson]
  );

  return (
    <div className="space-y-5 rounded-lg border border-orange-500/40 bg-orange-500/[0.04] p-4">
      <div className="flex items-start gap-2.5">
        <Wand2 className="h-5 w-5 shrink-0 text-orange-600 mt-0.5" aria-hidden />
        <div className="space-y-0.5">
          <p className="text-sm font-semibold">கதையாக மாறு — Play the story</p>
          <p className="text-xs text-muted-foreground">
            The child becomes a character. At each decision the story pauses, the character thinks (thought bubble) and
            the child taps one of the option cards. Choices are remembered (facts) and change the other characters&apos;
            stories; the same moments are seen from each side. Narration and option texts are edited in Characters above.
          </p>
        </div>
      </div>

      {busy ? (
        <div role="status" className="flex items-center gap-2 rounded-md border border-orange-500/30 bg-orange-500/10 px-3 py-2 text-xs">
          <Loader2 className="h-4 w-4 animate-spin" aria-hidden /> {BUSY_TEXT[busy]}
          {busy === "turntable" && turntableStep ? ` (${turntableStep}/${TURNTABLE_POSES.length}, about 20 s each)` : null}
        </div>
      ) : null}

      <DraftSection
        storyId={storyId}
        hasContent={characters.length > 0}
        language={language}
        age={age}
        disabled={off}
        onBusy={(b) => setBusy(b ? "draft" : null)}
        onDraft={(json) => {
          onChange(json);
          notify("success", "Draft ready", "Review it, press Save, then draw the pictures and make the narration audio.");
        }}
        notify={notify}
      />

      <div className="space-y-2">
        <p className="text-sm font-semibold flex items-center gap-1.5">
          <ImageIcon className="h-4 w-4" aria-hidden /> Pictures
        </p>
        <p className="text-xs text-muted-foreground">
          Pictures are drawn from the <strong>saved</strong> story — press Save first. Draw portraits first: every other
          picture copies the characters from them, so they look the same everywhere.
        </p>
        <div className="flex flex-wrap gap-2">
          <Button type="button" size="sm" variant="outline" disabled={off || !characters.length} onClick={() => void generate("portraits")}>
            1. Portraits
          </Button>
          <Button type="button" size="sm" variant="outline" disabled={off || !characters.length} onClick={() => void generate("poses")}>
            2. Thinking poses
          </Button>
          <Button type="button" size="sm" variant="outline" disabled={off || !decisionSceneIds.length} onClick={() => void generate("scenes", decisionSceneIds.slice(0, 12))}>
            3. Decision scenes
          </Button>
          <Button type="button" size="sm" variant="outline" disabled={off || !decisionSceneIds.length} onClick={() => void generate("options", decisionSceneIds.slice(0, 12))}>
            4. All option pictures
          </Button>
          <Button
            type="button"
            size="sm"
            variant="outline"
            disabled={off || !characters.length || characters.some((c) => !c.imageUrl)}
            onClick={() => void generateTurntable()}
            title="Needs portraits first. 11 pictures per character: 8 angles for the 360° spin and 3 greeting frames."
          >
            5. Character select 360°
          </Button>
          <Button
            type="button"
            size="sm"
            variant="outline"
            disabled={off || !characters.length || characters.some((c) => !c.imageUrl)}
            onClick={() => void generateTurntable(["turn_0"])}
            title="Needs portraits first. 1 picture per character: the whole body from the front, background cut out. The app spins it as a free-standing figure (cheaper than the full 360°)."
          >
            5a. Front full-body only
          </Button>
        </div>
      </div>

      <div className="grid gap-4 md:grid-cols-3">
        <ListEditor title="Facts (remembered choices)" hint="e.g. king took the safe road" listKey="facts" items={facts} graphJson={graphJson} onChange={onChange} disabled={off} />
        <ListEditor title="Shared moments" hint="e.g. the broken bridge" listKey="moments" items={moments} graphJson={graphJson} onChange={onChange} disabled={off} />
        <ListEditor title="Endings" hint="e.g. the rain bell is found" listKey="endings" items={endings} graphJson={graphJson} onChange={onChange} disabled={off} />
      </div>

      {characters.length ? (
        <div className="space-y-3">
          <div className="flex flex-wrap gap-2">
            {characters.map((c) => (
              <button
                key={c.id}
                type="button"
                onClick={() => setCharacterId(c.id)}
                className={cn(
                  "flex items-center gap-2 rounded-lg border px-3 py-1.5 text-sm",
                  selected?.id === c.id ? "border-orange-500 bg-orange-500/10" : "border-border hover:bg-muted/50"
                )}
              >
                {c.imageUrl ? <img src={c.imageUrl} alt="" className="h-7 w-7 rounded-full object-cover" /> : null}
                {c.name || c.id}
              </button>
            ))}
          </div>
          {selected ? (
            <CharacterSection character={selected} graphJson={graphJson} onChange={onChange} disabled={off} />
          ) : null}
          {selected
            ? scenes.map((s) => (
                <SceneCard
                  key={s.id}
                  scene={s}
                  character={selected}
                  facts={facts}
                  moments={moments}
                  endings={endings}
                  graphJson={graphJson}
                  onChange={onChange}
                  disabled={off}
                  onDrawOptions={() => void generate("options", [s.id])}
                />
              ))
            : null}
        </div>
      ) : (
        <p className="text-xs text-muted-foreground">Add characters above, or make an AI draft.</p>
      )}

      <div className="space-y-1.5">
        {problems.length === 0 ? (
          <p className="flex items-center gap-1.5 text-sm text-emerald-600">
            <CheckCircle2 className="h-4 w-4" aria-hidden /> Ready to play.
          </p>
        ) : (
          <>
            <p className="flex items-center gap-1.5 text-sm font-medium text-amber-600">
              <AlertTriangle className="h-4 w-4" aria-hidden /> Still to do ({problems.length})
            </p>
            <ul className="list-disc pl-5 text-xs text-muted-foreground space-y-0.5">
              {problems.slice(0, 20).map((p) => (
                <li key={p}>{p}</li>
              ))}
              {problems.length > 20 ? <li>…and {problems.length - 20} more</li> : null}
            </ul>
          </>
        )}
      </div>
    </div>
  );
}

function DraftSection({
  storyId,
  hasContent,
  language,
  age,
  disabled,
  onBusy,
  onDraft,
  notify,
}: {
  storyId: number;
  hasContent: boolean;
  language?: string;
  age?: number;
  disabled?: boolean;
  onBusy: (busy: boolean) => void;
  onDraft: (json: string) => void;
  notify: Props["notify"];
}) {
  const [idea, setIdea] = useState("");
  const [count, setCount] = useState(2);
  const [decisions, setDecisions] = useState(2);
  const run = async () => {
    if (!idea.trim()) return;
    if (hasContent && !window.confirm("Replace the current story with a new AI draft? (Nothing is saved until you press Save.)")) return;
    onBusy(true);
    try {
      const r = await api.admin.playTheStoryDraft(storyId, { idea, characterCount: count, decisionsPerCharacter: decisions, age, language });
      onDraft(r.interactiveGraph);
    } catch (e) {
      notify("error", "AI draft failed", e instanceof Error ? e.message : String(e));
    } finally {
      onBusy(false);
    }
  };
  return (
    <div className="space-y-2 rounded-md border border-border/70 bg-background/60 p-3">
      <Label htmlFor="pts-idea" className="flex items-center gap-1.5">
        <Sparkles className="h-4 w-4 text-orange-500" aria-hidden /> AI draft from an idea
      </Label>
      <Textarea
        id="pts-idea"
        value={idea}
        onChange={(e) => setIdea(e.target.value)}
        placeholder="e.g. A kind king and his sparrow friend search for the magic rain bell to bring rain back to their kingdom."
        className="min-h-[64px]"
        disabled={disabled}
      />
      <div className="flex flex-wrap items-end gap-3">
        <label className="text-xs">
          Characters
          <select value={count} onChange={(e) => setCount(Number(e.target.value))} disabled={disabled} className="ml-2 h-8 rounded-md border border-input bg-background px-2 text-sm">
            <option value={2}>2</option>
            <option value={3}>3</option>
          </select>
        </label>
        <label className="text-xs">
          Decisions per character
          <select value={decisions} onChange={(e) => setDecisions(Number(e.target.value))} disabled={disabled} className="ml-2 h-8 rounded-md border border-input bg-background px-2 text-sm">
            <option value={1}>1</option>
            <option value={2}>2</option>
            <option value={3}>3</option>
          </select>
        </label>
        <Button type="button" size="sm" onClick={() => void run()} disabled={disabled || !idea.trim()}>
          <Sparkles className="h-4 w-4 mr-1" aria-hidden /> Write draft
        </Button>
      </div>
      <p className="text-[11px] text-muted-foreground">
        Language {language || "of the story"}, age {age ?? "of the story"}. The draft is checked for child safety and
        nothing is saved until you press Save.
      </p>
    </div>
  );
}

function ListEditor({
  title,
  hint,
  listKey,
  items,
  graphJson,
  onChange,
  disabled,
}: {
  title: string;
  hint: string;
  listKey: ListKey;
  items: { id: string; label: string }[];
  graphJson: string;
  onChange: (json: string) => void;
  disabled?: boolean;
}) {
  const [text, setText] = useState("");
  const add = () => {
    if (!text.trim()) return;
    onChange(addListItem(graphJson, listKey, text.trim()));
    setText("");
  };
  return (
    <div className="space-y-1.5 rounded-md border border-border/70 p-2.5">
      <p className="text-xs font-semibold">{title}</p>
      {items.map((it) => (
        <div key={it.id} className="flex items-center gap-1.5">
          <Input
            value={it.label}
            onChange={(e) => onChange(renameListItem(graphJson, listKey, it.id, e.target.value))}
            disabled={disabled}
            className="h-8 text-xs"
            title={it.id}
          />
          <Button
            type="button"
            size="icon-sm"
            variant="ghost"
            className="h-8 w-8 shrink-0"
            disabled={disabled}
            onClick={() => onChange(removeListItem(graphJson, listKey, it.id))}
            aria-label={`Remove ${it.label}`}
          >
            <Trash2 className="h-3.5 w-3.5" aria-hidden />
          </Button>
        </div>
      ))}
      <div className="flex items-center gap-1.5">
        <Input value={text} onChange={(e) => setText(e.target.value)} placeholder={hint} disabled={disabled} className="h-8 text-xs" onKeyDown={(e) => e.key === "Enter" && (e.preventDefault(), add())} />
        <Button type="button" size="icon-sm" variant="outline" className="h-8 w-8 shrink-0" disabled={disabled || !text.trim()} onClick={add} aria-label="Add">
          <Plus className="h-3.5 w-3.5" aria-hidden />
        </Button>
      </div>
    </div>
  );
}

function CharacterSection({
  character,
  graphJson,
  onChange,
  disabled,
}: {
  character: PlayCharacter;
  graphJson: string;
  onChange: (json: string) => void;
  disabled?: boolean;
}) {
  return (
    <div className="grid gap-3 rounded-md border border-border/70 bg-background/60 p-3 md:grid-cols-[auto_1fr]">
      <div className="flex gap-2">
        <Picture url={character.imageUrl} label="Portrait" round />
        <Picture url={character.thinkingUrl} label="Thinking" round />
      </div>
      <div className="space-y-2">
        <div className="space-y-1">
          <Label htmlFor={`pts-look-${character.id}`}>How {character.name} looks (English, for pictures)</Label>
          <Textarea
            id={`pts-look-${character.id}`}
            value={character.appearance}
            onChange={(e) => onChange(setCharacterField(graphJson, character.id, "appearance", e.target.value))}
            placeholder="e.g. a young kind king about 25, warm brown skin, short wavy black hair, small moustache, golden crown with a green gem, royal blue silk kurta"
            className="min-h-[56px] text-xs"
            disabled={disabled}
          />
        </div>
        <div className="space-y-1">
          <Label htmlFor={`pts-transform-${character.id}`}>Transformation line (when the child becomes {character.name})</Label>
          <Input
            id={`pts-transform-${character.id}`}
            value={character.transformText}
            onChange={(e) => onChange(setCharacterField(graphJson, character.id, "transformText", e.target.value))}
            placeholder={`e.g. இப்போது நீ தான் ${character.name}!`}
            disabled={disabled}
          />
        </div>
      </div>
    </div>
  );
}

function SceneCard({
  scene,
  character,
  facts,
  moments,
  endings,
  graphJson,
  onChange,
  disabled,
  onDrawOptions,
}: {
  scene: PlayScene;
  character: PlayCharacter;
  facts: { id: string; label: string }[];
  moments: { id: string; label: string }[];
  endings: { id: string; label: string }[];
  graphJson: string;
  onChange: (json: string) => void;
  disabled?: boolean;
  onDrawOptions: () => void;
}) {
  const decision = scene.choices.length > 0;
  return (
    <div className="space-y-2 rounded-md border border-border/70 p-3">
      <div className="flex flex-wrap items-center gap-2">
        <span className="rounded bg-muted px-1.5 py-0.5 font-mono text-[11px]">{scene.id}</span>
        <span className="text-xs text-muted-foreground">{decision ? "Decision" : scene.nextSegmentId ? `→ ${scene.nextSegmentId}` : "Ending"}</span>
        <label className="ml-auto text-xs">
          Shared moment
          <select
            value={scene.moment}
            onChange={(e) => onChange(setSceneField(graphJson, scene.id, "moment", e.target.value))}
            disabled={disabled}
            className="ml-1.5 h-7 rounded-md border border-input bg-background px-1.5 text-xs"
          >
            <option value="">—</option>
            {moments.map((m) => (
              <option key={m.id} value={m.id}>
                {m.label || m.id}
              </option>
            ))}
          </select>
        </label>
        {!decision && !scene.nextSegmentId ? (
          <label className="text-xs">
            Ending
            <select
              value={scene.ending}
              onChange={(e) => onChange(setSceneField(graphJson, scene.id, "ending", e.target.value))}
              disabled={disabled}
              className="ml-1.5 h-7 rounded-md border border-input bg-background px-1.5 text-xs"
            >
              <option value="">—</option>
              {endings.map((m) => (
                <option key={m.id} value={m.id}>
                  {m.label || m.id}
                </option>
              ))}
            </select>
          </label>
        ) : null}
      </div>
      <p className="line-clamp-2 text-xs text-muted-foreground">{scene.text || "(no narration yet — write it in Characters above)"}</p>

      {decision ? (
        <>
          <div className="space-y-1">
            <Label htmlFor={`pts-thought-${scene.id}`} className="flex items-center gap-1.5">
              <Brain className="h-3.5 w-3.5" aria-hidden /> Thought bubble — what {character.name} wonders
            </Label>
            <Input
              id={`pts-thought-${scene.id}`}
              value={scene.thought}
              onChange={(e) => onChange(setSceneField(graphJson, scene.id, "thought", e.target.value))}
              placeholder="e.g. மழைமணியைத் தேடிச் செல்லலாமா, இல்லை அரண்மனையிலேயே இருக்கலாமா?"
              disabled={disabled}
            />
          </div>
          <DecisionPreview scene={scene} character={character} />
          <div className="grid gap-2 md:grid-cols-2">
            {scene.choices.map((ch) => (
              <div key={ch.id} className="flex gap-2 rounded-md border border-border/60 p-2">
                <Picture url={ch.imageUrl} label="Option" />
                <div className="min-w-0 flex-1 space-y-1.5">
                  <p className="text-xs font-medium">{ch.label || ch.id}</p>
                  <p className="text-[11px] text-muted-foreground">→ {ch.nextSegmentId || "?"}</p>
                  {facts.map((f) => (
                    <div key={f.id} className="flex flex-wrap items-center gap-1 text-[11px]">
                      <span className="truncate max-w-[9rem]" title={f.id}>{f.label || f.id}:</span>
                      <FactSelect
                        label="remembers"
                        value={ch.sets[f.id]}
                        disabled={disabled}
                        onChange={(v) => onChange(setChoiceFact(graphJson, scene.id, ch.id, "sets", f.id, v))}
                      />
                      <FactSelect
                        label="only if"
                        value={ch.requires[f.id]}
                        disabled={disabled}
                        onChange={(v) => onChange(setChoiceFact(graphJson, scene.id, ch.id, "requires", f.id, v))}
                      />
                    </div>
                  ))}
                </div>
              </div>
            ))}
          </div>
          <Button type="button" size="sm" variant="ghost" disabled={disabled} onClick={onDrawOptions}>
            <ImageIcon className="h-3.5 w-3.5 mr-1" aria-hidden /> Draw this decision&apos;s option pictures
          </Button>
        </>
      ) : null}
    </div>
  );
}

/** Fact on a choice: not used / true / false. */
function FactSelect({ label, value, onChange, disabled }: { label: string; value: FactValue; onChange: (v: FactValue) => void; disabled?: boolean }) {
  return (
    <select
      value={value === undefined ? "" : String(value)}
      onChange={(e) => onChange(e.target.value === "" ? undefined : e.target.value === "true")}
      disabled={disabled}
      className="h-6 rounded border border-input bg-background px-1 text-[11px]"
      aria-label={label}
    >
      <option value="">{label}: —</option>
      <option value="true">{label}: yes</option>
      <option value="false">{label}: no</option>
    </select>
  );
}

/** Small version of the app's decision screen: thinking character, thought cloud and option cards. */
function DecisionPreview({ scene, character }: { scene: PlayScene; character: PlayCharacter }) {
  const thinker = character.thinkingUrl || character.imageUrl;
  return (
    <div className="rounded-lg bg-[#0b0f1e] p-3 text-white">
      <p className="text-[10px] uppercase tracking-wide text-white/50 mb-2">App preview</p>
      <div className="flex flex-col items-center gap-2">
        <div className="rounded-2xl bg-white px-3 py-1.5 text-center text-xs font-semibold text-[#2a2140] max-w-xs">
          {scene.thought || scene.question || "(thought bubble)"}
        </div>
        <div className="h-16 w-16 overflow-hidden rounded-full border-2 border-white/80 bg-violet-600">
          {thinker ? <img src={thinker} alt="" className="h-full w-full object-cover" /> : null}
        </div>
        <div className="flex w-full justify-center gap-2">
          {scene.choices.map((ch) => (
            <div key={ch.id} className="w-28 overflow-hidden rounded-xl border-2 border-orange-300/70 bg-[#1e2a32]">
              <div className="aspect-square bg-gradient-to-br from-violet-600 to-orange-400">
                {ch.imageUrl ? <img src={ch.imageUrl} alt="" className="h-full w-full object-cover" /> : null}
              </div>
              <p className="px-1.5 py-1 text-center text-[10px] font-semibold leading-tight">{ch.label}</p>
            </div>
          ))}
        </div>
      </div>
    </div>
  );
}

function Picture({ url, label, round }: { url: string; label: string; round?: boolean }) {
  return (
    <div className="flex flex-col items-center gap-1">
      <div className={cn("h-16 w-16 overflow-hidden border border-border bg-muted", round ? "rounded-full" : "rounded-md")}>
        {url ? <img src={url} alt={label} className="h-full w-full object-cover" /> : null}
      </div>
      <span className="text-[10px] text-muted-foreground">{url ? label : `No ${label.toLowerCase()}`}</span>
    </div>
  );
}
