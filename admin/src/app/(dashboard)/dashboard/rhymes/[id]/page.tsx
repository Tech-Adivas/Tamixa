"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { useParams, useRouter } from "next/navigation";
import {
  api,
  type RhymeAdmin,
  type RhymeCopyrightStatus,
  type RhymeNarrationPreview,
  type RhymeUpsert,
} from "@/lib/api";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Textarea } from "@/components/ui/textarea";
import { Label } from "@/components/ui/label";
import { Badge } from "@/components/ui/badge";
import { Skeleton } from "@/components/ui/skeleton";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { useActionResult } from "@/contexts/action-result-context";
import { ArrowLeft, Loader2, Save, Upload, Volume2 } from "lucide-react";

const LANGUAGES = [
  { value: "en", label: "English" },
  { value: "ta", label: "Tamil" },
  { value: "hi", label: "Hindi" },
  { value: "te", label: "Telugu" },
  { value: "kn", label: "Kannada" },
  { value: "ml", label: "Malayalam" },
];

/** Suggested categories (the app has icons + names for these); any lowercase-dash category also works. */
const CATEGORIES = ["bedtime", "animals", "counting", "play", "food", "classic"];

const COPYRIGHT: { value: RhymeCopyrightStatus; label: string; hint: string }[] = [
  { value: "PUBLIC_DOMAIN", label: "Public domain", hint: "Traditional words first printed long ago (e.g. before 1900)." },
  { value: "ORIGINAL", label: "Original", hint: "Written by your team; you own the words." },
  { value: "LICENSED", label: "Licensed", hint: "You have written permission or a licence to use the words." },
];

const EMPTY: RhymeUpsert = {
  title: "",
  lyrics: "",
  language: "en",
  category: "classic",
  description: "",
  ageMin: 2,
  ageMax: 8,
  copyrightStatus: "ORIGINAL",
  copyrightSource: "",
  isPublished: false,
  sortOrder: 0,
};

function toUpsert(r: RhymeAdmin): RhymeUpsert {
  return {
    title: r.title,
    lyrics: r.lyrics,
    language: r.language,
    category: r.category,
    description: r.description ?? "",
    ageMin: r.ageMin,
    ageMax: r.ageMax,
    copyrightStatus: r.copyrightStatus,
    copyrightSource: r.copyrightSource,
    isPublished: r.isPublished,
    sortOrder: r.sortOrder,
  };
}

/** Create (/dashboard/rhymes/new) or edit a rhyme, preview it, and preview narration. */
export default function RhymeEditorPage() {
  const params = useParams<{ id: string }>();
  const router = useRouter();
  const isNew = params.id === "new";
  const rhymeId = isNew ? null : Number(params.id);
  const { showSuccess, showError } = useActionResult();

  const [form, setForm] = useState<RhymeUpsert>(EMPTY);
  const [saved, setSaved] = useState<RhymeAdmin | null>(null);
  const [loading, setLoading] = useState(!isNew);
  const [saving, setSaving] = useState(false);
  const [uploading, setUploading] = useState(false);
  const [previewing, setPreviewing] = useState(false);
  const [narration, setNarration] = useState<RhymeNarrationPreview | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (rhymeId == null) return;
    api.admin
      .getRhyme(rhymeId)
      .then((r) => {
        setSaved(r);
        setForm(toUpsert(r));
      })
      .catch((e) => setError(e instanceof Error ? e.message : String(e)))
      .finally(() => setLoading(false));
  }, [rhymeId]);

  const set = <K extends keyof RhymeUpsert>(key: K, value: RhymeUpsert[K]) => setForm((f) => ({ ...f, [key]: value }));
  const dirty = saved ? JSON.stringify(toUpsert(saved)) !== JSON.stringify(form) : true;
  const lyricsChanged = saved != null && saved.lyrics.trim() !== form.lyrics.trim();

  async function save() {
    setSaving(true);
    setError(null);
    try {
      const body = { ...form, description: form.description?.trim() || null };
      const r = rhymeId == null ? await api.admin.createRhyme(body) : await api.admin.updateRhyme(rhymeId, body);
      setSaved(r);
      setForm(toUpsert(r));
      if (lyricsChanged) setNarration(null);
      showSuccess("Rhymes", rhymeId == null ? `Created "${r.title}"` : `Saved "${r.title}"`);
      if (rhymeId == null) router.replace(`/dashboard/rhymes/${r.id}`);
    } catch (e) {
      const msg = e instanceof Error ? e.message : "Save failed";
      setError(msg);
      showError("Rhymes", msg);
    } finally {
      setSaving(false);
    }
  }

  async function uploadCover(file: File) {
    if (rhymeId == null) return;
    setUploading(true);
    try {
      const r = await api.admin.uploadRhymeCover(rhymeId, file);
      setSaved(r);
      showSuccess("Rhymes", "Cover uploaded");
    } catch (e) {
      showError("Rhymes", e instanceof Error ? e.message : "Upload failed");
    } finally {
      setUploading(false);
    }
  }

  async function previewNarration() {
    if (rhymeId == null) return;
    setPreviewing(true);
    try {
      setNarration(await api.admin.previewRhymeNarration(rhymeId));
    } catch (e) {
      showError("Rhymes", e instanceof Error ? e.message : "Narration preview failed");
    } finally {
      setPreviewing(false);
    }
  }

  if (loading) {
    return (
      <div className="space-y-3">
        <Skeleton className="h-8 w-64" />
        <Skeleton className="h-96 w-full" />
      </div>
    );
  }

  const verses = form.lyrics
    .replace(/\r/g, "")
    .split(/\n\s*\n/)
    .map((v) => v.split("\n").map((l) => l.trim()).filter(Boolean))
    .filter((v) => v.length > 0);
  const copyrightHint = COPYRIGHT.find((c) => c.value === form.copyrightStatus)?.hint;

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="flex items-center gap-3">
          <Button variant="outline" size="sm" asChild>
            <Link href="/dashboard/rhymes">
              <ArrowLeft className="h-4 w-4" />
            </Link>
          </Button>
          <h1 className="text-2xl font-semibold">{isNew ? "New rhyme" : form.title || "Rhyme"}</h1>
          {saved && (saved.isPublished ? <Badge>Published</Badge> : <Badge variant="secondary">Draft</Badge>)}
          {saved && <Badge variant="outline">lyrics v{saved.lyricsVersion}</Badge>}
        </div>
        <Button onClick={save} disabled={saving || !dirty}>
          {saving ? <Loader2 className="h-4 w-4 mr-1 animate-spin" /> : <Save className="h-4 w-4 mr-1" />}
          {isNew ? "Create" : "Save changes"}
        </Button>
      </div>
      {error && <p className="text-sm text-destructive">{error}</p>}

      <div className="grid gap-6 lg:grid-cols-[1fr_380px]">
        <Card>
          <CardHeader>
            <CardTitle className="text-base">Details</CardTitle>
          </CardHeader>
          <CardContent className="space-y-4">
            <div className="space-y-1">
              <Label htmlFor="title">Title</Label>
              <Input id="title" value={form.title} maxLength={200} onChange={(e) => set("title", e.target.value)} />
            </div>
            <div className="space-y-1">
              <Label htmlFor="lyrics">Lyrics</Label>
              <Textarea
                id="lyrics"
                rows={12}
                value={form.lyrics}
                maxLength={5000}
                onChange={(e) => set("lyrics", e.target.value)}
                placeholder={"One line per line of the rhyme.\nLeave an empty line between verses."}
                className="font-mono text-sm"
              />
              {lyricsChanged && (
                <p className="text-xs text-amber-600">
                  Changing the words removes the saved narration; it is narrated again the next time someone plays it.
                </p>
              )}
            </div>
            <div className="grid gap-4 sm:grid-cols-2">
              <div className="space-y-1">
                <Label>Language</Label>
                <Select value={form.language} onValueChange={(v) => set("language", v)}>
                  <SelectTrigger>
                    <SelectValue />
                  </SelectTrigger>
                  <SelectContent>
                    {LANGUAGES.map((l) => (
                      <SelectItem key={l.value} value={l.value}>
                        {l.label}
                      </SelectItem>
                    ))}
                  </SelectContent>
                </Select>
              </div>
              <div className="space-y-1">
                <Label htmlFor="category">Category</Label>
                <Input
                  id="category"
                  list="rhyme-categories"
                  value={form.category}
                  onChange={(e) => set("category", e.target.value.toLowerCase())}
                />
                <datalist id="rhyme-categories">
                  {CATEGORIES.map((c) => (
                    <option key={c} value={c} />
                  ))}
                </datalist>
              </div>
            </div>
            <div className="space-y-1">
              <Label htmlFor="description">Description (optional)</Label>
              <Input
                id="description"
                maxLength={500}
                value={form.description ?? ""}
                onChange={(e) => set("description", e.target.value)}
              />
            </div>
            <div className="grid gap-4 sm:grid-cols-3">
              <div className="space-y-1">
                <Label htmlFor="ageMin">Age from</Label>
                <Input id="ageMin" type="number" min={0} max={18} value={form.ageMin} onChange={(e) => set("ageMin", Number(e.target.value))} />
              </div>
              <div className="space-y-1">
                <Label htmlFor="ageMax">Age to</Label>
                <Input id="ageMax" type="number" min={0} max={18} value={form.ageMax} onChange={(e) => set("ageMax", Number(e.target.value))} />
              </div>
              <div className="space-y-1">
                <Label htmlFor="sortOrder">Order (lower first)</Label>
                <Input id="sortOrder" type="number" value={form.sortOrder} onChange={(e) => set("sortOrder", Number(e.target.value))} />
              </div>
            </div>
            <div className="grid gap-4 sm:grid-cols-[200px_1fr]">
              <div className="space-y-1">
                <Label>Copyright</Label>
                <Select value={form.copyrightStatus} onValueChange={(v) => set("copyrightStatus", v as RhymeCopyrightStatus)}>
                  <SelectTrigger>
                    <SelectValue />
                  </SelectTrigger>
                  <SelectContent>
                    {COPYRIGHT.map((c) => (
                      <SelectItem key={c.value} value={c.value}>
                        {c.label}
                      </SelectItem>
                    ))}
                  </SelectContent>
                </Select>
              </div>
              <div className="space-y-1">
                <Label htmlFor="source">Source (required)</Label>
                <Input
                  id="source"
                  maxLength={500}
                  value={form.copyrightSource}
                  onChange={(e) => set("copyrightSource", e.target.value)}
                  placeholder="Where the words come from and why they may be used"
                />
                {copyrightHint && <p className="text-xs text-muted-foreground">{copyrightHint}</p>}
              </div>
            </div>
            <label className="flex items-center gap-2 text-sm">
              <input type="checkbox" checked={form.isPublished} onChange={(e) => set("isPublished", e.target.checked)} />
              Published (visible to children in the app)
            </label>
          </CardContent>
        </Card>

        <div className="space-y-6">
          <Card>
            <CardHeader>
              <CardTitle className="text-base">Preview</CardTitle>
            </CardHeader>
            <CardContent className="space-y-3">
              {saved?.coverImageUrl ? (
                // eslint-disable-next-line @next/next/no-img-element
                <img src={saved.coverImageUrl} alt="" className="w-full rounded-xl aspect-[4/3] object-cover" />
              ) : (
                <div className="w-full rounded-xl aspect-[4/3] bg-gradient-to-br from-sky-300 to-violet-500 flex items-center justify-center text-white text-sm">
                  The app draws a picture card for “{form.category || "classic"}”
                </div>
              )}
              <div className="rounded-xl border bg-amber-50 p-4 text-center text-amber-950 space-y-3">
                <p className="font-bold">{form.title || "Untitled"}</p>
                {verses.map((v, i) => (
                  <div key={i}>
                    {v.map((line, j) => (
                      <p key={j}>{line}</p>
                    ))}
                  </div>
                ))}
              </div>
              <label className="flex items-center gap-2 text-sm">
                <Button variant="outline" size="sm" disabled={rhymeId == null || uploading} asChild>
                  <span>
                    {uploading ? <Loader2 className="h-4 w-4 mr-1 animate-spin" /> : <Upload className="h-4 w-4 mr-1" />}
                    Upload cover
                  </span>
                </Button>
                <input
                  type="file"
                  accept="image/png,image/jpeg,image/webp"
                  className="hidden"
                  disabled={rhymeId == null || uploading}
                  onChange={(e) => {
                    const f = e.target.files?.[0];
                    if (f) void uploadCover(f);
                    e.target.value = "";
                  }}
                />
                <span className="text-xs text-muted-foreground">
                  {rhymeId == null ? "Save first" : "PNG / JPEG / WebP, ≤ 3 MB. Use original or licensed art."}
                </span>
              </label>
            </CardContent>
          </Card>

          <Card>
            <CardHeader>
              <CardTitle className="text-base">Narration preview</CardTitle>
            </CardHeader>
            <CardContent className="space-y-3">
              <p className="text-xs text-muted-foreground">
                Uses the Tamixa narrator (parents&apos; voices are private). The rhyme is read aloud rhythmically, not sung.
                Save changes first so you hear the current words.
              </p>
              <Button variant="outline" onClick={previewNarration} disabled={rhymeId == null || previewing || dirty}>
                {previewing ? <Loader2 className="h-4 w-4 mr-1 animate-spin" /> : <Volume2 className="h-4 w-4 mr-1" />}
                {previewing ? "Narrating…" : "Preview narration"}
              </Button>
              {narration && (
                <div className="space-y-1">
                  <audio controls src={narration.audioUrl} className="w-full" />
                  <p className="text-xs text-muted-foreground">
                    {narration.durationSeconds}s · {narration.cached ? "reused saved audio" : "newly narrated"}
                  </p>
                </div>
              )}
            </CardContent>
          </Card>
        </div>
      </div>
    </div>
  );
}
