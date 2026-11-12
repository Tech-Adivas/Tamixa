/**
 * All Games (Home → Skill Quest → See all) — port of mobile `AllGamesScreen` with its `PuzzleGameCards`: one card per
 * Tamixa game with levels, stars, progress and Play. Progress comes from the shared rewards
 * (`GET /rewards/me/levels`), which every game reports to, so it is the same on every device.
 */
import { useNavigate } from "react-router-dom";
import { getLevelResults, TamixaGames } from "../../kid/rewards";
import { KidPaths } from "../../kid/paths";
import { img } from "../../kid/theme";
import { Page, PrimaryButton, ProgressBar, ScreenHeader, Skeleton } from "../../kid/ui";
import { progressFraction, summarizeLevels } from "./homeLogic";
import { GameStrings, HomeStrings } from "./strings";
import { useAsync } from "./useAsync";
import "./home.css";

interface GameCard {
  game: string;
  path: string;
  title: () => string;
  subtitle: () => string;
  description: () => string;
  /** Level counts from mobile: AbacusLevels.COUNT, MemoryLevels.count, TangramLevels.count, 10 worlds × 12 × 2 languages. */
  levels: number;
  art: { src: string } | { emoji: string };
  /** Art tile background (mobile hub card tint). */
  tint: string;
  /** Subtitle colour (mobile `buttonDepth`). */
  accent: string;
}

const GAMES: GameCard[] = [
  { game: TamixaGames.ABACUS_SPEED_MATHS, path: KidPaths.abacus, title: HomeStrings.abacusSpeedMaths, subtitle: GameStrings.abacusSubtitle, description: GameStrings.abacusDescription, levels: 20, art: { src: img("game_abacus.png") }, tint: "linear-gradient(180deg, #E3F8EF, #CDEFE1)", accent: "#14532D" },
  { game: TamixaGames.MEMORY_MATCH, path: KidPaths.memoryMatch, title: GameStrings.memoryTitle, subtitle: GameStrings.memorySubtitle, description: GameStrings.memoryDescription, levels: 20, art: { emoji: "🃏" }, tint: "linear-gradient(180deg, #E0FBF8, #C6F1F6)", accent: "#075E78" },
  { game: TamixaGames.TANGRAM, path: KidPaths.tangram, title: GameStrings.tangramTitle, subtitle: GameStrings.tangramSubtitle, description: GameStrings.tangramDescription, levels: 60, art: { src: img("game_tangram.png") }, tint: "linear-gradient(180deg, #FFEEE3, #FFE0CC)", accent: "#A62D46" },
  { game: TamixaGames.WORD_DETECTIVE, path: KidPaths.wordDetective, title: GameStrings.wordDetectiveTitle, subtitle: GameStrings.wordDetectiveSubtitle, description: GameStrings.wordDetectiveDescription, levels: 240, art: { emoji: "🔍" }, tint: "linear-gradient(180deg, #EEF0FF, #DDE1FF)", accent: "#312E81" },
];

type Progress = Record<string, { completed: number; stars: number }>;

async function loadProgress(): Promise<Progress> {
  // getLevelResults never throws (it logs and returns [] when offline), so one game can't hide the others.
  const entries = await Promise.all(GAMES.map(async (g) => [g.game, summarizeLevels(await getLevelResults(g.game))] as const));
  return Object.fromEntries(entries);
}

export default function AllGamesScreen() {
  const navigate = useNavigate();
  const state = useAsync(loadProgress, "all-games-progress", "all-games");

  return (
    <Page>
      <ScreenHeader title={HomeStrings.allGames()} />
      <div className="hm-allgames">
        {GAMES.map((g) => {
          const p = state.data?.[g.game];
          const completed = p?.completed ?? 0;
          const title = g.title();
          const done = GameStrings.levelsCompleted(completed, g.levels);
          return (
            <article key={g.game} className="k-card hm-gcard" aria-label={title}>
              <div className="hm-gcard-top">
                <div className="hm-gcard-art" style={{ background: g.tint }} aria-hidden>
                  {"src" in g.art ? <img src={g.art.src} alt="" /> : g.art.emoji}
                </div>
                <div className="hm-gcard-head">
                  <h2 className="hm-gcard-title">{title}</h2>
                  <p className="hm-gcard-sub" style={{ color: g.accent }}>
                    {g.subtitle()}
                  </p>
                </div>
              </div>
              <p className="hm-gcard-desc">{g.description()}</p>
              <div className="hm-gcard-stats">
                <span className="k-chip">🧩 {GameStrings.levelsCount(g.levels)}</span>
                <span className="k-chip">⭐ {p ? p.stars : "–"}</span>
              </div>
              {state.loading && !p ? (
                <Skeleton height={28} />
              ) : (
                <div>
                  <p className="hm-gcard-progress">{done}</p>
                  <ProgressBar value={progressFraction(completed, g.levels)} label={done} />
                </div>
              )}
              <PrimaryButton onClick={() => navigate(g.path)} label={`${GameStrings.play()} ${title}. ${GameStrings.levelsCount(g.levels)}. ${completed}/${g.levels}`}>
                {GameStrings.play()}
              </PrimaryButton>
            </article>
          );
        })}
      </div>
    </Page>
  );
}
