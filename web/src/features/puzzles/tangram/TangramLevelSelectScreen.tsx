/** Tangram level grid grouped by stage — web port of mobile `TangramLevelSelectScreen.kt`. Completed levels can be replayed. */
import { Fragment, useMemo } from "react";
import { useNavigate } from "react-router-dom";
import { KidPaths } from "../../../kid/paths";
import { TamixaGames } from "../../../kid/rewards";
import { useStore } from "../../../kid/storage";
import { ProgressBar, ScreenHeader } from "../../../kid/ui";
import { levelNumberStars, useGoBack, useServerLevelStars } from "../shared/hooks";
import { LevelTile, MascotBubble, Pill } from "../shared/PuzzleUi";
import { DIFFICULTY_GRADIENT } from "./colors";
import { TANGRAM_DIFFICULTIES, TangramLevels } from "./model";
import { completedCount, decodeTangramProgress, isUnlocked, mergeServerStars, tangramProgressStore, totalStars } from "./progress";
import { TangramStrings as S } from "./strings";
import { TangramThumbnail } from "./TangramThumbnail";

export default function TangramLevelSelectScreen() {
  const navigate = useNavigate();
  const goBack = useGoBack(KidPaths.allGames);
  const raw = useStore(tangramProgressStore);
  const server = useServerLevelStars(TamixaGames.TANGRAM);
  const progress = useMemo(() => mergeServerStars(decodeTangramProgress(raw), levelNumberStars(server)), [raw, server]);
  const levels = TangramLevels.all;
  const done = completedCount(progress);

  return (
    <div className="pz-screen pz-levels">
      <ScreenHeader title={S.title()} onBack={goBack} />
      <MascotBubble title={S.levelsIntro()} body={S.starsSummary(totalStars(progress), done, levels.length)} />
      <div style={{ marginTop: 12 }}>
        <ProgressBar value={done / levels.length} label={S.starsSummary(totalStars(progress), done, levels.length)} />
      </div>
      <div className="pz-levels-grid" style={{ marginTop: 12 }}>
        {TANGRAM_DIFFICULTIES.map((stage) => {
          const stageLevels = levels.filter((l) => l.difficulty === stage);
          if (stageLevels.length === 0) return null;
          return (
            <Fragment key={stage}>
              <div className="pz-stage-header">
                <Pill>{`${S.difficulty(stage)} · ${stageLevels[0].number}–${stageLevels[stageLevels.length - 1].number}`}</Pill>
              </div>
              {stageLevels.map((level) => {
                const unlocked = isUnlocked(progress, level.number);
                const result = progress.get(level.number) ?? null;
                let label = S.level(level.number);
                if (!unlocked) label += `. ${S.locked()}`;
                if (result) label += `. ${result.stars}/3 ⭐`;
                return (
                  <LevelTile
                    key={level.number}
                    number={level.number}
                    unlocked={unlocked}
                    stars={result ? result.stars : null}
                    gradient={DIFFICULTY_GRADIENT[level.difficulty]}
                    label={label}
                    onClick={() => navigate(`${KidPaths.tangram}/play/${level.number}`)}
                  >
                    <TangramThumbnail level={level} />
                  </LevelTile>
                );
              })}
            </Fragment>
          );
        })}
      </div>
    </div>
  );
}
