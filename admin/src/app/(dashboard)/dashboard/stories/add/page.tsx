"use client";

/**
 * "கதை சேர் · Add a story" (2026-12-01): a guided page so a non-coder can add a story without the developer editor.
 * The group comes first (narrated vs decision), then simple steps. Phase 1 covers narrated stories (கதை கேளு,
 * எதிர் புதிர்): paste the script → details → record each scene → cover → check. Decision stories (சொல்லியடி) get
 * their own flow with a choice map next; until then they point to the advanced editor.
 *
 * Saving uses the existing admin API: POST/PUT /admin/stories (DRAFT, regenerateNarration=false, so no pipeline
 * runs), interactive-segments/generate-audio one scene at a time (the graph is saved after every scene, so closing
 * the page loses nothing), regenerate-cover, and POST /stories/{id}/publish-narrated (no pipeline either).
 * ?id=<story> reopens a draft made here or by the content scripts.
 */

import { Suspense, useCallback, useEffect, useMemo, useRef, useState } from "react";
import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { ArrowLeft, ArrowRight, CheckCircle2, Circle, Loader2, Mic, Sparkles, XCircle } from "lucide-react";
import { PageHeader } from "@/components/layout/page-header";
import { Button } from "@/components/ui/button";
import { Card, CardContent } from "@/components/ui/card";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Textarea } from "@/components/ui/textarea";
import { api, getApiBaseUrl } from "@/lib/api";
import { useAuth } from "@/contexts/auth-context";
import { canManageStories } from "@/lib/admin-roles";
import {
  buildNarratedGraph,
  carryOverMedia,
  parseNarratedStory,
  scenesWithoutAudio,
  type NarratedStyle,
} from "@/lib/narrated-story-script";
import type { CreateLibraryStoryRequest } from "@/types/api";

/** The theme/category every narrated scene story uses (what the app's library rows expect for these stories). */
const NARRATED_THEME = "Learn · Simulator · Play the Story";

const SECTIONS: { style: NarratedStyle; ta: string; en: string; hint: string }[] = [
  { style: "kathai_kelu", ta: "கதை கேளு", en: "Storyteller", hint: "Imaginative stories and magic worlds, told scene after scene." },
  { style: "rashomon", ta: "எதிர் புதிர்", en: "Rashomon", hint: "One event, many sides; a real-life mystery with a twist." },
];

/** Narrator voices the content team uses (Gemini TTS voices). */
const VOICES: { id: string; hint: string }[] = [
  { id: "Leda", hint: "warm storyteller (used for most stories)" },
  { id: "Vindemiatrix", hint: "calm, grandmother-like" },
  { id: "Kore", hint: "bright and clear" },
  { id: "Charon", hint: "deep male voice" },
];

const STEPS = ["Section", "Paste story", "Details", "Record voice", "Cover", "Check"] as const;

type Group = "narrated" | "decision" | null;

function resolveMediaSrc(url: string | null | undefined): string | null {
  if (!url?.trim()) return null;
  const u = url.trim();
  if (u.startsWith("http://") || u.startsWith("https://")) return u;
  const base = getApiBaseUrl();
  return base ? `${base}${u.startsWith("/") ? "" : "/"}${u}` : u;
}

/** Turns a saved graph back into the paste format, so a draft can be reopened and edited here. */
function scriptFromGraph(graph: Record<string, unknown>): string {
  const segs = (graph.segments ?? {}) as Record<string, { title?: string; text?: string }>;
  const ids = Object.keys(segs).filter((k) => /^s\d+$/.test(k)).sort();
  const parts = ["## Summary (intro screen)", "", `> ${String(graph.summary ?? "")}`, "", "## Scenes", ""];
  for (const id of ids) parts.push(`**${id} · ${segs[id].title ?? id}**`, `> ${segs[id].text ?? ""}`, "");
  return parts.join("\n");
}

function parseGraph(raw: unknown): Record<string, unknown> | null {
  try {
    const g = typeof raw === "string" ? JSON.parse(raw) : raw;
    return g && typeof g === "object" ? (g as Record<string, unknown>) : null;
  } catch {
    return null;
  }
}

function AddStoryWizard() {
  const router = useRouter();
  const params = useSearchParams();
  const { user } = useAuth();
  const canManage = canManageStories(user ?? null);

  const [group, setGroup] = useState<Group>(null);
  const [step, setStep] = useState(0);
  const [style, setStyle] = useState<NarratedStyle>("kathai_kelu");
  const [script, setScript] = useState("");
  const [title, setTitle] = useState("");
  const [summary, setSummary] = useState("");
  const [age, setAge] = useState(8);
  const [mission, setMission] = useState("");
  const [prompts, setPrompts] = useState("");
  const [voice, setVoice] = useState("Leda");
  const [storyId, setStoryId] = useState<number | null>(null);
  const [graph, setGraph] = useState<Record<string, unknown> | null>(null);
  const [coverUrl, setCoverUrl] = useState<string | null>(null);
  const [coverPrompt, setCoverPrompt] = useState("");
  const [busy, setBusy] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [recording, setRecording] = useState<{ done: number; total: number; current?: string } | null>(null);
  const [published, setPublished] = useState(false);
  // Status of a reopened story; saves keep it, so editing a published story never unpublishes it.
  const [loadedStatus, setLoadedStatus] = useState<string>("DRAFT");
  const stopRef = useRef(false);

  const parsed = useMemo(() => parseNarratedStory(script), [script]);

  // Reopen a draft: ?id=123
  useEffect(() => {
    const id = Number(params?.get("id"));
    if (!id) return;
    setBusy("Opening the draft…");
    api.admin
      .getLibraryStory(id)
      .then((s) => {
        const g = parseGraph((s as { interactiveGraph?: unknown }).interactiveGraph);
        setStoryId(s.id);
        setGroup("narrated");
        setTitle(s.title ?? "");
        setSummary(s.content ?? "");
        setAge(s.age || 8);
        setMission((s as { postStoryMission?: string | null }).postStoryMission ?? "");
        setPrompts((s.parentDiscussionPrompts ?? []).join("\n"));
        setCoverUrl(s.coverImageUrl ?? null);
        setPublished(s.status === "PUBLISHED");
        setLoadedStatus(s.status || "DRAFT");
        if (g) {
          setGraph(g);
          setScript(scriptFromGraph(g));
          if (g.storyStyle === "rashomon" || g.storyStyle === "kathai_kelu") setStyle(g.storyStyle);
          if (typeof g.narratorVoice === "string") setVoice(g.narratorVoice);
        }
        setStep(3);
      })
      .catch((e) => setError(e instanceof Error ? e.message : "Could not open the draft"))
      .finally(() => setBusy(null));
  }, [params]);

  // Fill the details from the pasted script the first time.
  useEffect(() => {
    if (!summary && parsed.summary) setSummary(parsed.summary);
  }, [parsed.summary, summary]);

  const request = useCallback(
    (g: Record<string, unknown>): CreateLibraryStoryRequest => ({
      title: title.trim(),
      content: summary.trim() || parsed.summary,
      theme: NARRATED_THEME,
      category: NARRATED_THEME,
      language: "ta",
      age,
      childName: "Child",
      status: published ? "PUBLISHED" : loadedStatus,
      emotionMode: "CALM",
      regenerateNarration: false,
      parentDiscussionPrompts: prompts.split("\n").map((p) => p.trim()).filter(Boolean).slice(0, 10),
      postStoryMission: mission.trim() || null,
      interactiveGraph: JSON.stringify(g),
    }),
    [title, summary, parsed.summary, age, prompts, mission, published, loadedStatus],
  );

  /** Creates the draft or saves the new script/details, keeping audio for scenes whose text did not change. */
  const saveDraft = useCallback(async (): Promise<{ id: number; graph: Record<string, unknown> }> => {
    const next = carryOverMedia(buildNarratedGraph(parsed, { style, narratorVoice: voice }), graph);
    if (storyId == null) {
      const created = (await api.admin.createLibraryStory(request(next))) as { id: number };
      setStoryId(created.id);
      setGraph(next);
      router.replace(`/dashboard/stories/add?id=${created.id}`);
      return { id: created.id, graph: next };
    }
    await api.admin.updateLibraryStory(storyId, request(next));
    setGraph(next);
    return { id: storyId, graph: next };
  }, [parsed, style, voice, graph, storyId, request, router]);

  const missingAudio = graph ? scenesWithoutAudio(graph) : parsed.scenes.map((s) => s.id);

  async function recordAll() {
    setError(null);
    stopRef.current = false;
    try {
      const saved = await saveDraft();
      let g = saved.graph;
      const todo = scenesWithoutAudio(g);
      setRecording({ done: 0, total: todo.length });
      for (let i = 0; i < todo.length; i++) {
        if (stopRef.current) break;
        const id = todo[i];
        const seg = (g.segments as Record<string, { text: string }>)[id];
        setRecording({ done: i, total: todo.length, current: id });
        const res = await api.admin.generateInteractiveSegmentAudio(saved.id, {
          language: "ta",
          voiceProfile: "default",
          interactiveGraph: JSON.stringify(g),
          segments: [{ segmentId: id, text: seg.text, overwriteExisting: true }],
        });
        if (res.failed?.length) throw new Error(`Scene ${id} could not be recorded: ${res.failed[0].message ?? "unknown error"}`);
        g = parseGraph(res.interactiveGraph) ?? g;
        // Save after every scene: the generate call returns the graph but does not store it.
        await api.admin.updateLibraryStory(saved.id, request(g));
        setGraph(g);
        setRecording({ done: i + 1, total: todo.length });
      }
    } catch (e) {
      setError(e instanceof Error ? e.message : "Recording stopped");
    } finally {
      setRecording(null);
    }
  }

  async function rerecord(id: string) {
    if (!graph || storyId == null) return;
    const g = structuredClone(graph);
    delete (g.segments as Record<string, Record<string, unknown>>)[id].audioUrl;
    setGraph(g);
    await api.admin.updateLibraryStory(storyId, request(g));
  }

  async function makeCover() {
    if (storyId == null) return;
    setError(null);
    setBusy("Drawing the cover… (about a minute)");
    try {
      const s = await api.admin.regenerateLibraryStoryCover(storyId, true, coverPrompt.trim() || null);
      setCoverUrl(s.coverImageUrl ?? null);
    } catch (e) {
      setError(e instanceof Error ? e.message : "Cover failed");
    } finally {
      setBusy(null);
    }
  }

  async function publish() {
    if (storyId == null) return;
    setError(null);
    setBusy("Publishing…");
    try {
      await api.admin.publishNarratedStory(storyId);
      setPublished(true);
    } catch (e) {
      setError(e instanceof Error ? e.message : "Publish failed");
    } finally {
      setBusy(null);
    }
  }

  async function next() {
    setError(null);
    if (step === 2) {
      setBusy("Saving the draft…");
      try {
        await saveDraft();
      } catch (e) {
        setError(e instanceof Error ? e.message : "Saving failed");
        setBusy(null);
        return;
      }
      setBusy(null);
    }
    setStep((s) => Math.min(STEPS.length - 1, s + 1));
  }

  const canNext =
    step === 0 ? true :
    step === 1 ? parsed.scenes.length > 0 && parsed.problems.length === 0 :
    step === 2 ? title.trim().length > 0 && (summary.trim() || parsed.summary).length > 0 :
    true;

  if (!canManage) return <p className="text-sm text-muted-foreground">You need story-management access to add stories.</p>;

  // ---------------------------------------------------------------- group first
  if (group === null) {
    return (
      <div className="space-y-6">
        <PageHeader title="கதை சேர் · Add a story" description="Choose the kind of story first. Each kind has its own simple steps." breadcrumbs />
        <div className="grid gap-4 md:grid-cols-2">
          <button type="button" onClick={() => setGroup("narrated")} className="rounded-2xl border-2 border-border bg-card p-6 text-left hover:border-primary hover:bg-primary/5">
            <div className="text-2xl font-bold">📖 கதை சொல்லும் கதை</div>
            <div className="mt-1 text-sm font-medium text-muted-foreground">Narrated story: plays scene after scene, no choices</div>
            <div className="mt-3 text-sm">கதை கேளு, எதிர் புதிர். Paste the story, record the voice, add a cover, done.</div>
          </button>
          <button type="button" onClick={() => setGroup("decision")} className="rounded-2xl border-2 border-border bg-card p-6 text-left hover:border-primary hover:bg-primary/5">
            <div className="text-2xl font-bold">🔀 முடிவெடுக்கும் கதை</div>
            <div className="mt-1 text-sm font-medium text-muted-foreground">Decision story: the child chooses, many endings</div>
            <div className="mt-3 text-sm">சொல்லியடி: 3 decisions, 8 endings, built with a visual choice map.</div>
          </button>
        </div>
      </div>
    );
  }

  if (group === "decision") {
    return (
      <div className="space-y-6">
        <PageHeader title="🔀 முடிவெடுக்கும் கதை · Decision story" description="The guided flow with a visual choice map is coming next." breadcrumbs />
        <Card>
          <CardContent className="space-y-4 p-6 text-sm">
            <p>Decision stories (சொல்லியடி) need a choice map: 3 decision scenes, 2 choices each, and 8 endings. That guided flow is the next step of this page.</p>
            <p>Until then, use the advanced editor, or send the script to the content team.</p>
            <div className="flex gap-2">
              <Button variant="outline" onClick={() => setGroup(null)}><ArrowLeft className="mr-2 h-4 w-4" />Back</Button>
              <Link href="/dashboard/stories/new"><Button>Open the advanced editor</Button></Link>
            </div>
          </CardContent>
        </Card>
      </div>
    );
  }

  // ---------------------------------------------------------------- narrated steps
  const recorded = graph ? Object.keys((graph.segments ?? {}) as object).length - missingAudio.length : 0;
  const segs = (graph?.segments ?? {}) as Record<string, { title?: string; audioUrl?: string }>;
  const checks: { ok: boolean; label: string }[] = [
    { ok: parsed.scenes.length > 0 && parsed.problems.length === 0, label: `${parsed.scenes.length} scenes, all with narration` },
    { ok: title.trim().length > 0 && summary.trim().length > 0, label: "Title and summary" },
    { ok: storyId != null, label: storyId != null ? `Saved as draft (story ${storyId})` : "Saved as draft" },
    { ok: graph != null && missingAudio.length === 0, label: graph ? `${recorded} of ${recorded + missingAudio.length} scenes recorded` : "Scenes recorded" },
    { ok: !!coverUrl, label: "Cover picture" },
  ];

  return (
    <div className="space-y-5">
      <PageHeader title="📖 கதை சேர் · Narrated story" description={storyId ? `Draft story ${storyId}. Everything is saved as you go.` : "Paste, record, add a cover. Saved as you go."} breadcrumbs />

      <ol className="grid grid-cols-3 gap-2 md:grid-cols-6">
        {STEPS.map((s, i) => (
          <li key={s}>
            <button
              type="button"
              onClick={() => (i <= step || (storyId != null && i >= 3) ? setStep(i) : undefined)}
              className={`w-full rounded-xl border px-3 py-2 text-left text-xs ${i === step ? "border-primary bg-primary text-primary-foreground" : i < step ? "border-primary/30 bg-primary/10" : "border-border bg-card text-muted-foreground"}`}
            >
              <div className="text-base font-semibold">{i < step ? "✓" : i + 1}</div>
              {s}
            </button>
          </li>
        ))}
      </ol>

      {error && <p className="rounded-lg bg-destructive/10 px-4 py-3 text-sm text-destructive">{error}</p>}
      {busy && <p className="flex items-center gap-2 text-sm text-muted-foreground"><Loader2 className="h-4 w-4 animate-spin" />{busy}</p>}

      <Card>
        <CardContent className="space-y-4 p-6">
          {step === 0 && (
            <>
              <h2 className="text-lg font-semibold">1. எந்தப் பிரிவு? Which section of the app?</h2>
              <div className="grid gap-3 md:grid-cols-2">
                {SECTIONS.map((s) => (
                  <button key={s.style} type="button" onClick={() => setStyle(s.style)} className={`rounded-xl border-2 p-4 text-left ${style === s.style ? "border-primary bg-primary/5" : "border-border"}`}>
                    <div className="text-lg font-bold">{s.ta}</div>
                    <div className="text-xs font-medium text-muted-foreground">{s.en}</div>
                    <div className="mt-2 text-sm">{s.hint}</div>
                  </button>
                ))}
              </div>
              <p className="text-xs text-muted-foreground">Short moral stories (நீதிக் கதை) without scenes still use the advanced editor.</p>
            </>
          )}

          {step === 1 && (
            <>
              <h2 className="text-lg font-semibold">2. கதையை ஒட்டுங்க · Paste the story</h2>
              <p className="text-sm text-muted-foreground">Use the Tamixa story format: a <b>## Summary</b> with a <b>&gt;</b> line, then scenes like <b>**s01 · title**</b> followed by <b>&gt;</b> narration lines.</p>
              <Textarea value={script} onChange={(e) => setScript(e.target.value)} rows={14} className="font-mono text-sm" placeholder={"## Summary (intro screen)\n> …\n\n## Scenes\n**s01 · கதை ஆரம்பம்**\n> வாங்க, இன்னைக்கு ஒரு … கதை கேட்கலாம்…"} />
              {script.trim() && (
                <div className="space-y-2">
                  <div className="flex flex-wrap gap-2 text-xs">
                    <span className="rounded-full bg-primary/10 px-3 py-1 font-medium">{parsed.scenes.length} scenes</span>
                    <span className="rounded-full bg-primary/10 px-3 py-1 font-medium">{parsed.totalWords} words</span>
                    <span className="rounded-full bg-primary/10 px-3 py-1 font-medium">≈ {parsed.minutes} min</span>
                  </div>
                  {parsed.problems.map((p, i) => (
                    <p key={i} className="flex items-start gap-2 text-sm text-destructive"><XCircle className="mt-0.5 h-4 w-4 shrink-0" />{p.message}</p>
                  ))}
                  <div className="max-h-64 overflow-auto rounded-lg border">
                    {parsed.scenes.map((s) => (
                      <div key={s.id} className="flex gap-3 border-b px-3 py-2 text-sm last:border-b-0">
                        <span className="w-9 font-semibold text-primary">{s.id}</span>
                        <span className="flex-1">{s.title}</span>
                        <span className="text-xs text-muted-foreground">{s.words} words</span>
                      </div>
                    ))}
                  </div>
                </div>
              )}
            </>
          )}

          {step === 2 && (
            <>
              <h2 className="text-lg font-semibold">3. விவரங்கள் · Details</h2>
              <div><Label>Title</Label><Input value={title} onChange={(e) => setTitle(e.target.value)} placeholder="கதையோட பெயர்" /></div>
              <div><Label>Summary shown before the story</Label><Textarea value={summary} onChange={(e) => setSummary(e.target.value)} rows={3} /></div>
              <div className="grid gap-4 md:grid-cols-2">
                <div><Label>Age</Label><Input type="number" min={3} max={14} value={age} onChange={(e) => setAge(Number(e.target.value) || 8)} /></div>
                <div><Label>Home task for the child (optional)</Label><Input value={mission} onChange={(e) => setMission(e.target.value)} /></div>
              </div>
              <div><Label>Questions for parents (one per line, optional)</Label><Textarea value={prompts} onChange={(e) => setPrompts(e.target.value)} rows={3} /></div>
              <p className="text-xs text-muted-foreground">Next saves the story as a draft. It is not shown in the app until it is published.</p>
            </>
          )}

          {step === 3 && (
            <>
              <h2 className="text-lg font-semibold">4. குரல் பதிவு · Record the narration</h2>
              <div className="grid gap-2 md:grid-cols-4">
                {VOICES.map((v) => (
                  <button key={v.id} type="button" disabled={!!recording} onClick={() => setVoice(v.id)} className={`rounded-xl border-2 p-3 text-left text-sm ${voice === v.id ? "border-amber-500 bg-amber-50 dark:bg-amber-950/30" : "border-border"}`}>
                    <div className="font-semibold">{v.id}</div>
                    <div className="text-xs text-muted-foreground">{v.hint}</div>
                  </button>
                ))}
              </div>
              <div className="flex flex-wrap items-center gap-3">
                <Button onClick={recordAll} disabled={!!recording || parsed.problems.length > 0 || parsed.scenes.length === 0}>
                  <Mic className="mr-2 h-4 w-4" />{missingAudio.length === 0 && graph ? "All recorded" : `Record ${graph ? missingAudio.length : parsed.scenes.length} scene(s)`}
                </Button>
                {recording && <Button variant="outline" onClick={() => (stopRef.current = true)}>Stop after this scene</Button>}
              </div>
              {recording && (
                <div>
                  <div className="h-2.5 overflow-hidden rounded-full bg-muted"><div className="h-full bg-primary transition-all" style={{ width: `${(recording.done / Math.max(1, recording.total)) * 100}%` }} /></div>
                  <p className="mt-1 text-xs text-muted-foreground">Recording {recording.current ?? ""}: {recording.done} of {recording.total} done. Each scene is saved as soon as it is recorded.</p>
                </div>
              )}
              <div className="max-h-72 overflow-auto rounded-lg border">
                {parsed.scenes.map((s) => {
                  const src = resolveMediaSrc(segs[s.id]?.audioUrl);
                  return (
                    <div key={s.id} className="flex items-center gap-3 border-b px-3 py-2 text-sm last:border-b-0">
                      {src ? <CheckCircle2 className="h-4 w-4 text-emerald-600" /> : <Circle className="h-4 w-4 text-muted-foreground" />}
                      <span className="w-9 font-semibold text-primary">{s.id}</span>
                      <span className="flex-1 truncate">{s.title}</span>
                      {src && <audio controls preload="none" src={src} className="h-8 w-56" />}
                      {src && !recording && <Button size="sm" variant="ghost" onClick={() => rerecord(s.id)}>Re-record</Button>}
                    </div>
                  );
                })}
              </div>
            </>
          )}

          {step === 4 && (
            <>
              <h2 className="text-lg font-semibold">5. அட்டைப்படம் · Cover</h2>
              <p className="text-sm text-muted-foreground">Describe the picture in one or two sentences (in English works best), then press Generate.</p>
              <Textarea value={coverPrompt} onChange={(e) => setCoverPrompt(e.target.value)} rows={3} placeholder="A 9-year-old girl laughing as she chases her own long shadow down a sunny street…" />
              <div className="flex flex-wrap gap-2">
                <Button onClick={makeCover} disabled={!!busy || storyId == null}><Sparkles className="mr-2 h-4 w-4" />{coverUrl ? "Draw again" : "Generate cover"}</Button>
                <Button variant="outline" disabled title="Uploading your own picture needs a small backend update">Upload a picture (soon)</Button>
              </div>
              {coverUrl && <img src={resolveMediaSrc(coverUrl) ?? undefined} alt="Cover" className="h-56 w-56 rounded-xl border object-cover" />}
            </>
          )}

          {step === 5 && (
            <>
              <h2 className="text-lg font-semibold">6. சரிபார்ப்பு · Check</h2>
              <div className="grid gap-2 md:grid-cols-2">
                {checks.map((c) => (
                  <div key={c.label} className={`flex items-center gap-2 rounded-lg px-3 py-2 text-sm ${c.ok ? "bg-emerald-50 text-emerald-900 dark:bg-emerald-950/30 dark:text-emerald-200" : "bg-destructive/10 text-destructive"}`}>
                    {c.ok ? <CheckCircle2 className="h-4 w-4" /> : <XCircle className="h-4 w-4" />}{c.label}
                  </div>
                ))}
              </div>
              {published ? (
                <div className="rounded-lg bg-emerald-50 px-4 py-3 text-sm text-emerald-900 dark:bg-emerald-950/30 dark:text-emerald-200">
                  🎉 Published. The story is live in the app ({SECTIONS.find((x) => x.style === style)?.ta} and the Stories wall). Pull down to refresh the app if it was open.
                </div>
              ) : (
                <p className="text-sm text-muted-foreground">
                  Publish needs every scene recorded. A cover is recommended; without one the app shows a plain card.
                </p>
              )}
              <div className="flex gap-2">
                <Link href="/dashboard/stories"><Button variant="outline">Back to the story list</Button></Link>
                <Button onClick={publish} disabled={published || !!busy || storyId == null || graph == null || missingAudio.length > 0}>
                  {published ? "✓ Published" : "🚀 Publish to the app"}
                </Button>
              </div>
            </>
          )}
        </CardContent>
      </Card>

      <div className="flex justify-between">
        <Button variant="outline" onClick={() => (step === 0 ? setGroup(null) : setStep(step - 1))} disabled={!!recording}><ArrowLeft className="mr-2 h-4 w-4" />Back</Button>
        {step < STEPS.length - 1 && (
          <Button onClick={next} disabled={!canNext || !!busy || !!recording}>Next<ArrowRight className="ml-2 h-4 w-4" /></Button>
        )}
      </div>
    </div>
  );
}

export default function AddStoryPage() {
  return (
    <Suspense fallback={null}>
      <AddStoryWizard />
    </Suspense>
  );
}
