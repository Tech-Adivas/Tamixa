/**
 * The Abacus Speed Maths menu screens — ports of mobile `AbacusHowToPlayScreen`, `AbacusLearnScreen`,
 * `AbacusLevelsScreen`, `AbacusModesScreen`, `AbacusDailyScreen`, `AbacusProgressScreen` and `AbacusSettingsScreen`
 * (AbacusScreens.kt).
 */
import { useEffect, useMemo, useState, type ReactNode } from "react";
import { useNavigate } from "react-router-dom";
import { Icons } from "../../../kid/icons";
import { getLanguage } from "../../../kid/i18n";
import { AbacusStrings as S } from "../strings";
import { ABACUS_OPS, ACCURACY_DIFFICULTIES, AbacusLevels, AccuracyInfo, OpInfo, type AccuracyDifficulty } from "../logic/questions";
import { Sorobans } from "../logic/engine";
import { AbacusTutorials, MOTIONS, SaveView, abacusToday, epochDay, fromEpochDay, motionTitle, type AbacusSave } from "../logic/progress";
import { abacusStore, syncServerLevelResults, useAbacusSave } from "../logic/store";
import { formatClock, formatDuration } from "../format";
import { AbacusPaths, playPath, useBack, useOpenLevel } from "../nav";
import { SorobanBoard } from "../components/Soroban";
import { Pip } from "../components/Pip";
import { AbacusButton, AbacusCard, AbacusPage, AbacusStarRow, AbacusTopBar, BodyText, ChoicePills, GhostButton, OpBadge, SectionTitle, StatGrid, ToggleRow } from "../components/AbacusUi";
import { AbacusColors, PURPLE_BUTTON, SKY_BUTTON, TURQUOISE_BUTTON, opColor, useAbacusAnimate } from "../components/theme";
import { tutorialDetail, tutorialTitle } from "./tutorialInfo";

// ---------------------------------------------------------------- How to play

export function AbacusHowToPlayScreen() {
  const back = useBack(AbacusPaths.home);
  const navigate = useNavigate();
  const steps: [string, string][] = [
    [S.howStep1Title(), S.howStep1Text()],
    [S.howStep2Title(), S.howStep2Text()],
    [S.howStep3Title(), S.howStep3Text()],
    [S.howStep4Title(), S.howStep4Text()],
    [S.howStep5Title(), S.howStep5Text()],
    [S.howStep6Title(), S.howStep6Text()],
    [S.pause(), S.howPauseText()],
  ];
  return (
    <AbacusPage>
      <AbacusTopBar title={S.howToPlayTitle()} onBack={back} />
      {steps.map(([title, text]) => (
        <AbacusCard key={title} accent={AbacusColors.sky}>
          <h2 className="ab-card-title ab-ink">{title}</h2>
          <BodyText>{text}</BodyText>
        </AbacusCard>
      ))}
      <AbacusCard accent={AbacusColors.orange}>
        <h2 className="ab-card-title ab-ink">{S.readingTheAbacus()}</h2>
        <BodyText>{S.readingTheAbacusText()}</BodyText>
        <div className="ab-stack-gap" style={{ height: 8 }} />
        <SorobanBoard state={Sorobans.of(38)} onChange={null} animate={false} height={160} showDigits highlightRods={[0, 1]} />
      </AbacusCard>
      <AbacusButton colors={TURQUOISE_BUTTON} onClick={() => navigate(AbacusPaths.learn)}>
        {S.learnSorobanStepByStep()}
      </AbacusButton>
    </AbacusPage>
  );
}

// ---------------------------------------------------------------- Learn hub

export function AbacusLearnScreen() {
  const save = useAbacusSave();
  const back = useBack(AbacusPaths.home);
  const navigate = useNavigate();
  const animate = useAbacusAnimate(save.settings);
  return (
    <AbacusPage>
      <AbacusTopBar title={S.learnAbacus()} onBack={back} />
      <div className="ab-row">
        <Pip mood="teaching" size={72} animate={animate} />
        <BodyText ink className="ab-grow">
          {S.learnIntro()}
        </BodyText>
      </div>
      {AbacusTutorials.all.map((id) => {
        const seen = save.tutorialsSeen.includes(id);
        const op = OpInfo.byKey(id);
        return (
          <AbacusCard key={id} accent={op ? opColor(op) : AbacusColors.purple} onClick={() => navigate(AbacusPaths.tutorial(id))}>
            <span className="ab-row" style={{ gap: 12 }}>
              {op ? (
                <OpBadge op={op} />
              ) : (
                <span className="ab-opbadge" aria-hidden style={{ width: 44, height: 44, fontSize: 20, background: AbacusColors.purple }}>
                  ●
                </span>
              )}
              <span className="ab-grow" style={{ display: "flex", flexDirection: "column" }}>
                <span className="ab-ink ab-black" style={{ fontSize: 16 }}>
                  {tutorialTitle(id)}
                </span>
                <span className="ab-soft ab-small">{tutorialDetail(id)}</span>
              </span>
              <span className="ab-black ab-small" style={{ color: seen ? AbacusColors.green : AbacusColors.orangeDeep }}>
                {seen ? S.seen() : S.new()}
              </span>
            </span>
          </AbacusCard>
        );
      })}
    </AbacusPage>
  );
}

// ---------------------------------------------------------------- Levels

export function AbacusLevelsScreen() {
  const save = useAbacusSave();
  const back = useBack(AbacusPaths.home);
  const openLevel = useOpenLevel();
  useEffect(() => {
    void syncServerLevelResults();
  }, []);
  return (
    <AbacusPage>
      <AbacusTopBar
        title={S.selectLevel()}
        onBack={back}
        actions={
          <span className="ab-accent-text ab-black" style={{ fontSize: 16, whiteSpace: "nowrap" }} aria-label={S.starsOfMax(SaveView.totalStars(save), AbacusLevels.MAX_STARS)}>
            ★ {SaveView.totalStars(save)}/{AbacusLevels.MAX_STARS}
          </span>
        }
      />
      {ABACUS_OPS.map((op) => (
        <section key={op} className="ab-col" style={{ gap: 14 }} aria-label={S.worldTitle(OpInfo.ordinal(op) + 1, OpInfo.title(op))}>
          <h2 className="ab-world ab-ink">
            <OpBadge op={op} size={34} />
            {S.worldTitle(OpInfo.ordinal(op) + 1, OpInfo.title(op))}
          </h2>
          {AbacusLevels.levelsOf(op).map((n) => (
            <LevelRow key={n} save={save} n={n} onOpen={() => openLevel(n)} />
          ))}
        </section>
      ))}
    </AbacusPage>
  );
}

function LevelRow({ save, n, onOpen }: { save: AbacusSave; n: number; onOpen: () => void }) {
  const spec = AbacusLevels.level(n);
  const unlocked = SaveView.isUnlocked(save, n);
  const best = SaveView.best(save, n);
  const color = opColor(spec.op);
  const range = AbacusLevels.rangeName(n);
  const clock = formatClock(spec.timeLimitSeconds * 1000);
  const description = unlocked ? S.levelRowDescriptionUnlocked(n, range, best.stars) : S.levelRowDescriptionLocked(n, range);
  return (
    <AbacusCard accent={unlocked ? color : AbacusColors.locked} onClick={unlocked ? onOpen : undefined} label={description} className="ab-card--compact">
      <span className="ab-row" style={{ gap: 12 }} aria-hidden>
        <span className="ab-level-num" style={{ background: unlocked ? `linear-gradient(180deg, color-mix(in srgb, ${color} 80%, transparent), ${color})` : AbacusColors.locked }}>
          {unlocked ? n : <Icons.Lock size={22} />}
        </span>
        <span className="ab-grow" style={{ display: "flex", flexDirection: "column" }}>
          <span className="ab-ink" style={{ fontWeight: 800, fontSize: 15 }}>
            {AbacusLevels.difficultyName(spec.stage)} · {range}
          </span>
          <span className="ab-soft ab-tiny">{best.score > 0 ? S.levelRowExampleBest(spec.example, clock, best.score) : S.levelRowExample(spec.example, clock)}</span>
          {!unlocked ? <span className="ab-soft ab-tiny ab-bold">{S.finishLevelToOpen(n - 1)}</span> : null}
        </span>
        {unlocked ? <AbacusStarRow stars={best.stars} size={18} /> : null}
      </span>
    </AbacusCard>
  );
}

// ---------------------------------------------------------------- Modes

function suggestedDifficulty(stage: number): AccuracyDifficulty {
  let found: AccuracyDifficulty = "easy";
  for (const d of ACCURACY_DIFFICULTIES) if (stage >= AccuracyInfo.stages(d)[0]) found = d;
  return found;
}

export function AbacusModesScreen() {
  const save = useAbacusSave();
  const back = useBack(AbacusPaths.home);
  const navigate = useNavigate();
  const suggested = SaveView.suggestedStage(save);
  const [difficulty, setDifficulty] = useState<AccuracyDifficulty>(() => suggestedDifficulty(suggested));
  useEffect(() => setDifficulty(suggestedDifficulty(suggested)), [suggested]);
  const [timed, setTimed] = useState(false);
  const ta = SaveView.mode(save, "time-attack");
  const ac = SaveView.mode(save, "accuracy");
  const en = SaveView.mode(save, "endless");
  return (
    <AbacusPage>
      <AbacusTopBar title={S.gameModesTitle()} onBack={back} />
      <ModeCard title={S.timeAttackCardTitle()} text={S.timeAttackCardText()} color={AbacusColors.orange}>
        <p className="ab-soft ab-small">{S.timeAttackStats(ta.bestScore, ta.mostCorrect, ta.bestStreak)}</p>
        <AbacusButton onClick={() => navigate(AbacusPaths.play("time-attack", "0"))}>{S.startTimeAttack()}</AbacusButton>
      </ModeCard>
      <ModeCard title={S.accuracyCardTitle()} text={S.accuracyCardText()} color={AbacusColors.turquoise}>
        <p className="ab-soft ab-small">{S.accuracyStats(ac.bestAccuracy, ac.bestScore)}</p>
        <ChoicePills
          label={S.accuracyCardTitle()}
          options={ACCURACY_DIFFICULTIES.map((d) => ({ value: d, label: AccuracyInfo.title(d) }))}
          value={difficulty}
          onChange={setDifficulty}
          color={AbacusColors.turquoise}
        />
        <ToggleRow title={S.useATimer()} detail={S.timerDetail()} checked={timed} onChange={setTimed} />
        <AbacusButton colors={TURQUOISE_BUTTON} onClick={() => navigate(playPath({ kind: "accuracy", difficulty, timed }))}>
          {S.startAccuracyChallenge()}
        </AbacusButton>
      </ModeCard>
      <ModeCard title={S.endlessCardTitle()} text={S.endlessCardText()} color={AbacusColors.purple}>
        <p className="ab-soft ab-small">{S.endlessStats(en.mostCorrect, en.bestScore, en.bestStreak)}</p>
        <AbacusButton colors={PURPLE_BUTTON} onClick={() => navigate(AbacusPaths.play("endless", "0"))}>
          {S.startEndless()}
        </AbacusButton>
      </ModeCard>
      <ModeCard title={S.dailyCardTitle()} text={S.dailyCardText()} color={AbacusColors.sky}>
        <AbacusButton colors={SKY_BUTTON} onClick={() => navigate(AbacusPaths.daily)}>
          {S.openTodaysChallenge()}
        </AbacusButton>
      </ModeCard>
    </AbacusPage>
  );
}

function ModeCard({ title, text, color, children }: { title: string; text: string; color: string; children: ReactNode }) {
  return (
    <AbacusCard accent={color}>
      <h2 className="ab-card-title ab-card-title--lg ab-ink">{title}</h2>
      <BodyText>{text}</BodyText>
      <div className="ab-col" style={{ marginTop: 8 }}>
        {children}
      </div>
    </AbacusCard>
  );
}

// ---------------------------------------------------------------- Daily

export function AbacusDailyScreen() {
  const save = useAbacusSave();
  const back = useBack(AbacusPaths.home);
  const navigate = useNavigate();
  const animate = useAbacusAnimate(save.settings);
  const today = abacusToday();
  const record = SaveView.dailyRecord(save, today);
  return (
    <AbacusPage>
      <AbacusTopBar title={S.dailyAbacusChallenge()} onBack={back} />
      <AbacusCard accent={AbacusColors.sky}>
        <div className="ab-row">
          <div className="ab-grow">
            <p className="ab-soft ab-bold">{today}</p>
            <h2 className="ab-ink ab-black" style={{ fontSize: 18, margin: 0 }}>
              {record == null ? S.dailyReady() : S.dailyDoneScore(record.score)}
            </h2>
            <BodyText>{record == null ? S.dailyReadyDetail() : S.dailyDoneDetail(record.correct, record.accuracy, formatDuration(record.timeMs))}</BodyText>
          </div>
          <Pip mood={record == null ? "excited" : "celebrating"} size={68} animate={animate} />
        </div>
        <div className="ab-stack-gap" />
        {record == null ? (
          <AbacusButton colors={SKY_BUTTON} onClick={() => navigate(AbacusPaths.play("daily", "official"))}>
            {S.playTodaysChallenge()}
          </AbacusButton>
        ) : (
          <GhostButton className="ab-block" color={AbacusColors.sky} onClick={() => navigate(AbacusPaths.play("daily", "practice"))}>
            {S.practiseTodaysQuestions()}
          </GhostButton>
        )}
      </AbacusCard>
      <StatGrid
        items={[
          { value: `${SaveView.dailyStreak(save, today)}`, label: S.currentStreakDays(), accent: AbacusColors.orange },
          { value: `${SaveView.longestDailyStreak(save)}`, label: S.longestStreak(), accent: AbacusColors.purple },
          { value: `${save.daily.length}`, label: S.daysCompleted(), accent: AbacusColors.turquoise },
          { value: `${SaveView.dailyBest(save)}`, label: S.personalBest(), accent: AbacusColors.yellow },
        ]}
      />
      <SectionTitle>{S.last14Days()}</SectionTitle>
      <DailyCalendar save={save} today={today} />
    </AbacusPage>
  );
}

function DailyCalendar({ save, today }: { save: AbacusSave; today: string }) {
  const todayDay = epochDay(today) ?? 0;
  const days = useMemo(() => Array.from({ length: 14 }, (_, i) => fromEpochDay(todayDay - 13 + i)), [todayDay]);
  // Web: weekday names in the app language (mobile shows English two-letter names); "en" if the locale is unknown.
  const weekday = useMemo(() => new Intl.DateTimeFormat([getLanguage(), "en"], { weekday: "short", timeZone: "UTC" }), []);
  return (
    <AbacusCard accent={AbacusColors.sky} className="ab-card--compact">
      <ul className="ab-cal" style={{ listStyle: "none", margin: 0, padding: 0 }}>
        {days.map((day) => {
          const done = SaveView.dailyRecord(save, day) != null;
          const date = new Date(`${day}T00:00:00Z`);
          return (
            <li key={day} className="ab-cal-day" aria-label={done ? S.dayDone(day) : S.dayNotPlayed(day)}>
              <span className="ab-soft" aria-hidden>
                {weekday.format(date)}
              </span>
              <span className={`ab-cal-dot ${done ? "ab-cal-dot--done" : day === today ? "ab-cal-dot--today" : ""}`} aria-hidden>
                {done ? "✓" : date.getUTCDate()}
              </span>
            </li>
          );
        })}
      </ul>
    </AbacusCard>
  );
}

// ---------------------------------------------------------------- Progress

export function AbacusProgressScreen() {
  const save = useAbacusSave();
  const back = useBack(AbacusPaths.home);
  const animate = useAbacusAnimate(save.settings);
  const today = abacusToday();
  const ta = SaveView.mode(save, "time-attack");
  const ac = SaveView.mode(save, "accuracy");
  const en = SaveView.mode(save, "endless");
  return (
    <AbacusPage>
      <AbacusTopBar title={S.myProgressTitle()} onBack={back} />
      <AbacusCard accent={AbacusColors.purple}>
        <div className="ab-row">
          <div className="ab-grow">
            <p className="ab-soft ab-bold">{S.rank()}</p>
            <p className="ab-black" style={{ color: AbacusColors.purple, fontSize: 22 }}>
              {SaveView.rank(save)}
            </p>
          </div>
          <Pip mood="celebrating" size={64} animate={animate} />
        </div>
      </AbacusCard>
      <SectionTitle>{S.overall()}</SectionTitle>
      <StatGrid
        items={[
          { value: `${SaveView.completedLevels(save)}/${AbacusLevels.COUNT}`, label: S.levelsCompleted(), accent: AbacusColors.turquoise },
          { value: `${SaveView.totalStars(save)}/${AbacusLevels.MAX_STARS}`, label: S.stars(), accent: AbacusColors.yellow },
          { value: `${SaveView.totalAttempted(save)}`, label: S.questionsAttempted(), accent: AbacusColors.sky },
          { value: `${SaveView.totalFirstTry(save)}`, label: S.correctFirstTry(), accent: AbacusColors.green },
          { value: `${SaveView.accuracy(save)}%`, label: S.overallAccuracy(), accent: AbacusColors.purple },
          { value: formatDuration(save.practiceMs), label: S.practiceTime(), accent: AbacusColors.orange },
          { value: `${save.totalScore}`, label: S.totalScore(), accent: AbacusColors.orangeDeep },
          { value: `${SaveView.totalSolved(save)}`, label: S.questionsSolved(), accent: AbacusColors.turquoise },
        ]}
      />
      <SectionTitle>{S.byOperation()}</SectionTitle>
      {ABACUS_OPS.map((op) => {
        const stats = SaveView.opStats(save, op);
        const c = opColor(op);
        const best = SaveView.bestTime(save, op);
        return (
          <AbacusCard key={op} accent={c} className="ab-card--compact">
            <div className="ab-row">
              <OpBadge op={op} size={38} />
              <h3 className="ab-grow ab-ink ab-black" style={{ fontSize: 16 }}>
                {OpInfo.title(op)}
              </h3>
              <span className="ab-accent-text ab-black" style={{ fontSize: 14 }}>
                ★ {SaveView.stars(save, op)}/15
              </span>
            </div>
            <div className="ab-stack-gap" style={{ height: 8 }} />
            <StatGrid
              items={[
                { value: `${SaveView.levelsCompleted(save, op)}/5`, label: S.levels(), accent: c },
                { value: `${stats.solved}`, label: S.solved(), accent: c },
                { value: `${SaveView.opAccuracy(stats)}%`, label: S.accuracy(), accent: c },
                { value: best != null ? formatDuration(best) : "–", label: S.bestLevelTime(), accent: c },
              ]}
            />
          </AbacusCard>
        );
      })}
      <SectionTitle>{S.gameModesSection()}</SectionTitle>
      <StatGrid
        items={[
          { value: `${ta.bestScore}`, label: S.timeAttackBestScore(), accent: AbacusColors.orange },
          { value: `${ta.mostCorrect} · ${ta.bestStreak}`, label: S.timeAttackMostCorrectStreak(), accent: AbacusColors.orange },
          { value: `${ac.bestAccuracy}%`, label: S.accuracyBest(), accent: AbacusColors.turquoise },
          { value: `${ac.bestScore}`, label: S.accuracyBestScore(), accent: AbacusColors.turquoise },
          { value: `${en.mostCorrect}`, label: S.endlessMostSolved(), accent: AbacusColors.purple },
          { value: `${en.bestScore} · ${en.bestStreak}`, label: S.endlessBestScoreStreak(), accent: AbacusColors.purple },
        ]}
      />
      <SectionTitle>{S.dailyChallengeSection()}</SectionTitle>
      <StatGrid
        items={[
          { value: `${save.daily.length}`, label: S.daysCompleted(), accent: AbacusColors.sky },
          { value: `${SaveView.dailyStreak(save, today)}`, label: S.currentStreak(), accent: AbacusColors.sky },
          { value: `${SaveView.longestDailyStreak(save)}`, label: S.longestStreak(), accent: AbacusColors.sky },
          { value: `${SaveView.dailyBest(save)}`, label: S.personalBest(), accent: AbacusColors.sky },
        ]}
      />
    </AbacusPage>
  );
}

// ---------------------------------------------------------------- Settings

export function AbacusSettingsScreen() {
  const save = useAbacusSave();
  const back = useBack(AbacusPaths.home);
  const s = save.settings;
  return (
    <AbacusPage>
      <AbacusTopBar title={S.settings()} onBack={back} />
      <AbacusCard>
        <ToggleRow title={S.soundEffects()} detail={S.soundEffectsDetail()} checked={s.soundEffects} onChange={(v) => abacusStore.setSettings({ ...s, soundEffects: v })} />
        <ToggleRow title={S.showReadout()} detail={S.showReadoutDetail()} checked={s.showReadout} onChange={(v) => abacusStore.setSettings({ ...s, showReadout: v })} />
      </AbacusCard>
      <AbacusCard>
        <h2 className="ab-ink ab-bold" style={{ fontSize: 16, margin: 0 }}>
          {S.animation()}
        </h2>
        <p className="ab-soft ab-small">{S.animationDetail()}</p>
        <div style={{ height: 8 }} />
        <ChoicePills label={S.animation()} options={MOTIONS.map((m) => ({ value: m, label: motionTitle(m) }))} value={s.motion} onChange={(m) => abacusStore.setSettings({ ...s, motion: m })} color={AbacusColors.purple} />
      </AbacusCard>
      <AbacusCard accent={AbacusColors.locked}>
        <h2 className="ab-ink ab-bold" style={{ fontSize: 16, margin: 0 }}>
          {S.backgroundMusic()}
        </h2>
        <p className="ab-soft ab-small">{S.backgroundMusicDetail()}</p>
      </AbacusCard>
    </AbacusPage>
  );
}
