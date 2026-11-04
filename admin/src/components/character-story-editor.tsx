"use client";

import { useMemo, useState } from "react";
import {
  AlertTriangle,
  BookOpen,
  CheckCircle2,
  ClipboardList,
  Flag,
  MessageCircle,
  Plus,
  Sparkles,
  Trash2,
  UserRound,
  Users,
} from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Textarea } from "@/components/ui/textarea";
import { cn } from "@/lib/utils";
import {
  addCharacter,
  addCompanion,
  addScene,
  characterProblems,
  hasLearningQuestions,
  isLearningQuestion,
  nextChoiceId,
  nextFieldId,
  parseGraph,
  readActivity,
  readFormat,
  setActivity,
  setFormat,
  STORY_FORMAT_LEARN_WITH_TAMIXA,
  STORY_FORMAT_POV,
  TAMIXA_POP_IMAGE_URL,
  type StoryFormat,
  type TeachActivity,
  type TeachField,
  readCharacters,
  readCompanion,
  readHelper,
  readRewardMessage,
  readScenes,
  readSummary,
  removeCharacter,
  removeScene,
  setChoiceCorrect,
  setChoiceReply,
  setDoubt,
  setHint,
  setSceneNext,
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
  /** Voices of the segment audio studio, for Tamixa's own voice. */
  voiceOptions?: Array<{ value: string; label: string }>;
};

/**
 * Point-of-view editor: summary, characters, and for each character its scenes — narration, the question asked at
 * that moment, and the choices with the scene each one leads to. The admin writes everything; this only edits the
 * graph JSON (the "Interactive graph (JSON)" box shows the result and stays editable).
 */
export function CharacterStoryEditor({ graphJson, onChange, disabled, voiceOptions = [] }: Props) {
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
        <Label htmlFor="pov-format">Show in the app under</Label>
        <select
          id="pov-format"
          value={readFormat(graph)}
          onChange={(e) => onChange(setFormat(graphJson, e.target.value as StoryFormat))}
          disabled={disabled}
          className="h-9 w-full rounded-md border border-input bg-background px-2 text-sm sm:w-auto"
        >
          <option value={STORY_FORMAT_POV}>பார்வைக் கதைகள் — POV: the child picks a character</option>
          <option value={STORY_FORMAT_LEARN_WITH_TAMIXA}>
            Tamixa உடன் கற்போம் — short story, Tamixa teaches one small skill
          </option>
        </select>
        <p className="text-[11px] text-muted-foreground">
          Learn with Tamixa stories start straight away as the first character (no character picker) — e.g. filling a
          bank slip with grandpa.
        </p>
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
                <span className="text-xs text-muted-foreground">
                  {c.companion ? "⭐ companion" : c.playable ? `${readScenes(graph, c.id).length} scenes` : "talks to the child"}
                </span>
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
          {!readCompanion(graph) ? (
            <Button
              type="button"
              variant="outline"
              size="sm"
              onClick={() => {
                onChange(addCompanion(graphJson));
                setSelectedId("tamixa");
              }}
              disabled={disabled}
              title="Tamixa pops up between scenes with doubts and gives hints"
            >
              <Sparkles className="h-4 w-4 mr-1 text-amber-500" />
              Add Tamixa (companion)
            </Button>
          ) : null}
        </div>
      </div>

      {selected ? (
        <CharacterPanel
          key={selected.id}
          graphJson={graphJson}
          character={selected}
          scenes={readScenes(graph, selected.id)}
          problems={characterProblems(graph, selected)}
          characters={characters}
          onChange={onChange}
          onRemoved={() => setSelectedId(null)}
          voiceOptions={voiceOptions}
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
  characters,
  onChange,
  onRemoved,
  voiceOptions,
  disabled,
}: {
  graphJson: string;
  character: StoryCharacter;
  scenes: CharacterScene[];
  problems: string[];
  /** Every character of the story (for "question asked by"). */
  characters: StoryCharacter[];
  onChange: (json: string) => void;
  onRemoved: () => void;
  voiceOptions: Array<{ value: string; label: string }>;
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
        {character.companion ? (
          <div className="space-y-1 sm:col-span-2">
            <Label htmlFor="pov-voice">Tamixa&apos;s voice (her doubts and hints)</Label>
            <select
              id="pov-voice"
              value={character.voiceProfile}
              onChange={(e) => setCharacter({ voiceProfile: e.target.value })}
              disabled={disabled}
              className="h-9 w-full max-w-sm rounded-md border border-input bg-background px-2 text-sm"
            >
              <option value="">Same as the narrator</option>
              {voiceOptions.map((o) => (
                <option key={o.value} value={o.value}>
                  {o.label}
                </option>
              ))}
            </select>
            <p className="text-[11px] text-muted-foreground">
              Tamixa pops up after a scene with a doubt (set in that scene) and gives a hint after two wrong answers.
              &quot;Generate all segment audio&quot; speaks her lines in this voice.
            </p>
            <Label htmlFor="pov-pop" className="pt-2 block">Pop-up picture URL (full body, transparent background)</Label>
            <Input
              id="pov-pop"
              value={character.popImageUrl}
              onChange={(e) => setCharacter({ popImageUrl: e.target.value })}
              placeholder={TAMIXA_POP_IMAGE_URL}
              disabled={disabled}
            />
            <p className="text-[11px] text-muted-foreground">
              Shown springing up beside her comic speech cloud. Empty = her round picture above.
            </p>
          </div>
        ) : (
          <label className="flex items-start gap-2 text-xs sm:col-span-2">
            <input
              type="checkbox"
              className="mt-0.5"
              checked={character.playable}
              onChange={(e) => setCharacter({ playable: e.target.checked })}
              disabled={disabled}
            />
            <span>
              <span className="font-medium">The child can play as this character</span>
              <span className="block text-muted-foreground">
                Untick for a character the child only talks to (e.g. the alien who asks the questions): it isn&apos;t
                offered on the story intro and needs no scenes; pick it under &quot;Question asked by&quot; in a scene.
              </span>
            </span>
          </label>
        )}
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

      <div className={cn("space-y-3", character.companion && "hidden")}>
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
            characters={characters}
            disabled={disabled}
          />
        ))}
      </div>

      <div className="flex flex-wrap justify-between gap-2">
        <Button
          type="button"
          variant="outline"
          size="sm"
          className={cn(character.companion && "invisible")}
          onClick={() => onChange(addScene(graphJson, character.id).json)}
          disabled={disabled || character.companion}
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
  characters,
  disabled,
}: {
  index: number;
  scene: CharacterScene;
  scenes: CharacterScene[];
  isStart: boolean;
  sceneLabel: (id: string) => string;
  onMakeStart: () => void;
  onUpdate: (patch: Partial<Pick<CharacterScene, "text" | "question" | "choices" | "askedBy">>) => void;
  onRemove: () => void;
  graphJson: string;
  onJsonChange: (json: string) => void;
  characters: StoryCharacter[];
  disabled?: boolean;
}) {
  const noChoices = scene.choices.length === 0;
  // A scene without answers either continues to its next scene by itself or ends the story.
  const isEnding = noChoices && !scene.nextSegmentId;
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
        <Label className="text-xs">Question asked at the end of this scene {noChoices ? "(add answers to ask one)" : ""}</Label>
        <Input
          value={scene.question}
          onChange={(e) => onUpdate({ question: e.target.value })}
          placeholder={noChoices ? "Add choices first to ask a question" : "e.g. முதலை முதுகில் ஏறச் சொல்கிறது. என்ன செய்வாய்?"}
          disabled={disabled || noChoices}
        />
        {!noChoices ? (
          <div className="flex flex-wrap items-center gap-2 pt-1">
            <Label className="text-xs text-muted-foreground">Question asked by</Label>
            <select
              value={scene.askedBy}
              onChange={(e) => onUpdate({ askedBy: e.target.value })}
              disabled={disabled}
              className="h-8 rounded-md border border-input bg-background px-2 text-sm"
              aria-label="Question asked by"
            >
              <option value="">— nobody (narrator) —</option>
              {characters
                .filter((c) => c.id !== scene.characterId)
                .map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.name || c.id}
                    {c.playable ? "" : " (talks to the child)"}
                  </option>
                ))}
            </select>
            <span className="text-[11px] text-muted-foreground">their picture and name appear on the question cards</span>
          </div>
        ) : null}
      </div>

      {noChoices ? (
        <div className="rounded-md border border-sky-500/40 bg-sky-500/[0.04] p-3 space-y-2">
          <div className="flex flex-wrap items-center gap-2">
            <Label className="text-xs">Then</Label>
            <select
              value={scene.nextSegmentId}
              onChange={(e) => onJsonChange(setSceneNext(graphJson, scene.id, e.target.value))}
              disabled={disabled}
              className="h-8 rounded-md border border-input bg-background px-2 text-sm"
              aria-label="After this scene"
            >
              <option value="">the story ends here</option>
              {scenes
                .filter((s) => s.id !== scene.id)
                .map((s) => (
                  <option key={s.id} value={s.id}>
                    continue to {sceneLabel(s.id)}
                    {s.text.trim() ? ` — ${s.text.trim().slice(0, 30)}${s.text.trim().length > 30 ? "…" : ""}` : ""}
                  </option>
                ))}
            </select>
            <span className="text-[11px] text-muted-foreground">no question: the next scene plays by itself</span>
          </div>
          {scene.nextSegmentId ? (
            <TamixaDoubtFields
              graphJson={graphJson}
              scene={scene}
              doubt={helper(scene.doubtSegmentId)}
              explain={helper(scene.explainSegmentId)}
              hasCompanion={characters.some((c) => c.companion)}
              onJsonChange={onJsonChange}
              disabled={disabled}
            />
          ) : null}
          {scene.nextSegmentId ? (
            <TeachActivityFields
              graphJson={graphJson}
              scene={scene}
              activity={parsed.ok ? readActivity(parsed.graph, scene.id) : undefined}
              handoffAudio={helper(scene.activitySegmentId).audioUrl}
              hasCompanion={characters.some((c) => c.companion)}
              onJsonChange={onJsonChange}
              disabled={disabled}
            />
          ) : null}
        </div>
      ) : null}

      {!noChoices ? (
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
                <div className="space-y-1.5 pl-8">
                  <p className={cn("text-[11px] font-medium", isWrongAnswer ? "text-red-600 dark:text-red-400" : "text-emerald-700 dark:text-emerald-400")}>
                    {isWrongAnswer
                      ? "⚠ Danger scene — what goes wrong and why (gentle, no fear); then the question comes back"
                      : "✓ Reply to the right answer; then the story continues"}
                  </p>
                  <div className="flex items-start gap-2">
                    <MessageCircle className="h-4 w-4 mt-2 shrink-0 text-muted-foreground" aria-hidden />
                    <Textarea
                      value={reply.text}
                      onChange={(e) =>
                        onJsonChange(setChoiceReply(graphJson, scene.id, choice.id, e.target.value, isWrongAnswer ? reply.imageUrl : undefined))
                      }
                      placeholder={
                        isWrongAnswer
                          ? "e.g. அச்சச்சோ! ராஜா லிங்கை அழுத்தினான்… மாமாவின் பணம் போய்விட்டது. ஏன் தெரியுமா?…"
                          : "e.g. சரியா சொன்ன! அப்பாவிடம் கேட்பதுதான் பாதுகாப்பு."
                      }
                      disabled={disabled}
                      className={cn("text-sm", isWrongAnswer ? "min-h-[80px]" : "min-h-[56px]")}
                    />
                    <span className={cn("mt-2 text-[10px] whitespace-nowrap", reply.audioUrl ? "text-emerald-600" : "text-muted-foreground")}>
                      {reply.text.trim() ? (reply.audioUrl ? "audio ready" : "no audio") : ""}
                    </span>
                  </div>
                  {isWrongAnswer ? (
                    <Input
                      value={reply.imageUrl}
                      onChange={(e) => onJsonChange(setChoiceReply(graphJson, scene.id, choice.id, reply.text, e.target.value))}
                      placeholder="Danger scene picture URL (optional)"
                      disabled={disabled}
                      className="ml-6 max-w-md text-sm"
                    />
                  ) : null}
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
          {noChoices ? "Add choices (turns this into a question)" : "Add choice"}
        </Button>
        {learning ? (
          <div className="space-y-1 rounded-md border border-amber-500/40 bg-amber-500/[0.04] p-2">
            <Label className="text-xs">⭐ Tamixa&apos;s hint after two wrong answers (her voice)</Label>
            <Textarea
              value={helper(scene.hintSegmentId).text}
              onChange={(e) => onJsonChange(setHint(graphJson, scene.id, e.target.value))}
              placeholder="e.g. அப்பா கிட்ட கேட்டா எப்படி இருக்கும்?"
              disabled={disabled}
              className="min-h-[48px] text-sm"
            />
            {!characters.some((c) => c.companion) && helper(scene.hintSegmentId).text.trim() ? (
              <p className="text-[11px] text-amber-700 dark:text-amber-400">Add Tamixa (companion) above so she can give the hint.</p>
            ) : null}
          </div>
        ) : null}
      </div>
    </div>
  );
}

/** Tamixa's doubt after a scene: her question (her voice), then the narrator's explanation. */
function TamixaDoubtFields({
  graphJson,
  scene,
  doubt,
  explain,
  hasCompanion,
  onJsonChange,
  disabled,
}: {
  graphJson: string;
  scene: CharacterScene;
  doubt: { text: string; audioUrl: string };
  explain: { text: string; audioUrl: string };
  hasCompanion: boolean;
  onJsonChange: (json: string) => void;
  disabled?: boolean;
}) {
  const [open, setOpen] = useState(Boolean(scene.doubtSegmentId));
  const write = (patch: Partial<{ question: string; explanation: string }>) =>
    onJsonChange(setDoubt(graphJson, scene.id, { question: doubt.text, explanation: explain.text, ...patch }));
  return (
    <div className="space-y-2 rounded-md border border-amber-500/40 bg-amber-500/[0.05] p-2">
      <label className="flex items-center gap-2 text-xs font-medium">
        <input
          type="checkbox"
          checked={open}
          onChange={(e) => {
            setOpen(e.target.checked);
            if (!e.target.checked) onJsonChange(setDoubt(graphJson, scene.id, { question: "", explanation: "" }));
          }}
          disabled={disabled}
        />
        <Sparkles className="h-4 w-4 text-amber-500" aria-hidden />
        Tamixa&apos;s doubt after this scene — she asks about a word or name, the narrator explains, the story continues
      </label>
      {open ? (
        <div className="space-y-2 pl-6">
          {!hasCompanion ? (
            <p className="text-[11px] text-amber-700 dark:text-amber-400">Add Tamixa (companion) above first.</p>
          ) : null}
          <div className="space-y-1">
            <Label className="text-xs">Tamixa asks (her voice)</Label>
            <Input
              value={doubt.text}
              onChange={(e) => write({ question: e.target.value })}
              placeholder="e.g. TANGEDCO-னா என்ன?"
              disabled={disabled}
            />
          </div>
          <div className="space-y-1">
            <Label className="text-xs">Narrator explains</Label>
            <Textarea
              value={explain.text}
              onChange={(e) => write({ explanation: e.target.value })}
              placeholder="e.g. TANGEDCO என்பது தமிழ்நாட்டின் மின்சார வாரியம். மின் கட்டணம் இவர்களுக்குத்தான் கட்டுவோம்."
              disabled={disabled}
              className="min-h-[64px]"
            />
          </div>
          <p className="text-[11px] text-muted-foreground">
            {doubt.text.trim() && explain.text.trim()
              ? doubt.audioUrl && explain.audioUrl
                ? "audio ready"
                : "no audio yet — generate it in the segment studio below"
              : ""}
          </p>
        </div>
      ) : null}
    </div>
  );
}

const EMPTY_ACTIVITY: TeachActivity = { handoff: "", title: "", fields: [], distractors: [], praise: "" };

/**
 * Teaching activity after a scene (after Tamixa's doubt, if any): Tamixa hands over ("can you teach grandpa?"), the
 * child drags cards into the form's boxes in the app, then Tamixa praises and the story continues.
 */
function TeachActivityFields({
  graphJson,
  scene,
  activity,
  handoffAudio,
  hasCompanion,
  onJsonChange,
  disabled,
}: {
  graphJson: string;
  scene: CharacterScene;
  activity: TeachActivity | undefined;
  handoffAudio: string;
  hasCompanion: boolean;
  onJsonChange: (json: string) => void;
  disabled?: boolean;
}) {
  const [open, setOpen] = useState(Boolean(activity));
  const current = activity ?? EMPTY_ACTIVITY;
  // Wrong cards are typed one per line; kept as typed so a new (still empty) line isn't removed while typing.
  const [wrongText, setWrongText] = useState(current.distractors.join("\n"));
  const write = (patch: Partial<TeachActivity>) => onJsonChange(setActivity(graphJson, scene.id, { ...current, ...patch }));
  const setField = (i: number, patch: Partial<TeachField>) =>
    write({ fields: current.fields.map((f, j) => (j === i ? { ...f, ...patch } : f)) });
  return (
    <div className="space-y-2 rounded-md border border-teal-500/40 bg-teal-500/[0.05] p-2">
      <label className="flex items-center gap-2 text-xs font-medium">
        <input
          type="checkbox"
          checked={open}
          onChange={(e) => {
            setOpen(e.target.checked);
            if (e.target.checked) {
              write({ fields: current.fields.length ? current.fields : [{ id: "f1", label: "", answer: "", hint: "" }] });
            } else {
              setWrongText("");
              onJsonChange(setActivity(graphJson, scene.id, null));
            }
          }}
          disabled={disabled}
        />
        <ClipboardList className="h-4 w-4 text-teal-600" aria-hidden />
        Teach activity after this scene — Tamixa asks the child to teach someone, the child fills a form by dragging
        cards, then the story continues
      </label>
      {open ? (
        <div className="space-y-3 pl-6">
          {!hasCompanion ? (
            <p className="text-[11px] text-amber-700 dark:text-amber-400">Add Tamixa (companion) above first.</p>
          ) : null}
          <div className="space-y-1">
            <Label className="text-xs">Tamixa hands over (her voice)</Label>
            <Input
              value={current.handoff}
              onChange={(e) => write({ handoff: e.target.value })}
              placeholder="e.g. இப்போ எனக்குப் புரிஞ்சுது! தாத்தாவுக்கு நீ சொல்லித் தர்றியா?"
              disabled={disabled}
            />
          </div>
          <div className="space-y-1">
            <Label className="text-xs">Form title</Label>
            <Input
              value={current.title}
              onChange={(e) => write({ title: e.target.value })}
              placeholder="e.g. பணம் எடுக்கும் படிவம்"
              disabled={disabled}
            />
          </div>
          <div className="space-y-2">
            <Label className="text-xs">Form boxes — the label, the right card for it, and a hint after 2 wrong tries</Label>
            {current.fields.map((f, i) => (
              <div key={f.id} className="grid gap-2 sm:grid-cols-[1fr_1fr_1.4fr_auto]">
                <Input
                  value={f.label}
                  onChange={(e) => setField(i, { label: e.target.value })}
                  placeholder={`Box ${i + 1}, e.g. பெயர்`}
                  aria-label={`Box ${i + 1} label`}
                  disabled={disabled}
                />
                <Input
                  value={f.answer}
                  onChange={(e) => setField(i, { answer: e.target.value })}
                  placeholder="Right card, e.g. ராமசாமி"
                  aria-label={`Box ${i + 1} right card`}
                  disabled={disabled}
                />
                <Input
                  value={f.hint}
                  onChange={(e) => setField(i, { hint: e.target.value })}
                  placeholder="Hint (optional), e.g. தாத்தாவின் பெயர்!"
                  aria-label={`Box ${i + 1} hint`}
                  disabled={disabled}
                />
                <Button
                  type="button"
                  variant="ghost"
                  size="sm"
                  className="h-9 w-9 p-0 text-destructive hover:text-destructive"
                  onClick={() => write({ fields: current.fields.filter((_, j) => j !== i) })}
                  disabled={disabled}
                  aria-label={`Delete box ${i + 1}`}
                >
                  <Trash2 className="h-4 w-4" />
                </Button>
              </div>
            ))}
            <Button
              type="button"
              variant="outline"
              size="sm"
              onClick={() => write({ fields: [...current.fields, { id: nextFieldId(current.fields), label: "", answer: "", hint: "" }] })}
              disabled={disabled}
            >
              <Plus className="mr-1 h-4 w-4" /> Add box
            </Button>
          </div>
          <div className="space-y-1">
            <Label className="text-xs">Wrong cards (one per line) — mixed in with the right ones</Label>
            <Textarea
              value={wrongText}
              onChange={(e) => {
                setWrongText(e.target.value);
                write({ distractors: e.target.value.split("\n").map((d) => d.trim()).filter(Boolean) });
              }}
              placeholder={"e.g. ₹5000\n05-12-2026"}
              disabled={disabled}
              className="min-h-[64px]"
            />
          </div>
          <div className="space-y-1">
            <Label className="text-xs">Tamixa praises when the form is done (her voice, optional)</Label>
            <Input
              value={current.praise}
              onChange={(e) => write({ praise: e.target.value })}
              placeholder="e.g. சூப்பர்! நீ தாத்தாவுக்கு அழகாகச் சொல்லிக் கொடுத்தாய்!"
              disabled={disabled}
            />
          </div>
          <p className="text-[11px] text-muted-foreground">
            {current.handoff.trim()
              ? handoffAudio
                ? "audio ready"
                : "no audio yet — generate it in the segment studio below"
              : ""}
          </p>
        </div>
      ) : null}
    </div>
  );
}
