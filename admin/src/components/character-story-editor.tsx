"use client";

import { useMemo, useState } from "react";
import { AlertTriangle, BookOpen, CheckCircle2, Flag, MessageCircle, Plus, Trash2, UserRound, Users } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Textarea } from "@/components/ui/textarea";
import { cn } from "@/lib/utils";
import {
  addCharacter,
  addScene,
  characterProblems,
  hasLearningQuestions,
  isLearningQuestion,
  nextChoiceId,
  parseGraph,
  readCharacters,
  readHelper,
  readRewardMessage,
  readScenes,
  readSummary,
  removeCharacter,
  removeScene,
  setChoiceCorrect,
  setChoiceReply,
  setLearn,
  setRewardMessage,
  setSummary,
  updateCharacter,
  updateScene,
  type CharacterScene,
  type SceneChoice,
  type StoryCharacter,
} from "@/lib/interactive-characters";

type Props = {
  /** The interactive graph JSON of the locale being edited (same value as the JSON box below). */
  graphJson: string;
  onChange: (nextJson: string) => void;
  disabled?: boolean;
};

/**
 * Point-of-view editor: summary, characters, and for each character its scenes — narration, the question asked at
 * that moment, and the choices with the scene each one leads to. The admin writes everything; this only edits the
 * graph JSON (the "Interactive graph (JSON)" box shows the result and stays editable).
 */
export function CharacterStoryEditor({ graphJson, onChange, disabled }: Props) {
  const parsed = useMemo(() => parseGraph(graphJson), [graphJson]);
  const graph = parsed.ok ? parsed.graph : null;
  const characters = useMemo(() => (graph ? readCharacters(graph) : []), [graph]);
  const [selectedId, setSelectedId] = useState<string | null>(null);
  const selected = characters.find((c) => c.id === selectedId) ?? characters[0] ?? null;
  const [newName, setNewName] = useState("");

  if (!graph) {
    return (
      <div className="rounded-lg border border-amber-500/40 bg-amber-500/5 p-3 text-sm text-amber-700 dark:text-amber-400">
        Characters can&apos;t be edited until the JSON below is valid ({parsed.ok ? "" : parsed.error}).
      </div>
    );
  }

  const add = () => {
    const name = newName.trim();
    if (!name) return;
    const r = addCharacter(graphJson, name);
    onChange(r.json);
    setSelectedId(r.characterId);
    setNewName("");
  };

  return (
    <div className="space-y-4 rounded-lg border border-violet-500/35 bg-violet-500/[0.04] p-4">
      <div className="flex items-start gap-2.5">
        <Users className="h-5 w-5 shrink-0 text-violet-600 dark:text-violet-400 mt-0.5" aria-hidden />
        <div className="space-y-0.5">
          <p className="text-sm font-semibold">Characters (point of view)</p>
          <p className="text-xs text-muted-foreground">
            The child reads the summary, picks a character and plays that character&apos;s story. Write each
            character&apos;s scenes: narration, the question asked at that moment, and the choices with where each one
            leads. A scene without choices is an ending.
          </p>
        </div>
      </div>

      <div className="space-y-1.5">
        <Label htmlFor="pov-summary">Story summary (shown before choosing a character)</Label>
        <Textarea
          id="pov-summary"
          value={readSummary(graph)}
          onChange={(e) => onChange(setSummary(graphJson, e.target.value))}
          placeholder="e.g. குரங்கும் முதலையும் ஆற்றங்கரையில் நண்பர்கள்…"
          disabled={disabled}
          className="min-h-[72px]"
        />
      </div>

      {hasLearningQuestions(graph) ? (
        <div className="space-y-1.5">
          <Label htmlFor="pov-reward">Message with the stars at the end (learning questions)</Label>
          <Input
            id="pov-reward"
            value={readRewardMessage(graph)}
            onChange={(e) => onChange(setRewardMessage(graphJson, e.target.value))}
            placeholder="e.g. நீ ஏலியனுக்கு {count} விஷயங்கள் கற்றுக் கொடுத்தாய்!"
            disabled={disabled}
          />
          <p className="text-[11px] text-muted-foreground">
            {"{count}"} = questions answered right on the first try, {"{total}"} = all learning questions. Empty = default message.
          </p>
        </div>
      ) : null}

      <div className="space-y-2">
        <Label>Characters</Label>
        <div className="flex flex-wrap gap-2">
          {characters.map((c) => {
            const problems = characterProblems(graph, c);
            return (
              <button
                key={c.id}
                type="button"
                onClick={() => setSelectedId(c.id)}
                className={cn(
                  "flex items-center gap-2 rounded-lg border px-3 py-2 text-left text-sm transition-colors",
                  selected?.id === c.id ? "border-violet-500 bg-violet-500/10" : "border-border hover:bg-muted/50"
                )}
              >
                {c.imageUrl ? (
                  // eslint-disable-next-line @next/next/no-img-element
                  <img src={c.imageUrl} alt="" className="h-7 w-7 rounded-full object-cover" />
                ) : (
                  <UserRound className="h-5 w-5 text-muted-foreground" aria-hidden />
                )}
                <span className="font-medium">{c.name || c.id}</span>
                <span className="text-xs text-muted-foreground">{readScenes(graph, c.id).length} scenes</span>
                {problems.length === 0 ? (
                  <CheckCircle2 className="h-4 w-4 text-emerald-600" aria-label="Ready" />
                ) : (
                  <AlertTriangle className="h-4 w-4 text-amber-600" aria-label={`${problems.length} problems`} />
                )}
              </button>
            );
          })}
        </div>
        <div className="flex gap-2">
          <Input
            value={newName}
            onChange={(e) => setNewName(e.target.value)}
            onKeyDown={(e) => {
              if (e.key === "Enter") {
                e.preventDefault();
                add();
              }
            }}
            placeholder="New character name (e.g. குரங்கு)"
            disabled={disabled}
            className="max-w-xs"
          />
          <Button type="button" variant="secondary" size="sm" onClick={add} disabled={disabled || !newName.trim()}>
            <Plus className="h-4 w-4 mr-1" />
            Add character
          </Button>
        </div>
      </div>

      {selected ? (
        <CharacterPanel
          key={selected.id}
          graphJson={graphJson}
          character={selected}
          scenes={readScenes(graph, selected.id)}
          problems={characterProblems(graph, selected)}
          onChange={onChange}
          onRemoved={() => setSelectedId(null)}
          disabled={disabled}
        />
      ) : (
        <p className="text-xs text-muted-foreground">Add the first character to start writing its story.</p>
      )}
    </div>
  );
}

function CharacterPanel({
  graphJson,
  character,
  scenes,
  problems,
  onChange,
  onRemoved,
  disabled,
}: {
  graphJson: string;
  character: StoryCharacter;
  scenes: CharacterScene[];
  problems: string[];
  onChange: (json: string) => void;
  onRemoved: () => void;
  disabled?: boolean;
}) {
  const sceneLabel = (id: string) => {
    const i = scenes.findIndex((s) => s.id === id);
    return i >= 0 ? `Scene ${i + 1}` : id;
  };
  const setCharacter = (patch: Partial<Omit<StoryCharacter, "id">>) =>
    onChange(updateCharacter(graphJson, character.id, patch));

  return (
    <div className="space-y-4 rounded-lg border border-border bg-background/70 p-4">
      <div className="grid gap-3 sm:grid-cols-2">
        <div className="space-y-1">
          <Label htmlFor="pov-name">Name (shown to the child)</Label>
          <Input id="pov-name" value={character.name} onChange={(e) => setCharacter({ name: e.target.value })} disabled={disabled} />
        </div>
        <div className="space-y-1">
          <Label htmlFor="pov-image">Picture URL (optional)</Label>
          <Input
            id="pov-image"
            value={character.imageUrl}
            onChange={(e) => setCharacter({ imageUrl: e.target.value })}
            placeholder="https://… or /api/v1/covers/…"
            disabled={disabled}
          />
        </div>
        <div className="space-y-1 sm:col-span-2">
          <Label htmlFor="pov-about">About (one line on the character card)</Label>
          <Input
            id="pov-about"
            value={character.about}
            onChange={(e) => setCharacter({ about: e.target.value })}
            placeholder="e.g. மரத்தில் வாழும் புத்திசாலி குரங்கு"
            disabled={disabled}
          />
        </div>
      </div>

      {problems.length > 0 ? (
        <ul className="rounded-md border border-amber-500/40 bg-amber-500/5 p-3 text-xs text-amber-700 dark:text-amber-400 list-disc pl-6 space-y-0.5">
          {problems.map((p, i) => (
            <li key={i}>
              {p.replace(/^([^:\s]+):/, (m, id: string) => (scenes.some((s) => s.id === id) ? `${sceneLabel(id)}:` : m))}
            </li>
          ))}
        </ul>
      ) : (
        <p className="flex items-center gap-1.5 text-xs text-emerald-600 dark:text-emerald-500">
          <CheckCircle2 className="h-4 w-4" /> {character.name}&apos;s story is complete. Generate its audio in the
          segment studio below.
        </p>
      )}

      <div className="space-y-3">
        {scenes.map((scene, index) => (
          <SceneCard
            key={scene.id}
            index={index}
            scene={scene}
            scenes={scenes}
            isStart={scene.id === character.startSegmentId}
            sceneLabel={sceneLabel}
            onMakeStart={() => setCharacter({ startSegmentId: scene.id })}
            onUpdate={(patch) => onChange(updateScene(graphJson, scene.id, patch))}
            onRemove={() => onChange(removeScene(graphJson, scene.id))}
            graphJson={graphJson}
            onJsonChange={onChange}
            disabled={disabled}
          />
        ))}
      </div>

      <div className="flex flex-wrap justify-between gap-2">
        <Button
          type="button"
          variant="outline"
          size="sm"
          onClick={() => onChange(addScene(graphJson, character.id).json)}
          disabled={disabled}
        >
          <Plus className="h-4 w-4 mr-1" />
          Add scene
        </Button>
        <Button
          type="button"
          variant="ghost"
          size="sm"
          className="text-destructive hover:text-destructive"
          onClick={() => {
            if (window.confirm(`Delete ${character.name || character.id} and all of their scenes?`)) {
              onChange(removeCharacter(graphJson, character.id));
              onRemoved();
            }
          }}
          disabled={disabled}
        >
          <Trash2 className="h-4 w-4 mr-1" />
          Delete character
        </Button>
      </div>
    </div>
  );
}

function SceneCard({
  index,
  scene,
  scenes,
  isStart,
  sceneLabel,
  onMakeStart,
  onUpdate,
  onRemove,
  graphJson,
  onJsonChange,
  disabled,
}: {
  index: number;
  scene: CharacterScene;
  scenes: CharacterScene[];
  isStart: boolean;
  sceneLabel: (id: string) => string;
  onMakeStart: () => void;
  onUpdate: (patch: Partial<Pick<CharacterScene, "text" | "question" | "choices">>) => void;
  onRemove: () => void;
  graphJson: string;
  onJsonChange: (json: string) => void;
  disabled?: boolean;
}) {
  const isEnding = scene.choices.length === 0;
  const learning = isLearningQuestion(scene);
  const parsed = parseGraph(graphJson);
  const helper = (id?: string) => (parsed.ok ? readHelper(parsed.graph, id) : { text: "", imageUrl: "", audioUrl: "" });
  const learn = helper(scene.learnSegmentId);
  const [learnOpen, setLearnOpen] = useState(Boolean(scene.learnSegmentId || scene.answerPrompt));
  const setChoice = (i: number, patch: Partial<SceneChoice>) =>
    onUpdate({ choices: scene.choices.map((c, j) => (j === i ? { ...c, ...patch } : c)) });
  const setLearnPart = (patch: Partial<{ text: string; imageUrl: string; answerPrompt: string }>) =>
    onJsonChange(
      setLearn(graphJson, scene.id, {
        text: learn.text,
        imageUrl: learn.imageUrl,
        answerPrompt: scene.answerPrompt,
        ...patch,
      })
    );

  return (
    <div className={cn("rounded-lg border p-3 space-y-3", isStart ? "border-violet-500/60" : "border-border")}>
      <div className="flex flex-wrap items-center gap-2">
        <span className="text-sm font-semibold">Scene {index + 1}</span>
        {isStart ? (
          <span className="rounded-full bg-violet-500/15 px-2 py-0.5 text-[11px] font-medium text-violet-700 dark:text-violet-300">
            Start
          </span>
        ) : (
          <Button type="button" variant="ghost" size="sm" className="h-6 px-2 text-[11px]" onClick={onMakeStart} disabled={disabled}>
            Make start
          </Button>
        )}
        {isEnding ? (
          <span className="flex items-center gap-1 rounded-full bg-emerald-500/15 px-2 py-0.5 text-[11px] font-medium text-emerald-700 dark:text-emerald-300">
            <Flag className="h-3 w-3" /> Ending
          </span>
        ) : null}
        <span className={cn("text-[11px]", scene.audioUrl ? "text-emerald-600" : "text-muted-foreground")}>
          {scene.audioUrl ? "audio ready" : "no audio yet"}
        </span>
        <span className="ml-auto font-mono text-[10px] text-muted-foreground">{scene.id}</span>
        <Button
          type="button"
          variant="ghost"
          size="sm"
          className="h-7 w-7 p-0 text-destructive hover:text-destructive"
          onClick={() => {
            if (window.confirm(`Delete Scene ${index + 1}? Choices leading to it are removed too.`)) onRemove();
          }}
          disabled={disabled}
          aria-label={`Delete scene ${index + 1}`}
        >
          <Trash2 className="h-4 w-4" />
        </Button>
      </div>

      <div className="space-y-1">
        <Label className="text-xs">Narration (spoken in this character&apos;s view)</Label>
        <Textarea
          value={scene.text}
          onChange={(e) => onUpdate({ text: e.target.value })}
          placeholder="e.g. நீ ஒரு குட்டி குரங்கு. ஆற்றங்கரை மரத்தில் வாழ்கிறாய்…"
          disabled={disabled}
          className="min-h-[96px]"
        />
      </div>

      <div className="space-y-1">
        <Label className="text-xs">Question asked at the end of this scene {isEnding ? "(none for an ending)" : ""}</Label>
        <Input
          value={scene.question}
          onChange={(e) => onUpdate({ question: e.target.value })}
          placeholder={isEnding ? "Add choices first to ask a question" : "e.g. முதலை முதுகில் ஏறச் சொல்கிறது. என்ன செய்வாய்?"}
          disabled={disabled || isEnding}
        />
      </div>

      {!isEnding ? (
        <div className="rounded-md border border-amber-500/40 bg-amber-500/[0.04] p-3 space-y-2">
          <label className="flex items-center gap-2 text-xs font-medium">
            <input
              type="checkbox"
              checked={learnOpen}
              onChange={(e) => {
                setLearnOpen(e.target.checked);
                if (!e.target.checked) onJsonChange(setLearn(graphJson, scene.id, { text: "", imageUrl: "", answerPrompt: "" }));
              }}
              disabled={disabled}
            />
            <BookOpen className="h-4 w-4 text-amber-600" aria-hidden />
            &quot;கற்றுக்கொள்ளலாம்&quot; box — the story pauses and the narrator explains before the child answers
          </label>
          {learnOpen ? (
            <div className="space-y-2 pl-6">
              <Textarea
                value={learn.text}
                onChange={(e) => setLearnPart({ text: e.target.value })}
                placeholder="e.g. போக்குவரத்து சிக்னலில் மூன்று விளக்குகள் உண்டு. சிவப்பு என்றால் நில்…"
                disabled={disabled}
                className="min-h-[80px]"
              />
              <div className="grid gap-2 sm:grid-cols-2">
                <Input
                  value={learn.imageUrl}
                  onChange={(e) => setLearnPart({ imageUrl: e.target.value })}
                  placeholder="Picture URL (optional)"
                  disabled={disabled}
                />
                <Input
                  value={scene.answerPrompt}
                  onChange={(e) => setLearnPart({ answerPrompt: e.target.value })}
                  placeholder="Button, e.g. இப்போது நீங்கள் ஏலியனுக்குச் சொல்லலாம்"
                  disabled={disabled}
                />
              </div>
              <p className={cn("text-[11px]", learn.audioUrl ? "text-emerald-600" : "text-muted-foreground")}>
                {learn.text.trim() ? (learn.audioUrl ? "explanation audio ready" : "explanation has no audio yet") : ""}
              </p>
            </div>
          ) : null}
        </div>
      ) : null}

      <div className="space-y-2">
        <Label className="text-xs">
          Choices {learning ? "— learning question: wrong answers ask again, the right answer continues" : ""}
        </Label>
        {scene.choices.map((choice, i) => {
          const reply = helper(choice.replySegmentId);
          const letter = String.fromCharCode(65 + i);
          const isWrongAnswer = learning && choice.correct !== true;
          return (
            <div key={`${choice.id}-${i}`} className="space-y-1.5 rounded-md border border-border/60 p-2">
              <div className="flex flex-wrap items-center gap-2">
                <span className="w-6 text-xs text-muted-foreground">{letter}.</span>
                <Input
                  value={choice.label}
                  onChange={(e) => setChoice(i, { label: e.target.value })}
                  placeholder="Answer the child taps (2–5 words)"
                  disabled={disabled}
                  className="flex-1 min-w-[180px]"
                />
                <label className="flex items-center gap-1 text-xs" title="Mark the right answer (makes this a learning question)">
                  <input
                    type="checkbox"
                    checked={choice.correct === true}
                    onChange={(e) => onJsonChange(setChoiceCorrect(graphJson, scene.id, choice.id, e.target.checked))}
                    disabled={disabled}
                  />
                  Correct
                </label>
                <span className="text-xs text-muted-foreground">→</span>
                {isWrongAnswer ? (
                  <span className="h-9 flex items-center rounded-md border border-dashed border-amber-500/50 px-2 text-xs text-amber-700 dark:text-amber-400">
                    Try again
                  </span>
                ) : (
                  <select
                    value={choice.nextSegmentId}
                    onChange={(e) => setChoice(i, { nextSegmentId: e.target.value })}
                    disabled={disabled}
                    className="h-9 rounded-md border border-input bg-background px-2 text-sm"
                    aria-label={`Choice ${letter} leads to`}
                  >
                    <option value="">Leads to…</option>
                    {scenes
                      .filter((s) => s.id !== scene.id)
                      .map((s) => (
                        <option key={s.id} value={s.id}>
                          {sceneLabel(s.id)}
                          {s.text.trim() ? ` — ${s.text.trim().slice(0, 30)}${s.text.trim().length > 30 ? "…" : ""}` : ""}
                        </option>
                      ))}
                  </select>
                )}
                <Button
                  type="button"
                  variant="ghost"
                  size="sm"
                  className="h-8 w-8 p-0"
                  onClick={() => onUpdate({ choices: scene.choices.filter((_, j) => j !== i) })}
                  disabled={disabled}
                  aria-label={`Remove choice ${letter}`}
                >
                  <Trash2 className="h-4 w-4" />
                </Button>
              </div>
              {learning ? (
                <div className="flex items-start gap-2 pl-8">
                  <MessageCircle className="h-4 w-4 mt-2 shrink-0 text-muted-foreground" aria-hidden />
                  <Textarea
                    value={reply.text}
                    onChange={(e) => onJsonChange(setChoiceReply(graphJson, scene.id, choice.id, e.target.value))}
                    placeholder={
                      choice.correct === true
                        ? "Character's reply to the right answer, e.g. ஆஹா! இப்போ எனக்குப் புரிஞ்சது!"
                        : "Gentle correction, e.g. ம்ம், அது இல்லை… சிவப்பு விளக்கு என்றால் நில்!"
                    }
                    disabled={disabled}
                    className="min-h-[56px] text-sm"
                  />
                  <span className={cn("mt-2 text-[10px] whitespace-nowrap", reply.audioUrl ? "text-emerald-600" : "text-muted-foreground")}>
                    {reply.text.trim() ? (reply.audioUrl ? "audio ready" : "no audio") : ""}
                  </span>
                </div>
              ) : null}
            </div>
          );
        })}
        <Button
          type="button"
          variant="outline"
          size="sm"
          onClick={() =>
            onUpdate({ choices: [...scene.choices, { id: nextChoiceId(scene.choices), label: "", nextSegmentId: "" }] })
          }
          disabled={disabled || scene.choices.length >= 4}
        >
          <Plus className="h-4 w-4 mr-1" />
          {isEnding ? "Add choices (turns this into a question)" : "Add choice"}
        </Button>
      </div>
    </div>
  );
}
