/**
 * Per-category bodies of the Daily item screen — port of `KuralBody`, `ProverbBody`, `RiddleBody`,
 * `BrainTeaserBody`, `TongueTwisterBody`, `QuizPanel` and friends in mobile `DailyItemScreen.kt`.
 */
import { useState, type FormEvent, type ReactNode } from "react";
import type { RewardOutcome } from "../../kid/rewards";
import { acceptedAnswers, itemChoice, itemPlain, itemText, itemTexts, matchesAnswer } from "./content";
import { EmojiBadge, Note, Panel, Play3DButton, RewardPanel, Section } from "./parts";
import { ButtonStyles, Glows, useGlowInk, type ButtonStyle, type CssVars } from "./styles";
import type { DailyStrings } from "./strings";
import { AGE_BAND_KEY, DailyCategories, type ContentLang, type DailyAgeBand, type DailyChoice, type DailyItem } from "./types";

/** Narration controls handed down from the screen (speechSynthesis). */
export interface Listen {
  canSpeak: (lang: ContentLang) => boolean;
  playingKey: string | null;
  failed: boolean;
  toggle: (key: string, text: string, lang: ContentLang) => void;
}

interface Common {
  item: DailyItem;
  lang: ContentLang;
  band: DailyAgeBand;
  s: DailyStrings;
  completed: boolean;
  listen: Listen;
}

interface QuizCallbacks {
  rewardOutcome: RewardOutcome | undefined;
  onAnswer: (correct: boolean, attempts: number) => void;
  onRevealed: () => void;
}

function ListenButton({ label, part, text, lang, style, listen, s }: { label: string; part: string; text: string | null | undefined; lang: ContentLang; style: ButtonStyle; listen: Listen; s: DailyStrings }) {
  if (!text || !listen.canSpeak(lang)) return null;
  const key = `${part}|${lang}`;
  const playing = listen.playingKey === key;
  return <Play3DButton label={playing ? `⏸ ${s.stop()}` : `🔊 ${label}`} style={style} icon={false} onClick={() => listen.toggle(key, text, lang)} />;
}

function AudioError({ listen, s }: { listen: Listen; s: DailyStrings }) {
  return listen.failed ? <span className="d-soft d-small" role="status">{s.audioFailed()}</span> : null;
}

function AgeSection({ item, lang, band, s }: Pick<Common, "item" | "lang" | "band" | "s">) {
  return <Section title={`${s.forYourAge()} · ${s.age(band)}`} text={itemText(item, `ageNotes.${AGE_BAND_KEY[band]}`, lang)} glow={Glows.age} />;
}

function Verse({ text, glow, size = 21, textLang }: { text: string; glow: string; size?: number; textLang?: string }) {
  return (
    <div className="d-verse" style={{ "--glow": glow } as CssVars}>
      <p lang={textLang} style={{ fontSize: size }}>
        {text}
      </p>
    </div>
  );
}

/** English mode: the original Tamil text (and its romanised form) under the English translation. */
function OriginalBlock({ s, glow, tamil, transliteration }: { s: DailyStrings; glow: string; tamil: string; transliteration: string | null }) {
  const ink = useGlowInk();
  return (
    <div className="d-stack d-center" style={{ gap: 4, width: "100%" }}>
      <span style={{ color: ink(glow), fontSize: 13, fontWeight: 800 }}>{s.originalTamil()}</span>
      <p lang="ta" className="d-text" style={{ fontSize: 17, lineHeight: 1.45, fontWeight: 600 }}>
        {tamil}
      </p>
      {transliteration ? (
        <p className="d-text d-soft" style={{ fontSize: 14, fontStyle: "italic" }}>
          {transliteration}
        </p>
      ) : null}
    </div>
  );
}

/** The item's main text in a large card, with a Listen button for the "main" narration. */
function HeroCard({ emoji, text, glow, lang, s, style, listen, below }: { emoji: string; text: string | null; glow: string; lang: ContentLang; s: DailyStrings; style: ButtonStyle; listen: Listen; below?: ReactNode }) {
  return (
    <Panel glow={glow} hero>
      <div className="d-pad-lg d-stack d-center">
        <EmojiBadge emoji={emoji} glow={glow} size={64} />
        {text ? <Verse text={text} glow={glow} /> : null}
        {below}
        <ListenButton label={s.listen()} part="main" text={text} lang={lang} style={style} listen={listen} s={s} />
        <AudioError listen={listen} s={s} />
      </div>
    </Panel>
  );
}

/** A hint kept hidden until the child asks for it. */
function HintPanel({ hint, s, glow, onHint }: { hint: string | null; s: DailyStrings; glow: string; onHint: () => void }) {
  const [shown, setShown] = useState(false);
  if (!hint) return null;
  if (shown) return <Section title={`💡 ${s.hint()}`} text={hint} glow={glow} />;
  return (
    <Play3DButton
      label={s.showHint()}
      style={ButtonStyles.hero}
      icon={false}
      onClick={() => {
        setShown(true);
        onHint();
      }}
    />
  );
}

function SuccessText({ children, size = 16 }: { children: ReactNode; size?: number }) {
  return (
    <p className="d-text d-success" role="status" aria-live="polite" style={{ fontSize: size, fontWeight: 800 }}>
      {children}
    </p>
  );
}

// ---------------------------------------------------------------- Thirukkural

export function KuralBody({ item, lang, band, s, completed, listen, onDone }: Common & { onDone: () => void }) {
  const ink = useGlowInk();
  const k = item.kural;
  const glow = Glows.kural;
  const english = lang === "en" ? itemPlain(item, "translationEn") : null;
  const couplet = k ? `${k.line1}\n${k.line2}` : "";
  const explanation = itemText(item, "explanation", lang);
  const activity = itemText(item, "activity", lang);
  return (
    <>
      <Panel glow={glow} hero>
        <div className="d-pad-lg d-stack d-center">
          <EmojiBadge emoji="📜" glow={glow} size={64} />
          {k ? (
            <>
              <h2 className="d-title" style={{ color: ink(glow), fontSize: 22 }}>
                {s.kuralNumber(k.number)}
              </h2>
              <span className="d-soft" style={{ fontSize: 13 }}>
                {s.chapter(k.chapterNumber, lang === "ta" ? k.chapterNameTa : k.chapterNameEn)} · {lang === "ta" ? k.sectionNameTa : k.sectionNameEn}
              </span>
              {/* English mode shows the translation; the verified Tamil couplet stays right below it. */}
              <Verse text={english ?? couplet} glow={glow} size={22} textLang={english ? "en" : "ta"} />
              {english ? <OriginalBlock s={s} glow={glow} tamil={couplet} transliteration={itemPlain(item, "transliteration")} /> : null}
              <ListenButton label={s.listenCouplet()} part="couplet" text={couplet} lang="ta" style={ButtonStyles.kural} listen={listen} s={s} />
            </>
          ) : null}
          <AudioError listen={listen} s={s} />
        </div>
      </Panel>
      <Section title={s.meaning()} text={itemText(item, "meaning", lang)} glow={glow} emphasize />
      <AgeSection item={item} lang={lang} band={band} s={s} />
      <Section title={s.explanation()} text={explanation} glow={glow} />
      <ListenButton label={s.listenExplanation()} part="explanation" text={explanation} lang={lang} style={ButtonStyles.hero} listen={listen} s={s} />
      <Section title={s.moral()} text={itemText(item, "moral", lang)} glow={Glows.proverb} />
      <Section title={s.example()} text={itemText(item, "example", lang)} glow={Glows.example} />
      <Panel glow={glow} style={{ borderRadius: 22 }}>
        <div className="d-pad d-stack">
          <h2 className="d-section-title" style={{ color: ink(glow), fontSize: 15, fontFamily: "inherit" }}>
            🌱 {s.activity()}
          </h2>
          {activity ? (
            <p className="d-text" style={{ fontSize: 17, lineHeight: 1.4, fontWeight: 600 }}>
              {activity}
            </p>
          ) : null}
          {completed ? <SuccessText>{s.wellDone()}</SuccessText> : <Play3DButton label={s.didActivity()} style={ButtonStyles.kural} onClick={onDone} />}
        </div>
      </Panel>
      <Note text={s.kuralNote()} />
    </>
  );
}

// ---------------------------------------------------------------- Proverb

export function ProverbBody({ item, lang, band, s, completed, listen, rewardOutcome, onAnswer, onRevealed }: Common & QuizCallbacks) {
  const ink = useGlowInk();
  const glow = Glows.proverb;
  const p = item.proverb;
  const english = lang === "en" ? itemText(item, "literal", "en") : null;
  const translit = itemPlain(item, "transliteration");
  const mainText = english ?? p?.text ?? null;
  const quiz = itemChoice(item, "quiz", lang);
  return (
    <>
      <Panel glow={glow} hero>
        <div className="d-pad-lg d-stack d-center">
          <EmojiBadge emoji="🌳" glow={glow} size={64} />
          {p ? (
            <>
              <Verse text={english ?? p.text} glow={glow} size={23} textLang={english ? "en" : "ta"} />
              {english ? (
                <OriginalBlock s={s} glow={glow} tamil={p.text} transliteration={translit} />
              ) : translit ? (
                <p className="d-text d-soft" style={{ fontSize: 14 }}>
                  {translit}
                </p>
              ) : null}
              {p.note ? (
                <p className="d-text" style={{ color: ink(glow), fontSize: 14, fontWeight: 600 }}>
                  {s.glossary()}: {p.note}
                </p>
              ) : null}
            </>
          ) : null}
          <ListenButton label={s.listen()} part="main" text={mainText} lang={english ? "en" : p ? "ta" : lang} style={ButtonStyles.proverb} listen={listen} s={s} />
          <AudioError listen={listen} s={s} />
        </div>
      </Panel>
      <Section title={s.meaning()} text={itemText(item, "meaning", lang)} glow={glow} emphasize />
      <AgeSection item={item} lang={lang} band={band} s={s} />
      {lang !== "en" ? <Section title={s.literal()} text={itemText(item, "literal", lang)} glow={Glows.literal} /> : null}
      <Section title={s.englishEquivalent()} text={itemPlain(item, "englishEquivalent")} glow={Glows.age} />
      <Section title={s.moral()} text={itemText(item, "moral", lang)} glow={Glows.kural} />
      <Section title={s.example()} text={itemText(item, "example", lang)} glow={Glows.example} />
      <Section title={s.culturalContext()} text={itemText(item, "culturalContext", lang)} glow={Glows.culture} />
      {quiz ? <QuizPanel choice={quiz} s={s} glow={glow} alreadyDone={completed} rewardOutcome={rewardOutcome} onAnswer={onAnswer} onRevealed={onRevealed} /> : null}
      <Note text={s.proverbNote(p?.source ?? "")} />
    </>
  );
}

// ---------------------------------------------------------------- Riddle

/**
 * The child types an answer first; the answer and explanation appear only after a correct guess, or when they ask
 * to see it after at least one try. Re-opening a finished riddle starts from the question again.
 */
export function RiddleBody({ item, lang, band, s, completed, listen, rewardOutcome, onAnswer, onRevealed, onHint }: Common & QuizCallbacks & { onHint: () => void }) {
  const ink = useGlowInk();
  const glow = Glows.riddle;
  const [input, setInput] = useState("");
  const [attempts, setAttempts] = useState(0);
  const [solved, setSolved] = useState(false);
  const [revealed, setRevealed] = useState(false);
  const [lastWrong, setLastWrong] = useState(false);
  const [accepted] = useState(() => acceptedAnswers(item));
  const finished = solved || revealed;

  const check = (e?: FormEvent) => {
    e?.preventDefault();
    if (input.trim() === "") return;
    const n = attempts + 1;
    setAttempts(n);
    const correct = matchesAnswer(input, accepted);
    if (correct) setSolved(true);
    else setLastWrong(true);
    onAnswer(correct, n);
  };

  return (
    <>
      <HeroCard
        emoji="❓"
        text={itemText(item, "question", lang)}
        glow={glow}
        lang={lang}
        s={s}
        style={ButtonStyles.riddle}
        listen={listen}
        below={!finished ? <span style={{ color: ink(glow), fontSize: 15, fontWeight: 700 }}>{s.riddleThink()}</span> : null}
      />
      {!finished ? <HintPanel hint={itemText(item, "hint", lang)} s={s} glow={glow} onHint={onHint} /> : null}
      <Panel glow={glow} style={{ borderRadius: 22 }}>
        <div className="d-pad d-stack">
          {!finished ? (
            <form className="d-stack" onSubmit={check}>
              <input
                className="k-input d-input"
                value={input}
                maxLength={60}
                placeholder={s.typeAnswer()}
                aria-label={s.typeAnswer()}
                autoComplete="off"
                onChange={(e) => {
                  setInput(e.target.value.slice(0, 60));
                  setLastWrong(false);
                }}
              />
              {lastWrong ? (
                <p className="d-text d-highlight" role="status" aria-live="polite" style={{ fontSize: 15, fontWeight: 700 }}>
                  {s.notQuite()}
                </p>
              ) : null}
              <Play3DButton label={s.check()} style={ButtonStyles.riddle} onClick={() => check()} />
              {/* The answer can be revealed only after the child has tried at least once. */}
              {attempts >= 1 ? (
                <Play3DButton
                  label={s.showAnswer()}
                  style={ButtonStyles.hero}
                  icon={false}
                  onClick={() => {
                    setRevealed(true);
                    onRevealed();
                  }}
                />
              ) : null}
              {completed && attempts === 0 ? <span className="d-success" style={{ fontSize: 13 }}>{s.done()}</span> : null}
            </form>
          ) : (
            <>
              {input.trim() !== "" ? <p className="d-text d-soft" style={{ fontSize: 15 }}>{s.yourAnswer(input.trim())}</p> : null}
              {solved ? (
                <>
                  <SuccessText size={17}>{s.correct()}</SuccessText>
                  <RewardPanel outcome={rewardOutcome} />
                </>
              ) : (
                <SuccessText>{s.riddleWellDone()}</SuccessText>
              )}
            </>
          )}
        </div>
      </Panel>
      {finished ? (
        <>
          <Section title={s.answer()} text={itemText(item, "answer", lang)} glow={Glows.done} emphasize />
          <Section title={s.whyAnswer()} text={itemText(item, "explanation", lang)} glow={glow} />
          <AgeSection item={item} lang={lang} band={band} s={s} />
        </>
      ) : null}
      <Note text={s.aiNote()} />
    </>
  );
}

// ---------------------------------------------------------------- Brain teaser

export function BrainTeaserBody({ item, lang, band, s, completed, listen, rewardOutcome, onAnswer, onRevealed, onHint }: Common & QuizCallbacks & { onHint: () => void }) {
  const glow = Glows.teaser;
  // Steps (which give the answer away) appear only after this visit's correct answer or "show the answer".
  const [finished, setFinished] = useState(false);
  const choice = itemChoice(item, "", lang);
  const steps = itemTexts(item, "steps", lang);
  return (
    <>
      <HeroCard emoji={itemPlain(item, "emoji") ?? "🧠"} text={itemText(item, "title", lang)} glow={glow} lang={lang} s={s} style={ButtonStyles.teaser} listen={listen} />
      {!finished ? <HintPanel hint={itemText(item, "hint", lang)} s={s} glow={glow} onHint={onHint} /> : null}
      {choice ? (
        <QuizPanel
          choice={choice}
          s={s}
          glow={glow}
          alreadyDone={completed}
          rewardOutcome={rewardOutcome}
          onAnswer={(correct, attempts) => {
            if (correct) setFinished(true);
            onAnswer(correct, attempts);
          }}
          onRevealed={() => {
            setFinished(true);
            onRevealed();
          }}
          buttonStyle={ButtonStyles.teaser}
          title={`🧠 ${s.category(DailyCategories.BRAIN_TEASER)}`}
        />
      ) : null}
      {finished ? (
        <>
          {steps.length > 0 ? <Section title={s.howToSolve()} text={steps.map((st, i) => `${i + 1}. ${st}`).join("\n")} glow={glow} /> : null}
          <AgeSection item={item} lang={lang} band={band} s={s} />
        </>
      ) : null}
      <Note text={s.aiNote()} />
    </>
  );
}

// ---------------------------------------------------------------- Tongue twister

export function TongueTwisterBody({ item, lang, band, s, completed, listen, onDone }: Common & { onDone: () => void }) {
  const ink = useGlowInk();
  const glow = Glows.twister;
  const practice = itemText(item, "practice", lang);
  return (
    <>
      <HeroCard
        emoji="👅"
        text={itemText(item, "twister", lang)}
        glow={glow}
        lang={lang}
        s={s}
        style={ButtonStyles.twister}
        listen={listen}
        below={<span style={{ color: ink(glow), fontSize: 15, fontWeight: 700 }}>{s.practiceSteps()}</span>}
      />
      <Section title={s.pronunciation()} text={itemText(item, "pronunciation", lang)} glow={glow} />
      <AgeSection item={item} lang={lang} band={band} s={s} />
      <Panel glow={glow} style={{ borderRadius: 22 }}>
        <div className="d-pad d-stack">
          <h2 className="d-section-title" style={{ color: ink(glow), fontSize: 15, fontFamily: "inherit" }}>
            🎯 {s.practice()}
          </h2>
          {practice ? (
            <p className="d-text" style={{ fontSize: 17, lineHeight: 1.4, fontWeight: 600 }}>
              {practice}
            </p>
          ) : null}
          {completed ? <SuccessText>{s.twisterWellDone()}</SuccessText> : <Play3DButton label={s.saidIt()} style={ButtonStyles.twister} onClick={onDone} />}
        </div>
      </Panel>
      <Note text={s.aiNote()} />
    </>
  );
}

// ---------------------------------------------------------------- Quiz

function QuizPanel({
  choice,
  s,
  glow,
  alreadyDone,
  rewardOutcome,
  onAnswer,
  onRevealed,
  buttonStyle = ButtonStyles.proverb,
  title,
}: {
  choice: DailyChoice;
  s: DailyStrings;
  glow: string;
  alreadyDone: boolean;
  rewardOutcome: RewardOutcome | undefined;
  onAnswer: (correct: boolean, attempts: number) => void;
  onRevealed: () => void;
  buttonStyle?: ButtonStyle;
  title?: string;
}) {
  const ink = useGlowInk();
  const [picked, setPicked] = useState<number | null>(null);
  const [attempts, setAttempts] = useState(0);
  const [solved, setSolved] = useState(false);
  const [revealed, setRevealed] = useState(false);
  const [lastWrong, setLastWrong] = useState(false);
  const locked = solved || revealed;

  const check = () => {
    if (picked == null) return;
    const n = attempts + 1;
    setAttempts(n);
    const correct = picked === choice.correctIndex;
    if (correct) setSolved(true);
    else setLastWrong(true);
    onAnswer(correct, n);
  };

  return (
    <Panel glow={glow}>
      <div className="d-pad d-stack">
        <h2 className="d-section-title" style={{ color: ink(glow), fontSize: 15, fontFamily: "inherit" }}>
          {title ?? `❓ ${s.quiz()}`}
        </h2>
        <p className="d-text" id="daily-quiz-q" style={{ fontSize: 17, lineHeight: 1.4, fontWeight: 600 }}>
          {choice.question}
        </p>
        <div className="d-stack" role="radiogroup" aria-labelledby="daily-quiz-q">
          {choice.options.map((option, i) => {
            const isAnswer = locked && i === choice.correctIndex;
            const selected = picked === i;
            return (
              <button
                key={i}
                type="button"
                role="radio"
                aria-checked={selected}
                disabled={locked}
                className={`d-option ${isAnswer ? "d-option--answer" : selected ? "d-option--selected" : ""}`}
                onClick={() => {
                  setPicked(i);
                  setLastWrong(false);
                }}
              >
                {(isAnswer ? "✓ " : selected ? "● " : "○ ") + option}
              </button>
            );
          })}
        </div>
        {solved ? (
          <>
            <SuccessText size={17}>{s.correct()}</SuccessText>
            <RewardPanel outcome={rewardOutcome} />
          </>
        ) : revealed ? (
          <p className="d-text d-highlight" style={{ fontSize: 16, fontWeight: 700 }}>
            {s.answerWas(choice.options[choice.correctIndex])}
          </p>
        ) : (
          <>
            {lastWrong ? (
              <p className="d-text d-highlight" role="status" aria-live="polite" style={{ fontSize: 15, fontWeight: 700 }}>
                {s.tryAgain()}
              </p>
            ) : null}
            <Play3DButton label={s.check()} style={buttonStyle} onClick={check} />
            {attempts >= 2 ? (
              <Play3DButton
                label={s.showAnswer()}
                style={ButtonStyles.hero}
                icon={false}
                onClick={() => {
                  setRevealed(true);
                  onRevealed();
                }}
              />
            ) : null}
          </>
        )}
        {alreadyDone && !solved && !revealed && attempts === 0 ? <span className="d-success" style={{ fontSize: 13 }}>{s.done()}</span> : null}
      </div>
    </Panel>
  );
}
