/**
 * A lesson — port of mobile `AbacusTutorialScreen`: the Soroban basics or one operation. Pages explain with animated
 * beads, play worked examples bead move by bead move, and end with the player's own tries. No timer runs here.
 * Finishing or skipping marks the lesson as seen; it can always be replayed from Learn Abacus.
 *
 * Route: /abacus/tutorial/:topic[?next=<level>] — with `next`, finishing opens that level (replacing this screen).
 */
import { useEffect, useMemo, useState } from "react";
import { useParams, useSearchParams } from "react-router-dom";
import { AbacusStrings as S } from "../strings";
import { AbacusMethod, Sorobans, type Soroban } from "../logic/engine";
import { AbacusLevels, OpInfo } from "../logic/questions";
import { AbacusTutorials, type AbacusSettings } from "../logic/progress";
import { AbacusTutorialContent, practiceAnswer, type TutorialPage } from "../logic/tutorialContent";
import { abacusStore, useAbacusSave } from "../logic/store";
import { AbacusPaths, useBack, useOpenLevel } from "../nav";
import { SorobanBoard } from "../components/Soroban";
import { Pip } from "../components/Pip";
import { DemoPage } from "../components/DemoPage";
import { AbacusButton, AbacusCard, AbacusPage, AbacusTopBar, BodyText, GhostButton, PipCard, Readout, ThinProgress } from "../components/AbacusUi";
import { AbacusColors, PURPLE_BUTTON, TURQUOISE_BUTTON, abacusSfx, opColor, useAbacusAnimate } from "../components/theme";
import { tutorialTitle } from "./tutorialInfo";

export default function AbacusTutorialScreen() {
  const params = useParams();
  const [search] = useSearchParams();
  const topic = params.topic && AbacusTutorials.all.includes(params.topic) ? params.topic : AbacusTutorials.BASICS;
  const nextRaw = Number(search.get("next") ?? "0");
  const nextLevel = Number.isInteger(nextRaw) && nextRaw >= 1 && nextRaw <= AbacusLevels.COUNT ? nextRaw : null;

  const save = useAbacusSave();
  const settings = save.settings;
  const animate = useAbacusAnimate(settings);
  const back = useBack(AbacusPaths.learn);
  const openLevel = useOpenLevel();
  // Built once per lesson in the language of the moment (the kid shell remounts everything on a language change).
  const pages = useMemo(() => AbacusTutorialContent.pages(topic), [topic]);
  const [pageIndex, setPageIndex] = useState(0);
  const [finished, setFinished] = useState(false);
  const [run, setRun] = useState(0);

  const complete = () => {
    abacusStore.markTutorialSeen(topic);
    if (nextLevel != null) openLevel(nextLevel, true);
    else back();
  };

  // Escape steps back a page like the mobile back button; on the first page it leaves the lesson.
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.key !== "Escape" || e.defaultPrevented) return;
      if (pageIndex > 0 && !finished) setPageIndex((i) => i - 1);
      else back();
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [pageIndex, finished, back]);

  const page = pages[Math.min(pageIndex, pages.length - 1)];
  const last = pageIndex === pages.length - 1;

  return (
    <AbacusPage>
      <AbacusTopBar
        title={tutorialTitle(topic)}
        onBack={back}
        actions={
          <button type="button" className="ab-text-btn" onClick={complete}>
            {S.skip()}
          </button>
        }
      />
      {finished ? (
        <LessonComplete
          id={topic}
          nextLevel={nextLevel}
          animate={animate}
          onReplay={() => {
            setFinished(false);
            setPageIndex(0);
            setRun((r) => r + 1);
          }}
          onContinue={complete}
        />
      ) : (
        <>
          <p className="ab-soft ab-bold ab-small">{S.stepOf(pageIndex + 1, pages.length)}</p>
          <ThinProgress fraction={(pageIndex + 1) / pages.length} color={AbacusColors.purple} label={S.stepOf(pageIndex + 1, pages.length)} />
          <TutorialPageView key={`${pageIndex}-${run}`} page={page} settings={settings} animate={animate} />
          <div className="ab-row">
            <GhostButton className="ab-grow" disabled={pageIndex === 0} onClick={() => setPageIndex((i) => Math.max(0, i - 1))}>
              {S.previous()}
            </GhostButton>
            <AbacusButton
              className="ab-grow"
              colors={PURPLE_BUTTON}
              onClick={() => {
                abacusSfx(settings, "tap");
                if (last) setFinished(true);
                else setPageIndex((i) => i + 1);
              }}
            >
              {last ? S.finish() : S.next()}
            </AbacusButton>
          </div>
        </>
      )}
    </AbacusPage>
  );
}

function TutorialPageView({ page, settings, animate }: { page: TutorialPage; settings: AbacusSettings; animate: boolean }) {
  switch (page.kind) {
    case "explain":
      return <ExplainPage page={page} animate={animate} />;
    case "demo":
      return <DemoPage title={page.title} steps={page.steps} settings={settings} autoPlay={animate} />;
    case "try":
      return <TryPage page={page} settings={settings} />;
    case "practice":
      return <PracticePage page={page} settings={settings} />;
    case "free":
      return <FreePlayPage page={page} settings={settings} />;
  }
}

function ExplainPage({ page, animate }: { page: Extract<TutorialPage, { kind: "explain" }>; animate: boolean }) {
  // Start from a clear board and move to the page's beads, so the player sees the beads travel.
  const [shown, setShown] = useState<Soroban>(() => (animate ? Sorobans.empty() : page.soroban));
  useEffect(() => {
    if (!animate) {
      setShown(page.soroban);
      return;
    }
    const id = window.setTimeout(() => setShown(page.soroban), 450);
    return () => window.clearTimeout(id);
  }, [page, animate]);
  return (
    <>
      <PipCard title={page.title} text={page.text} mood="teaching" animate={animate} />
      <SorobanBoard state={shown} onChange={null} animate={animate} highlightRods={page.rods} highlightPart={page.part} showDigits height={230} />
      <Readout value={Sorobans.value(shown)} />
    </>
  );
}

function TryPage({ page, settings }: { page: Extract<TutorialPage, { kind: "try" }>; settings: AbacusSettings }) {
  const animate = useAbacusAnimate(settings);
  const [board, setBoard] = useState<Soroban>(() => Sorobans.empty());
  const done = Sorobans.value(board) === page.target;
  useEffect(() => {
    if (done) abacusSfx(settings, "match");
    // Only when the target is reached, not on every settings change.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [done]);
  return (
    <>
      <PipCard title={page.title} text={done ? S.brilliantAbacusShows(page.target) : page.text} mood={done ? "celebrating" : "curious"} animate={animate} />
      <SorobanBoard
        state={board}
        onChange={(next) => {
          setBoard(next);
          abacusSfx(settings, "bead");
        }}
        animate={animate}
        height={230}
        showDigits
      />
      <div className="ab-row">
        <Readout value={Sorobans.value(board)} target={page.target} className="ab-grow" />
        <GhostButton color={AbacusColors.sky} onClick={() => setBoard(Sorobans.cleared(board))}>
          {S.reset()}
        </GhostButton>
      </div>
    </>
  );
}

function PracticePage({ page, settings }: { page: Extract<TutorialPage, { kind: "practice" }>; settings: AbacusSettings }) {
  const animate = useAbacusAnimate(settings);
  const [board, setBoard] = useState<Soroban>(() => Sorobans.empty());
  const [result, setResult] = useState<boolean | null>(null);
  const [showHow, setShowHow] = useState(false);
  const answer = practiceAnswer(page);
  const question = `${page.a} ${OpInfo.symbol(page.op)} ${page.b}`;
  const steps = useMemo(() => AbacusMethod.steps(page.op, page.a, page.b), [page]);
  const value = Sorobans.value(board);
  const message = result === true ? S.practiceCorrect(question, answer) : result === false ? S.practiceNotYet(value) : S.practiceSolvePrompt();
  return (
    <>
      <AbacusCard accent={opColor(page.op)}>
        <p className="ab-soft ab-black ab-small">{page.title.toUpperCase()}</p>
        <p className="ab-question ab-question--sm ab-ink">{question} = ?</p>
        <p className={`ab-center ab-bold ${result === true ? "ab-good" : result === false ? "ab-bad" : "ab-soft"}`} aria-live="polite">
          {message}
        </p>
      </AbacusCard>
      {showHow ? (
        <>
          <DemoPage title={S.howToSolve(question)} steps={steps} settings={settings} autoPlay={animate} />
          <GhostButton className="ab-block" color={AbacusColors.purple} onClick={() => setShowHow(false)}>
            {S.backToMyAbacus()}
          </GhostButton>
        </>
      ) : (
        <>
          <SorobanBoard
            state={board}
            onChange={(next) => {
              setBoard(next);
              if (result === false) setResult(null);
              abacusSfx(settings, "bead");
            }}
            animate={animate}
            height={230}
            enabled={result !== true}
          />
          <div className="ab-row ab-row--tight">
            {settings.showReadout ? <Readout value={value} compact className="ab-grow" /> : <span className="ab-grow" />}
            <GhostButton
              color={AbacusColors.sky}
              onClick={() => {
                setBoard(Sorobans.cleared(board));
                setResult(null);
              }}
            >
              {S.reset()}
            </GhostButton>
            <GhostButton color={AbacusColors.purple} onClick={() => setShowHow(true)}>
              {S.showMeHow()}
            </GhostButton>
          </div>
          <AbacusButton
            colors={TURQUOISE_BUTTON}
            disabled={result === true}
            onClick={() => {
              const ok = value === answer;
              setResult(ok);
              abacusSfx(settings, ok ? "match" : "tryAgain");
            }}
          >
            {S.check()}
          </AbacusButton>
        </>
      )}
    </>
  );
}

function FreePlayPage({ page, settings }: { page: Extract<TutorialPage, { kind: "free" }>; settings: AbacusSettings }) {
  const animate = useAbacusAnimate(settings);
  const [board, setBoard] = useState<Soroban>(() => Sorobans.empty());
  return (
    <>
      <PipCard title={page.title} text={page.text} mood="happy" animate={animate} />
      <SorobanBoard
        state={board}
        onChange={(next) => {
          setBoard(next);
          abacusSfx(settings, "bead");
        }}
        animate={animate}
        height={230}
        showDigits
      />
      <div className="ab-row">
        <Readout value={Sorobans.value(board)} className="ab-grow" />
        <GhostButton color={AbacusColors.sky} onClick={() => setBoard(Sorobans.cleared(board))}>
          {S.reset()}
        </GhostButton>
      </div>
    </>
  );
}

function LessonComplete({ id, nextLevel, animate, onReplay, onContinue }: { id: string; nextLevel: number | null; animate: boolean; onReplay: () => void; onContinue: () => void }) {
  return (
    <>
      <AbacusCard accent={AbacusColors.yellow}>
        <div className="ab-col ab-col--center" style={{ gap: 4 }}>
          <Pip mood="celebrating" size={110} animate={animate} />
          <h2 className="ab-ink ab-black" style={{ fontSize: 26, margin: 0 }}>
            {S.lessonComplete()}
          </h2>
          <BodyText ink>{S.lessonFinished(tutorialTitle(id))}</BodyText>
        </div>
      </AbacusCard>
      <AbacusButton onClick={onContinue}>{nextLevel != null ? S.startLevel(nextLevel) : S.done()}</AbacusButton>
      <GhostButton className="ab-block" onClick={onReplay}>
        {S.replayLesson()}
      </GhostButton>
    </>
  );
}
