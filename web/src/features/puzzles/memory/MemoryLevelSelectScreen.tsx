/** Memory Match 20-level grid — web port of mobile `MemoryLevelSelectScreen.kt`. Completed levels can always be replayed. */
import { useMemo } from "react";
import { useNavigate } from "react-router-dom";
import { KidPaths } from "../../../kid/paths";
import { TamixaGames } from "../../../kid/rewards";
import { useStore } from "../../../kid/storage";
import { ProgressBar, ScreenHeader } from "../../../kid/ui";
import { useGoBack, levelNumberStars, useServerLevelStars } from "../shared/hooks";
import { LevelTile, MascotBubble } from "../shared/PuzzleUi";
import { MemoryLevels } from "./levels";
import { STAGE_GRADIENT } from "./colors";
import { completedCount, decodeMemoryProgress, highestUnlocked, isUnlocked, memoryProgressStore, mergeServerStars, resultFor, totalStars } from "./progress";
import { MemoryMatchStrings as S } from "./strings";

const memoryLevelPath = (n: number): string => `${KidPaths.memoryMatch}/play/${n}`;

export default function MemoryLevelSelectScreen() {
  const navigate = useNavigate();
  const goBack = useGoBack(KidPaths.allGames);
  const raw = useStore(memoryProgressStore);
  const server = useServerLevelStars(TamixaGames.MEMORY_MATCH);
  const progress = useMemo(() => mergeServerStars(decodeMemoryProgress(raw), levelNumberStars(server)), [raw, server]);
  const total = MemoryLevels.count;
  const done = completedCount(progress);

  return (
    <div className="pz-screen pz-levels">
      <ScreenHeader title={S.title()} onBack={goBack} />
      <div style={{ paddingBottom: 4 }}>
        <MascotBubble title={S.levelsCompleted(done, total)} body={done >= total ? S.allDone(totalStars(progress)) : S.starsAndNext(totalStars(progress), highestUnlocked(progress))} />
        <div style={{ marginTop: 12 }}>
          <ProgressBar value={done / total} label={S.levelsCompleted(done, total)} />
        </div>
      </div>
      <div className="pz-levels-grid" style={{ marginTop: 12 }}>
        {MemoryLevels.all.map((level) => {
          const unlocked = isUnlocked(progress, level.number);
          const result = resultFor(progress, level.number);
          let label = `${S.level(level.number)}, ${S.theme(level.theme)}`;
          if (!unlocked) label += `. ${S.locked()}`;
          if (result) label += `. ${result.stars}/3 ⭐`;
          return (
            <LevelTile
              key={level.number}
              number={level.number}
              unlocked={unlocked}
              stars={result ? result.stars : null}
              gradient={STAGE_GRADIENT[level.stage.name]}
              label={label}
              onClick={() => navigate(memoryLevelPath(level.number))}
            >
              <span style={{ display: "grid", placeItems: "center", width: 40, height: 40, borderRadius: "50%", background: "rgba(255,255,255,0.22)", fontSize: 22, lineHeight: 1 }} aria-hidden>
                {level.theme.icon.glyph}
              </span>
            </LevelTile>
          );
        })}
      </div>
    </div>
  );
}
