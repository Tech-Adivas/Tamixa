"use client";

import { useEffect, useState } from "react";
import { api, type ActivityTemplate } from "@/lib/api";
import { AlertTriangle, ClipboardList, Plus, Trash2 } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Textarea } from "@/components/ui/textarea";
import { ACTIVITY_TYPES, activityType, type FieldDef } from "@/lib/activity-registry";
import {
  changeActivityType,
  emptyStoryActivity,
  nextFieldId,
  parseGraph,
  readHelper,
  readStoryActivity,
  setStoryActivity,
  storyActivityProblems,
  type CharacterScene,
  type StoryActivityEdit,
  type TeachField,
} from "@/lib/interactive-characters";

/**
 * The activity (game) after a scene: its type (any game in the activity registry), its settings, and Tamixa's lines.
 * Changing the type keeps Tamixa's lines and starts the settings from the new type's defaults; the checks below show
 * what still needs filling in. Everything is written into the scene map (no story-specific code).
 */
export function StoryActivityEditor({
  graphJson,
  scene,
  hasCompanion,
  onJsonChange,
  disabled,
}: {
  graphJson: string;
  scene: CharacterScene;
  hasCompanion: boolean;
  onJsonChange: (json: string) => void;
  disabled?: boolean;
}) {
  const parsed = parseGraph(graphJson);
  const current = parsed.ok ? readStoryActivity(parsed.graph, scene.id) : undefined;
  const [open, setOpen] = useState(Boolean(current));
  const a = current ?? emptyStoryActivity("hidden_object");
  const write = (next: StoryActivityEdit) => onJsonChange(setStoryActivity(graphJson, scene.id, next));
  const set = (patch: Partial<StoryActivityEdit>) => write({ ...a, ...patch });
  const def = activityType(a.type);
  const problems = current ? storyActivityProblems(scene.id, a) : [];
  const introAudio = parsed.ok ? readHelper(parsed.graph, scene.activitySegmentId).audioUrl : "";

  return (
    <div className="space-y-2 rounded-md border border-teal-500/40 bg-teal-500/[0.05] p-2">
      <label className="flex items-center gap-2 text-xs font-medium">
        <input
          type="checkbox"
          checked={open}
          onChange={(e) => {
            setOpen(e.target.checked);
            onJsonChange(setStoryActivity(graphJson, scene.id, e.target.checked ? a : null));
          }}
          disabled={disabled}
        />
        <ClipboardList className="h-4 w-4 text-teal-600" aria-hidden />
        Activity after this scene — the narration pauses, Tamixa introduces a game, the child plays, then the story
        continues
      </label>
      {open ? (
        <div className="space-y-3 pl-6">
          {!hasCompanion ? <p className="text-[11px] text-amber-700 dark:text-amber-400">Add Tamixa (companion) above first.</p> : null}
          <TemplateBar current={a} onUse={(t) => write(t)} disabled={disabled} />

          <div className="grid gap-2 sm:grid-cols-[1fr_1fr]">
            <div className="space-y-1">
              <Label className="text-xs">Game type</Label>
              <select
                value={a.type}
                onChange={(e) => write(changeActivityType(a, e.target.value))}
                disabled={disabled}
                className="h-9 w-full rounded-md border border-input bg-background px-2 text-sm"
                aria-label="Game type"
              >
                {ACTIVITY_TYPES.map((t) => (
                  <option key={t.type} value={t.type}>
                    {t.label}
                  </option>
                ))}
              </select>
              {def ? <p className="text-[11px] text-muted-foreground">{def.description}</p> : null}
            </div>
            <Field label="Title (shown with the game)" value={a.title} onChange={(title) => set({ title })} disabled={disabled} />
          </div>

          <Field
            label="Tamixa introduces the challenge (her voice)"
            value={a.intro}
            onChange={(intro) => set({ intro })}
            disabled={disabled}
            multiline
            placeholder="e.g. ஹாய் குட்டீஸ்! ஆலிஸுக்கு ஒரு சின்ன உதவி தேவைப்படுது…"
          />
          <div className="grid gap-2 sm:grid-cols-[2fr_1fr]">
            <Field label="Instructions on screen (empty = the game's default)" value={a.instructions} onChange={(instructions) => set({ instructions })} disabled={disabled} />
            <Field label="Start button (empty = default)" value={a.startLabel} onChange={(startLabel) => set({ startLabel })} disabled={disabled} />
          </div>
          <div className="grid gap-2 sm:grid-cols-3">
            <Field label="Tamixa praises when solved" value={a.success} onChange={(success) => set({ success })} disabled={disabled} />
            <Field label="Tamixa encourages after a wrong try" value={a.retry} onChange={(retry) => set({ retry })} disabled={disabled} />
            <Field label="Closing line (optional)" value={a.completion} onChange={(completion) => set({ completion })} disabled={disabled} />
          </div>
          <div className="flex flex-wrap items-center gap-4 text-xs">
            <label className="flex items-center gap-1.5">
              <input type="checkbox" checked={a.required} onChange={(e) => set({ required: e.target.checked })} disabled={disabled} />
              Required (the child must solve it)
            </label>
            <label className="flex items-center gap-1.5">
              Wrong tries before skip
              <Input
                type="number"
                min={0}
                value={a.maxTries}
                onChange={(e) => set({ maxTries: Math.max(0, Number(e.target.value) || 0) })}
                disabled={disabled || a.required}
                className="h-8 w-16"
                aria-label="Wrong tries before skip"
              />
            </label>
            <label className="flex items-center gap-1.5">
              <input type="checkbox" checked={a.showTamixa} onChange={(e) => set({ showTamixa: e.target.checked })} disabled={disabled} />
              Show Tamixa
            </label>
          </div>
          {def && def.image !== "none" ? (
            <Field
              label={`Game picture URL${def.image === "required" ? " (required)" : " (optional)"}`}
              value={a.imageUrl}
              onChange={(imageUrl) => set({ imageUrl })}
              disabled={disabled}
              placeholder="/api/v1/covers/interactive_images/…"
              help={def.imageHelp}
            />
          ) : null}

          {a.type === "fill_form" ? (
            <FormBoxes a={a} set={set} disabled={disabled} />
          ) : def ? (
            <div className="space-y-2 rounded-md border border-border/60 p-2">
              <p className="text-xs font-medium">Game settings</p>
              <ConfigFields key={a.type} fields={def.fields} value={a.config} onChange={(config) => set({ config })} disabled={disabled} />
            </div>
          ) : null}

          {problems.length > 0 ? (
            <ul className="space-y-0.5 rounded-md bg-amber-500/10 p-2 text-[11px] text-amber-800 dark:text-amber-300">
              {problems.map((p) => (
                <li key={p} className="flex gap-1.5">
                  <AlertTriangle className="h-3.5 w-3.5 shrink-0" aria-hidden /> {p}
                </li>
              ))}
            </ul>
          ) : (
            <p className="text-[11px] text-emerald-700 dark:text-emerald-400">
              Ready to play{a.intro.trim() ? (introAudio ? " · audio ready" : " · no audio yet — generate it in the segment studio below") : ""}
            </p>
          )}
        </div>
      ) : null}
    </div>
  );
}

/**
 * Activity Library: copy a saved activity into this scene, or save this one for reuse in other stories.
 * A template is plain data — after using it, it is edited and checked like any other activity.
 */
function TemplateBar({ current, onUse, disabled }: { current: StoryActivityEdit; onUse: (a: StoryActivityEdit) => void; disabled?: boolean }) {
  const [templates, setTemplates] = useState<ActivityTemplate[] | null>(null);
  const [status, setStatus] = useState("");
  const load = () =>
    api.admin
      .listActivityTemplates()
      .then(setTemplates)
      .catch((e: unknown) => setStatus(e instanceof Error ? e.message : String(e)));
  useEffect(() => {
    void load();
  }, []);
  return (
    <div className="flex flex-wrap items-center gap-2 text-xs">
      <select
        value=""
        onChange={(e) => {
          const t = templates?.find((x) => String(x.id) === e.target.value);
          if (!t) return;
          // Missing keys (older templates) fall back to a fresh activity of the template's type.
          onUse({ ...emptyStoryActivity(t.activityType), ...(t.configuration as Partial<StoryActivityEdit>), type: t.activityType });
          setStatus(`Used template "${t.name}"`);
        }}
        disabled={disabled || !templates?.length}
        className="h-8 rounded-md border border-input bg-background px-2 text-xs"
        aria-label="Use an activity template"
      >
        <option value="">{templates?.length ? "Use a template…" : "No templates yet"}</option>
        {templates?.map((t) => (
          <option key={t.id} value={t.id}>
            {t.name} — {activityType(t.activityType)?.label ?? t.activityType}
          </option>
        ))}
      </select>
      <Button
        type="button"
        variant="outline"
        size="sm"
        className="h-8"
        disabled={disabled}
        onClick={async () => {
          const name = window.prompt("Template name", current.title || activityType(current.type)?.label || current.type);
          if (!name?.trim()) return;
          try {
            await api.admin.createActivityTemplate({ name: name.trim(), activityType: current.type, configuration: current as unknown as Record<string, unknown> });
            setStatus(`Saved template "${name.trim()}"`);
            await load();
          } catch (e) {
            setStatus(e instanceof Error ? e.message : String(e));
          }
        }}
      >
        Save as template
      </Button>
      {status ? <span className="text-muted-foreground">{status}</span> : null}
    </div>
  );
}

function Field({
  label,
  value,
  onChange,
  disabled,
  multiline,
  placeholder,
  help,
}: {
  label: string;
  value: string;
  onChange: (v: string) => void;
  disabled?: boolean;
  multiline?: boolean;
  placeholder?: string;
  help?: string;
}) {
  return (
    <div className="space-y-1">
      <Label className="text-xs">{label}</Label>
      {multiline ? (
        <Textarea value={value} onChange={(e) => onChange(e.target.value)} disabled={disabled} placeholder={placeholder} className="min-h-[56px]" />
      ) : (
        <Input value={value} onChange={(e) => onChange(e.target.value)} disabled={disabled} placeholder={placeholder} />
      )}
      {help ? <p className="text-[11px] text-muted-foreground">{help}</p> : null}
    </div>
  );
}

/** fill_form: the form's boxes (label, right card, hint) and extra wrong cards. */
function FormBoxes({ a, set, disabled }: { a: StoryActivityEdit; set: (p: Partial<StoryActivityEdit>) => void; disabled?: boolean }) {
  const [wrongText, setWrongText] = useState(a.form.distractors.join("\n"));
  const setForm = (patch: Partial<StoryActivityEdit["form"]>) => set({ form: { ...a.form, ...patch } });
  const setField = (i: number, patch: Partial<TeachField>) => setForm({ fields: a.form.fields.map((f, j) => (j === i ? { ...f, ...patch } : f)) });
  return (
    <div className="space-y-2 rounded-md border border-border/60 p-2">
      <Field label="Form title" value={a.form.title} onChange={(title) => setForm({ title })} disabled={disabled} />
      <Label className="text-xs">Form boxes — label, the right card, a hint after 2 wrong tries</Label>
      {a.form.fields.map((f, i) => (
        <div key={f.id} className="grid gap-2 sm:grid-cols-[1fr_1fr_1.4fr_auto]">
          <Input value={f.label} onChange={(e) => setField(i, { label: e.target.value })} placeholder={`Box ${i + 1}`} aria-label={`Box ${i + 1} label`} disabled={disabled} />
          <Input value={f.answer} onChange={(e) => setField(i, { answer: e.target.value })} placeholder="Right card" aria-label={`Box ${i + 1} right card`} disabled={disabled} />
          <Input value={f.hint} onChange={(e) => setField(i, { hint: e.target.value })} placeholder="Hint (optional)" aria-label={`Box ${i + 1} hint`} disabled={disabled} />
          <Button type="button" variant="ghost" size="sm" className="h-9 w-9 p-0 text-destructive" onClick={() => setForm({ fields: a.form.fields.filter((_, j) => j !== i) })} disabled={disabled} aria-label={`Delete box ${i + 1}`}>
            <Trash2 className="h-4 w-4" />
          </Button>
        </div>
      ))}
      <Button type="button" variant="outline" size="sm" onClick={() => setForm({ fields: [...a.form.fields, { id: nextFieldId(a.form.fields), label: "", answer: "", hint: "" }] })} disabled={disabled}>
        <Plus className="mr-1 h-4 w-4" /> Add box
      </Button>
      <Label className="text-xs">Wrong cards (one per line)</Label>
      <Textarea
        value={wrongText}
        onChange={(e) => {
          setWrongText(e.target.value);
          setForm({ distractors: e.target.value.split("\n").map((d) => d.trim()).filter(Boolean) });
        }}
        disabled={disabled}
        className="min-h-[56px]"
      />
    </div>
  );
}

type Obj = Record<string, unknown>;

/** Settings form built from the activity type's field descriptions (see activity-registry.ts). */
function ConfigFields({ fields, value, onChange, disabled }: { fields: FieldDef[]; value: Obj; onChange: (v: Obj) => void; disabled?: boolean }) {
  const setKey = (key: string, v: unknown) => {
    const next = { ...value };
    if (v === undefined || v === "") delete next[key];
    else next[key] = v;
    onChange(next);
  };
  return (
    <div className="space-y-2">
      {fields.map((f) => (
        <ConfigField key={f.key} field={f} value={value[f.key]} onChange={(v) => setKey(f.key, v)} disabled={disabled} />
      ))}
    </div>
  );
}

function ConfigField({ field, value, onChange, disabled }: { field: FieldDef; value: unknown; onChange: (v: unknown) => void; disabled?: boolean }) {
  const label = (
    <Label className="text-xs">
      {field.label}
      {field.help ? <span className="ml-1 font-normal text-muted-foreground">({field.help})</span> : null}
    </Label>
  );
  switch (field.kind) {
    case "boolean":
      return (
        <label className="flex items-center gap-1.5 text-xs">
          <input type="checkbox" checked={value === true} onChange={(e) => onChange(e.target.checked)} disabled={disabled} />
          {field.label}
        </label>
      );
    case "number":
      return (
        <div className="space-y-1">
          {label}
          <RawInput
            initial={typeof value === "number" ? String(value) : ""}
            parse={(t) => (t.trim() === "" || Number.isNaN(Number(t)) ? undefined : Number(t))}
            onCommit={onChange}
            disabled={disabled}
            placeholder={field.placeholder}
          />
        </div>
      );
    case "stringList":
    case "colorList":
    case "numberList":
      return (
        <div className="space-y-1">
          {label}
          <RawInput
            initial={Array.isArray(value) ? value.join(", ") : ""}
            parse={(t) => {
              const parts = t.split(",").map((s) => s.trim()).filter(Boolean);
              return field.kind === "numberList" ? parts.map(Number).filter((n) => !Number.isNaN(n)) : parts;
            }}
            onCommit={onChange}
            disabled={disabled}
            placeholder={field.placeholder}
          />
        </div>
      );
    case "lines":
      return (
        <div className="space-y-1">
          {label}
          <RawInput
            multiline
            initial={Array.isArray(value) ? value.join("\n") : ""}
            parse={(t) => t.split("\n").map((s) => s.trimEnd()).filter(Boolean)}
            onCommit={onChange}
            disabled={disabled}
            placeholder={field.placeholder}
          />
        </div>
      );
    case "list": {
      const items = (Array.isArray(value) ? value : []) as Obj[];
      const setItem = (i: number, v: Obj) => onChange(items.map((it, j) => (j === i ? v : it)));
      return (
        <div className="space-y-1.5">
          {label}
          {items.map((it, i) => (
            <div key={i} className="flex gap-2 rounded-md border border-border/50 p-2">
              <div className="grid flex-1 gap-2 sm:grid-cols-3">
                {(field.itemFields ?? []).map((sub) => (
                  <ConfigField
                    key={sub.key}
                    field={sub}
                    value={it[sub.key]}
                    onChange={(v) => {
                      const next = { ...it };
                      if (v === undefined || v === "") delete next[sub.key];
                      else next[sub.key] = v;
                      setItem(i, next);
                    }}
                    disabled={disabled}
                  />
                ))}
              </div>
              <Button type="button" variant="ghost" size="sm" className="h-8 w-8 p-0 text-destructive" onClick={() => onChange(items.filter((_, j) => j !== i))} disabled={disabled} aria-label={`Remove ${field.label} ${i + 1}`}>
                <Trash2 className="h-4 w-4" />
              </Button>
            </div>
          ))}
          <Button
            type="button"
            variant="outline"
            size="sm"
            onClick={() => {
              const taken = new Set(items.map((it) => String(it.id ?? "")));
              let n = items.length + 1;
              while (taken.has(`${field.key.slice(0, 1)}${n}`)) n++;
              onChange([...items, { id: `${field.key.slice(0, 1)}${n}`, ...(field.newItem?.() ?? {}) }]);
            }}
            disabled={disabled}
          >
            <Plus className="mr-1 h-4 w-4" /> Add
          </Button>
        </div>
      );
    }
    case "textarea":
      return (
        <div className="space-y-1">
          {label}
          <Textarea value={typeof value === "string" ? value : ""} onChange={(e) => onChange(e.target.value)} disabled={disabled} placeholder={field.placeholder} />
        </div>
      );
    default:
      return (
        <div className="space-y-1">
          {label}
          <div className="flex items-center gap-2">
            {field.kind === "color" && typeof value === "string" ? <span className="h-6 w-6 shrink-0 rounded border" style={{ background: value }} /> : null}
            <Input value={typeof value === "string" ? value : ""} onChange={(e) => onChange(e.target.value)} disabled={disabled} placeholder={field.placeholder} />
          </div>
        </div>
      );
  }
}

/** Keeps exactly what the admin types (e.g. a trailing comma or a new line) while saving the parsed value. */
function RawInput({
  initial,
  parse,
  onCommit,
  disabled,
  placeholder,
  multiline,
}: {
  initial: string;
  parse: (text: string) => unknown;
  onCommit: (v: unknown) => void;
  disabled?: boolean;
  placeholder?: string;
  multiline?: boolean;
}) {
  const [text, setText] = useState(initial);
  const change = (t: string) => {
    setText(t);
    onCommit(parse(t));
  };
  return multiline ? (
    <Textarea value={text} onChange={(e) => change(e.target.value)} disabled={disabled} placeholder={placeholder} className="min-h-[120px] font-mono text-xs" />
  ) : (
    <Input value={text} onChange={(e) => change(e.target.value)} disabled={disabled} placeholder={placeholder} />
  );
}
