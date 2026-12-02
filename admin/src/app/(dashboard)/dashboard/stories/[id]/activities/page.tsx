"use client";

/**
 * 🎮 Activities of one story (2026-12-01): simple games that pop up after a scene while the story plays, made with
 * the game types the app already has (no new mechanics). Each scene shows its activity or "+ Add activity"; the
 * existing StoryActivityEditor edits it; "✨ AI" asks the backend (StoryActivitySuggestService) for activities that
 * fit the story's own scenes, which the editor reviews before anything is saved. Save writes the graph back with the
 * normal story update (status kept, no pipeline); "Record Tamixa's lines" makes the voice for the new lines.
 */

import { useCallback, useEffect, useMemo, useState } from "react";
import Link from "next/link";
import { useParams } from "next/navigation";
import { Loader2, Mic, Plus, Save, Sparkles } from "lucide-react";
import { PageHeader } from "@/components/layout/page-header";
import { Button } from "@/components/ui/button";
import { Card, CardContent } from "@/components/ui/card";
import { Input } from "@/components/ui/input";
import { Textarea } from "@/components/ui/textarea";
import { addSceneAfter, deleteScene, scenesInOrder, setSceneText } from "@/lib/story-scene-edit";
import { StoryActivityEditor } from "@/components/story-activity-editor";
import { SimpleActivityBuilder } from "@/components/simple-activity-builder";
import { api, type SuggestedActivity } from "@/lib/api";
import { useAuth } from "@/contexts/auth-context";
import { canManageStories } from "@/lib/admin-roles";
import { activityType } from "@/lib/activity-registry";
import {
  companionSpokenSegmentIds,
  emptyStoryActivity,
  parseGraph,
  readCompanion,
  readScenes,
  readStoryActivity,
  setStoryActivity,
  storyActivityProblems,
  type CharacterScene,
} from "@/lib/interactive-characters";
import type { CreateLibraryStoryRequest, LibraryStorySummary } from "@/types/api";

type Json = Record<string, unknown>;
type Story = LibraryStorySummary & { content: string; moral?: string | null; interactiveGraph?: unknown };

/** The simple activities offered here (all already built in the app). */
const SIMPLE_TYPES: { type: string; emoji: string; ta: string; en: string }[] = [
  { type: "choice", emoji: "✅", ta: "சரியானதைத் தேர்ந்தெடு", en: "Pick the right answer" },
  { type: "counting", emoji: "🔢", ta: "எண்ணு", en: "Count and tap the number" },
  { type: "memory_game", emoji: "🃏", ta: "ஜோடி கண்டுபிடி", en: "Find the matching pairs" },
  { type: "hidden_object", emoji: "🔍", ta: "மறைந்ததைக் கண்டுபிடி", en: "Find it in a picture (needs a picture)" },
  { type: "jigsaw_puzzle", emoji: "🧩", ta: "புதிர் படம்", en: "Put the picture together (needs a picture)" },
];

function graphText(raw: unknown): string {
  if (typeof raw === "string") return raw;
  return raw && typeof raw === "object" ? JSON.stringify(raw) : "";
}

/**
 * The story's scenes in playing order (narrated scenes, not Tamixa's helper lines). Works for character stories and
 * for narrated stories whose scenes have no characterId.
 */
function storyScenes(graph: Json, raw: string): CharacterScene[] {
  const segs = (graph.segments ?? {}) as Record<string, Json>;
  const str = (v: unknown) => (typeof v === "string" ? v : "");
  return scenesInOrder(raw).map((id) => {
    const s = segs[id];
    const withOwner = str(s.characterId) ? readScenes(graph, str(s.characterId)).find((x) => x.id === id) : undefined;
    return (
      withOwner ?? {
        id,
        characterId: "",
        text: str(s.text),
        question: "",
        audioUrl: str(s.audioUrl),
        answerPrompt: "",
        askedBy: "",
        nextSegmentId: str(s.nextSegmentId),
        // Decision scenes keep their choices so the page knows they can't also have an activity.
        choices: (Array.isArray(s.choices) ? (s.choices as Json[]) : []).map((c) => ({
          ...c,
          id: str(c.id),
          label: str(c.label),
          nextSegmentId: str(c.nextSegmentId),
        })),
        ...(str(s.activitySegmentId) ? { activitySegmentId: str(s.activitySegmentId) } : {}),
      }
    );
  });
}

/** The selected scene's story text, editable; applied when the box loses focus. */
function SceneTextEditor({ text, onApply }: { text: string; onApply: (t: string) => void }) {
  const [value, setValue] = useState(text);
  useEffect(() => setValue(text), [text]);
  return (
    <Textarea
      rows={5}
      value={value}
      onChange={(e) => setValue(e.target.value)}
      onBlur={() => value !== text && onApply(value)}
      className="text-sm leading-relaxed"
    />
  );
}

function ActivityPreview({ type, config }: { type: string; config: Json }) {
  if (type === "choice") {
    const opts = (Array.isArray(config.options) ? config.options : []) as Json[];
    return (
      <div className="space-y-2">
        <p className="text-sm font-semibold">{String(config.question ?? "")}</p>
        <div className="flex flex-wrap gap-2">
          {opts.map((o, i) => (
            <span key={i} className={`rounded-lg border px-3 py-1.5 text-sm ${o.correct ? "border-emerald-500 bg-emerald-50 dark:bg-emerald-950/30" : ""}`}>
              {String(o.emoji ?? "")} {String(o.label ?? "")}
            </span>
          ))}
        </div>
      </div>
    );
  }
  if (type === "counting") {
    const n = Math.max(0, Math.min(20, Number(config.count) || 0));
    return (
      <div className="space-y-2">
        <p className="text-sm font-semibold">{String(config.question ?? "")}</p>
        <p className="text-2xl tracking-widest">{String(config.emoji ?? "⭐").repeat(n)}</p>
        <p className="text-xs text-muted-foreground">Answer: {n}</p>
      </div>
    );
  }
  if (type === "memory_game") {
    const pairs = (Array.isArray(config.pairs) ? config.pairs : []) as Json[];
    return (
      <div className="flex flex-wrap gap-2">
        {pairs.map((p, i) => (
          <span key={i} className="rounded-lg border px-3 py-1.5 text-sm">{String(p.emoji ?? "")} {String(p.label ?? "")} ×2</span>
        ))}
      </div>
    );
  }
  return <p className="text-xs text-muted-foreground">Preview in the app.</p>;
}

export default function StoryActivitiesPage() {
  const params = useParams<{ id: string }>();
  const id = Number(params?.id);
  const { user } = useAuth();
  const canManage = canManageStories(user ?? null);

  const [story, setStory] = useState<Story | null>(null);
  const [graphJson, setGraphJson] = useState("");
  const [savedJson, setSavedJson] = useState("");
  const [selected, setSelected] = useState<string | null>(null);
  const [instruction, setInstruction] = useState("");
  const [count, setCount] = useState(3);
  const [suggestions, setSuggestions] = useState<SuggestedActivity[]>([]);
  const [busy, setBusy] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  useEffect(() => {
    if (!id) return;
    api.admin
      .getLibraryStory(id)
      .then((s) => {
        const g = graphText((s as Story).interactiveGraph);
        setStory(s as Story);
        setGraphJson(g);
        setSavedJson(g);
      })
      .catch((e) => setError(e instanceof Error ? e.message : "Could not open the story"));
  }, [id]);

  const parsed = useMemo(() => parseGraph(graphJson), [graphJson]);
  const graph = parsed.ok ? (parsed.graph as Json) : null;
  const scenes = useMemo(() => (graph ? storyScenes(graph, graphJson) : []), [graph, graphJson]);
  const hasCompanion = graph ? !!readCompanion(graph) : false;
  const dirty = graphJson !== savedJson;

  const activityOf = useCallback((sceneId: string) => (graph ? readStoryActivity(graph, sceneId) : undefined), [graph]);

  const request = useCallback(
    (g: string): CreateLibraryStoryRequest => ({
      title: story?.title ?? "",
      content: story?.content ?? "",
      theme: story?.theme ?? "",
      category: story?.category ?? null,
      language: story?.language ?? "ta",
      age: story?.age ?? 8,
      childName: (story as { childName?: string } | null)?.childName || "Child",
      moral: story?.moral ?? null,
      status: story?.status ?? "DRAFT",
      regenerateNarration: false,
      interactiveGraph: g,
    }),
    [story],
  );

  async function save(): Promise<boolean> {
    setError(null);
    setBusy("Saving…");
    try {
      await api.admin.updateLibraryStory(id, request(graphJson));
      setSavedJson(graphJson);
      setNotice("Saved. Record Tamixa's lines so the new activities have her voice.");
      return true;
    } catch (e) {
      setError(e instanceof Error ? e.message : "Saving failed");
      return false;
    } finally {
      setBusy(null);
    }
  }

  async function suggest() {
    setError(null);
    setNotice(null);
    setBusy("AI is reading the story and making activities… (about a minute)");
    try {
      const r = await api.admin.suggestStoryActivities(id, { instruction: instruction.trim() || undefined, count });
      setSuggestions(r.activities);
      if (r.activities.length === 0) setNotice("No suggestions this time. Try again or change the instruction.");
    } catch (e) {
      setError(e instanceof Error ? e.message : "Suggestions failed");
    } finally {
      setBusy(null);
    }
  }

  /** The "+ Add activity" prompt box: AI makes one activity for this scene. Unsaved scene edits are saved first. */
  async function makeActivity(sceneId: string, prompt: string) {
    if (dirty && !(await save())) throw new Error("Save the story first, then try again.");
    const r = await api.admin.suggestStoryActivities(id, { sceneId, instruction: prompt, count: 1 });
    const s = r.activities[0];
    if (!s) throw new Error("No activity came back. Try saying it another way.");
    return { ...emptyStoryActivity(s.type), title: s.title, intro: s.intro, success: s.success, retry: s.retry, config: s.config };
  }

  function addSuggestion(s: SuggestedActivity) {
    const a = { ...emptyStoryActivity(s.type), title: s.title, intro: s.intro, success: s.success, retry: s.retry, config: s.config };
    setGraphJson((g) => setStoryActivity(g, s.afterSceneId, a));
    setSuggestions((list) => list.filter((x) => x !== s));
    setSelected(s.afterSceneId);
  }

  /**
   * Records every voice that is missing: scene narration (the narrator's voice) and Tamixa's lines (her voice), one
   * at a time, saving after each, so nothing is lost if the page closes.
   */
  async function recordMissing() {
    if (!graph) return;
    if (dirty && !(await save())) return;
    setError(null);
    const segs = graph.segments as Record<string, Json>;
    const needs = (sid: string) => String(segs[sid]?.text ?? "").trim() && !String(segs[sid]?.audioUrl ?? "").trim();
    const companionIds = new Set(companionSpokenSegmentIds(graph));
    const tamixaVoice = readCompanion(graph)?.voiceProfile?.trim() || "default";
    // "default" lets the backend use the story's own narrator (graph "narratorVoice", e.g. Leda); sending the name
    // itself would be read as an unknown voice profile and fall back to the app's default narrator.
    const narratorVoice = "default";
    const todo = [
      ...scenes.map((sc) => sc.id).filter(needs).map((sid) => ({ sid, voice: narratorVoice, what: "scene" })),
      ...Array.from(companionIds).filter(needs).map((sid) => ({ sid, voice: tamixaVoice, what: "Tamixa" })),
    ];
    if (todo.length === 0) {
      setNotice("Every scene and every Tamixa line already has its voice.");
      return;
    }
    let g = graphJson;
    try {
      for (let i = 0; i < todo.length; i++) {
        const { sid, voice, what } = todo[i];
        setBusy(`Recording ${i + 1} of ${todo.length} (${what} ${sid})…`);
        const res = await api.admin.generateInteractiveSegmentAudio(id, {
          language: story?.language ?? "ta",
          voiceProfile: voice,
          interactiveGraph: g,
          segments: [{ segmentId: sid, text: String(segs[sid].text), overwriteExisting: true }],
        });
        if (res.failed?.length) throw new Error(`${sid} could not be recorded: ${res.failed[0].message ?? "unknown error"}`);
        g = res.interactiveGraph;
        await api.admin.updateLibraryStory(id, request(g));
        setGraphJson(g);
        setSavedJson(g);
      }
      setNotice(`Recorded ${todo.length} voice(s). The story is ready in the app.`);
    } catch (e) {
      setError(e instanceof Error ? e.message : "Recording stopped");
    } finally {
      setBusy(null);
    }
  }

  function addScene(afterId: string) {
    const r = addSceneAfter(graphJson, afterId, "");
    if (!r.id) return;
    setGraphJson(r.json);
    setSelected(r.id);
  }

  function removeScene(sceneId: string) {
    if (!window.confirm(`Delete scene ${sceneId} and its activity? The story will go straight to the next scene.`)) return;
    setGraphJson((g) => deleteScene(g, sceneId));
    setSelected(null);
  }

  if (!canManage) return <p className="text-sm text-muted-foreground">You need story-management access.</p>;
  if (!story) return error ? <p className="text-sm text-destructive">{error}</p> : <p className="flex items-center gap-2 text-sm text-muted-foreground"><Loader2 className="h-4 w-4 animate-spin" />Opening the story…</p>;

  const selScene = scenes.find((s) => s.id === selected) ?? null;
  const activityCount = scenes.filter((s) => activityOf(s.id)).length;

  return (
    <div className="space-y-5">
      <PageHeader title={`📖 Story & 🎮 activities · ${story.title ?? `Story ${id}`}`} description="The story's scenes in order, with simple games that pop up in between." breadcrumbs />

      {error && <p className="rounded-lg bg-destructive/10 px-4 py-3 text-sm text-destructive">{error}</p>}
      {notice && <p className="rounded-lg bg-emerald-50 px-4 py-3 text-sm text-emerald-900 dark:bg-emerald-950/30 dark:text-emerald-200">{notice}</p>}
      {busy && <p className="flex items-center gap-2 text-sm text-muted-foreground"><Loader2 className="h-4 w-4 animate-spin" />{busy}</p>}

      <Card>
        <CardContent className="flex flex-wrap items-end gap-3 p-4">
          <div className="min-w-[260px] flex-1">
            <label className="mb-1 block text-xs font-semibold">✨ AI: add activities from this story (optional instruction)</label>
            <Input value={instruction} onChange={(e) => setInstruction(e.target.value)} placeholder="e.g. road safety, easy for age 6" maxLength={500} />
          </div>
          <div>
            <label className="mb-1 block text-xs font-semibold">How many</label>
            <select value={count} onChange={(e) => setCount(Number(e.target.value))} className="h-10 rounded-md border bg-background px-3 text-sm">
              {[1, 2, 3, 4, 5].map((n) => <option key={n} value={n}>{n}</option>)}
            </select>
          </div>
          <Button onClick={suggest} disabled={!!busy || scenes.length === 0}><Sparkles className="mr-2 h-4 w-4" />Suggest</Button>
          <div className="ml-auto flex gap-2">
            <Button variant="outline" onClick={recordMissing} disabled={!!busy}><Mic className="mr-2 h-4 w-4" />Record missing voices</Button>
            <Button onClick={save} disabled={!dirty || !!busy}><Save className="mr-2 h-4 w-4" />{dirty ? "Save" : "Saved"}</Button>
          </div>
        </CardContent>
      </Card>

      {suggestions.length > 0 && (
        <Card>
          <CardContent className="space-y-3 p-4">
            <h2 className="font-semibold">AI suggestions · review, then add the ones you like</h2>
            <div className="grid gap-3 md:grid-cols-2">
              {suggestions.map((s, i) => (
                <div key={i} className="space-y-2 rounded-xl border p-3">
                  <div className="flex items-center gap-2 text-sm">
                    <span className="font-semibold text-primary">after {s.afterSceneId}</span>
                    <span className="rounded-full bg-muted px-2 py-0.5 text-xs">{SIMPLE_TYPES.find((t) => t.type === s.type)?.emoji} {activityType(s.type)?.label ?? s.type}</span>
                  </div>
                  <p className="text-sm font-semibold">{s.title}</p>
                  <p className="text-xs text-muted-foreground">Tamixa: {s.intro}</p>
                  <ActivityPreview type={s.type} config={s.config} />
                  <div className="flex gap-2">
                    <Button size="sm" onClick={() => addSuggestion(s)} disabled={!!activityOf(s.afterSceneId)}>
                      <Plus className="mr-1 h-4 w-4" />{activityOf(s.afterSceneId) ? "Scene already has one" : "Add to story"}
                    </Button>
                    <Button size="sm" variant="ghost" onClick={() => setSuggestions((l) => l.filter((x) => x !== s))}>Skip</Button>
                  </div>
                </div>
              ))}
            </div>
          </CardContent>
        </Card>
      )}

      <div className="grid gap-4 lg:grid-cols-[minmax(0,380px)_1fr]">
        <Card>
          <CardContent className="space-y-2 p-4">
            <h2 className="font-semibold">Story · {scenes.length} scenes · {activityCount} activities</h2>
            {scenes.length === 0 && <p className="text-sm text-muted-foreground">This story has no scenes yet.</p>}
            <div className="max-h-[70vh] space-y-2 overflow-auto pr-1">
              {scenes.map((s) => {
                const a = activityOf(s.id);
                const problems = a ? storyActivityProblems(s.id, a) : [];
                return (
                  <div key={s.id} className={`rounded-xl border p-3 text-sm ${selected === s.id ? "border-primary" : ""}`}>
                    <button type="button" onClick={() => setSelected(s.id)} className="flex w-full gap-2 text-left">
                      <span className="font-semibold text-primary">{scenes.indexOf(s) + 1}</span>
                      <span className="line-clamp-2 flex-1 text-muted-foreground">{s.text || <i>(empty scene: write its story)</i>}</span>
                      {!s.audioUrl && <span className="shrink-0 text-[11px] text-amber-700" title="Not recorded yet">🎙 needs voice</span>}
                    </button>
                    {a ? (
                      <button type="button" onClick={() => setSelected(s.id)} className="mt-2 flex w-full items-center gap-2 rounded-lg border border-amber-300 bg-amber-50 px-2 py-1.5 text-left text-xs dark:bg-amber-950/30">
                        {SIMPLE_TYPES.find((t) => t.type === a.type)?.emoji ?? "🎮"} <b>{a.title || activityType(a.type)?.label}</b>
                        <span className={`ml-auto ${problems.length ? "text-destructive" : "text-emerald-700"}`}>
                          {problems.length ? `${problems.length} to fix` : "✓ ready"}
                        </span>
                      </button>
                    ) : (
                      s.choices.length === 0 && (
                        <button type="button" onClick={() => setSelected(s.id)} className="mt-2 w-full rounded-lg border border-dashed px-2 py-1.5 text-xs text-muted-foreground hover:border-primary hover:text-primary">
                          + Add activity
                        </button>
                      )
                    )}
                  </div>
                );
              })}
            </div>
          </CardContent>
        </Card>

        <Card>
          <CardContent className="space-y-4 p-4">
            {!selScene && (
              <div className="space-y-2 text-sm text-muted-foreground">
                <p className="text-base font-semibold text-foreground">How it works</p>
                <p>1. The left side is the story, scene by scene. Click a scene to change its words, add a scene after it, or delete it.</p>
                <p>2. Under a scene, press <b>+ Add activity</b> for a small game: choose the game, write the words and Tamixa&apos;s lines.</p>
                <p>3. Press <b>Save</b>, then <b>Record missing voices</b>. Or let <b>✨ Suggest</b> make activities from the story.</p>
              </div>
            )}
            {selScene && (
              <div className="space-y-2 rounded-xl border p-3">
                <div className="flex items-center justify-between">
                  <h3 className="text-sm font-semibold">📖 Scene {scenes.indexOf(selScene) + 1}: the story</h3>
                  <span className="text-[11px] text-muted-foreground">{selScene.audioUrl ? "🎙 recorded" : "🎙 needs voice"}</span>
                </div>
                <SceneTextEditor text={selScene.text} onApply={(t) => setGraphJson((g) => setSceneText(g, selScene.id, t))} />
                <p className="text-[11px] text-muted-foreground">Changing the words means this scene&apos;s voice is recorded again.</p>
                <div className="flex flex-wrap gap-2">
                  <Button size="sm" variant="outline" onClick={() => addScene(selScene.id)}><Plus className="mr-1 h-4 w-4" />Add a scene after this</Button>
                  <Button size="sm" variant="ghost" className="text-destructive" onClick={() => removeScene(selScene.id)} disabled={scenes.length <= 1}>Delete scene</Button>
                </div>
              </div>
            )}
            {selScene && selScene.choices.length > 0 && (
              <p className="rounded-lg bg-muted px-3 py-2 text-xs text-muted-foreground">This scene asks a question with answers, so it can&apos;t also have an activity. Change it in the Advanced editor.</p>
            )}
            {selScene && selScene.choices.length === 0 && (
              <SimpleActivityBuilder
                key={selScene.id}
                sceneId={selScene.id}
                sceneLabel={String(scenes.indexOf(selScene) + 1)}
                sceneText={selScene.text}
                activity={activityOf(selScene.id)}
                onChange={(a) => setGraphJson((g) => setStoryActivity(g, selScene.id, a))}
                onSave={save}
                onMake={(p) => makeActivity(selScene.id, p)}
                saving={!!busy}
                dirty={dirty}
                advanced={<StoryActivityEditor graphJson={graphJson} scene={selScene} hasCompanion={hasCompanion} onJsonChange={setGraphJson} disabled={!!busy} />}
              />
            )}
          </CardContent>
        </Card>
      </div>

      <div className="flex justify-between">
        <Link href="/dashboard/stories"><Button variant="outline">Back to the story list</Button></Link>
        <Button onClick={save} disabled={!dirty || !!busy}><Save className="mr-2 h-4 w-4" />{dirty ? "Save changes" : "Saved"}</Button>
      </div>
    </div>
  );
}
