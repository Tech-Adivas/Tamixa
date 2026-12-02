/** Abacus Speed Maths home — port of mobile `AbacusHomeScreen` (AbacusScreens.kt). */
import { useEffect } from "react";
import { useNavigate } from "react-router-dom";
import { Icons } from "../../../kid/icons";
import { KidPaths } from "../../../kid/paths";
import { AbacusStrings as S } from "../strings";
import { ABACUS_OPS, AbacusLevels, OpInfo, type AbacusOp } from "../logic/questions";
import { Sorobans } from "../logic/engine";
import { SaveView, abacusToday, type AbacusSave } from "../logic/progress";
import { syncServerLevelResults, useAbacusSave } from "../logic/store";
import { formatDuration } from "../format";
import { AbacusPaths, useBack, useOpenLevel } from "../nav";
import { SorobanBoard } from "../components/Soroban";
import { Pip } from "../components/Pip";
import { AbacusButton, AbacusCard, AbacusPage, AbacusTopBar, CircleIconButton, GhostButton, OpBadge, SectionTitle, StatBox, ThinProgress } from "../components/AbacusUi";
import { AbacusColors, opColor, useAbacusAnimate, useCycle } from "../components/theme";

const HERO_DEMO = [0, 1, 3, 5, 7, 9, 25, 138, 2026] as const;

export default function AbacusHomeScreen() {
  const save = useAbacusSave();
  const navigate = useNavigate();
  const back = useBack(`${KidPaths.funAndLearn}?tab=games`);
  const openLevel = useOpenLevel();
  const animate = useAbacusAnimate(save.settings);

  useEffect(() => {
    void syncServerLevelResults();
  }, []);

  const completed = SaveView.completedLevels(save);
  const next = SaveView.nextLevel(save);
  const today = abacusToday();
  const doneToday = SaveView.dailyRecord(save, today) != null;
  const rank = SaveView.rank(save);

  return (
    <AbacusPage>
      <AbacusTopBar
        title={S.gameTitle()}
        onBack={back}
        actions={
          <CircleIconButton label={S.settings()} onClick={() => navigate(AbacusPaths.settings)}>
            <Icons.Settings />
          </CircleIconButton>
        }
      />
      <Hero animate={animate} />
      <div className="ab-row ab-row--stretch">
        <StatBox className="ab-grow" value={`${SaveView.totalStars(save)}/${AbacusLevels.MAX_STARS}`} label={S.stars()} accent={AbacusColors.yellow} />
        <StatBox className="ab-grow" value={`${completed}/${AbacusLevels.COUNT}`} label={S.levels()} accent={AbacusColors.turquoise} />
        <StatBox className="ab-grow" value={rank} label={S.rank()} accent={AbacusColors.purple} onClick={() => navigate(AbacusPaths.progress)} />
      </div>
      <AbacusButton onClick={() => openLevel(next)}>{completed === 0 ? S.startLearningLevel1() : S.continueLearningLevel(next)}</AbacusButton>
      <div className="ab-row">
        <GhostButton className="ab-grow" color={AbacusColors.turquoise} onClick={() => navigate(AbacusPaths.learn)}>
          {S.learnAbacus()}
        </GhostButton>
        <GhostButton className="ab-grow" color={AbacusColors.purple} onClick={() => navigate(AbacusPaths.levels)}>
          {S.selectLevel()}
        </GhostButton>
      </div>

      <SectionTitle>{S.gameModesSection()}</SectionTitle>
      <div className="ab-grid2">
        <ModeTile icon="⏱" title={S.timeAttack()} detail={S.bestValue(SaveView.mode(save, "time-attack").bestScore)} color={AbacusColors.orange} onClick={() => navigate(AbacusPaths.play("time-attack", "0"))} />
        <ModeTile icon="🎯" title={S.accuracy()} detail={S.bestPercent(SaveView.mode(save, "accuracy").bestAccuracy)} color={AbacusColors.turquoise} onClick={() => navigate(AbacusPaths.modes)} />
        <ModeTile icon="♾" title={S.endlessShort()} detail={S.bestSolved(SaveView.mode(save, "endless").mostCorrect)} color={AbacusColors.purple} onClick={() => navigate(AbacusPaths.play("endless", "0"))} />
        <ModeTile icon="📅" title={S.dailyShort()} detail={doneToday ? S.doneToday() : S.streakValue(SaveView.dailyStreak(save, today))} color={AbacusColors.sky} onClick={() => navigate(AbacusPaths.daily)} />
      </div>

      <SectionTitle>{S.yourOperations()}</SectionTitle>
      {ABACUS_OPS.map((op) => (
        <OpProgressCard key={op} save={save} op={op} onClick={() => navigate(AbacusPaths.levels)} />
      ))}

      <div className="ab-row">
        <GhostButton className="ab-grow" color={AbacusColors.sky} onClick={() => navigate(AbacusPaths.howTo)}>
          {S.howToPlayButton()}
        </GhostButton>
        <GhostButton className="ab-grow" color={AbacusColors.orangeDeep} onClick={() => navigate(AbacusPaths.progress)}>
          {S.myProgressButton()}
        </GhostButton>
      </div>
    </AbacusPage>
  );
}

function Hero({ animate }: { animate: boolean }) {
  const shown = useCycle(HERO_DEMO, 1400, animate, 138);
  return (
    <AbacusCard accent={AbacusColors.purple} className="ab-card--hero">
      <div className="ab-row">
        <div className="ab-grow">
          <p className="ab-hero-title ab-ink">{S.gameTitleCaps()}</p>
          <p className="ab-hero-tag">{S.tagline()}</p>
        </div>
        <Pip mood="happy" size={64} animate={animate} />
      </div>
      <div className="ab-stack-gap" />
      <SorobanBoard state={Sorobans.of(shown)} onChange={null} animate={animate} height={150} showLabels={false} />
      <p className="ab-soft ab-small ab-center" style={{ fontWeight: 600, paddingTop: 6 }} aria-live="off">
        {S.beadsShow(shown)}
      </p>
    </AbacusCard>
  );
}

function ModeTile({ icon, title, detail, color, onClick }: { icon: string; title: string; detail: string; color: string; onClick: () => void }) {
  return (
    <AbacusCard accent={color} onClick={onClick} className="ab-mode-tile" label={`${title}. ${detail}`}>
      <span className="ab-mode-icon" aria-hidden>
        {icon}
      </span>
      <span className="ab-ink ab-black" style={{ fontSize: 16 }}>
        {title}
      </span>
      <span className="ab-soft ab-tiny" style={{ fontWeight: 600 }}>
        {detail}
      </span>
    </AbacusCard>
  );
}

function OpProgressCard({ save, op, onClick }: { save: AbacusSave; op: AbacusOp; onClick: () => void }) {
  const done = SaveView.levelsCompleted(save, op);
  const first = AbacusLevels.firstLevelOf(op);
  const best = SaveView.bestTime(save, op);
  return (
    <AbacusCard accent={opColor(op)} onClick={onClick} className="ab-card--compact">
      <span className="ab-row" style={{ gap: 12 }}>
        <OpBadge op={op} />
        <span className="ab-grow" style={{ display: "flex", flexDirection: "column" }}>
          <span className="ab-ink ab-black" style={{ fontSize: 16 }}>
            {OpInfo.title(op)}
          </span>
          <span className="ab-soft ab-tiny">{best != null ? S.opLevelsDoneBest(first, first + 4, done, formatDuration(best)) : S.opLevelsDone(first, first + 4, done)}</span>
          <ThinProgress fraction={done / 5} color={opColor(op)} />
        </span>
        <span className="ab-accent-text ab-black" style={{ fontSize: 14 }}>
          ★ {SaveView.stars(save, op)}/15
        </span>
      </span>
    </AbacusCard>
  );
}
