/**
 * Fun & Learn → Games — port of mobile `PuzzleGameCards`: one card per Tamixa game with levels, stars, progress
 * and a Play button. Mobile reads each game's on-device progress store; the web reads the shared rewards
 * (`getLevelResults`), which every game reports to, so it is the same across devices.
 */
import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { getLevelResults, TamixaGames } from "../../kid/rewards";
import { KidPaths } from "../../kid/paths";
import { img, useTheme } from "../../kid/theme";
import { ProgressBar } from "../../kid/ui";
import { Play3DButton } from "./parts";
import { GamesText } from "./strings";
import { ButtonStyles, type ButtonStyle, type CssVars } from "./styles";
import { summarizeLevels, type LevelSummary } from "./games";

interface GameCard {
  game: string;
  path: string;
  title: () => string;
  subtitle: () => string;
  description: () => string;
  levels: number;
  glow: string;
  button: ButtonStyle;
  art: { src: string } | { emoji: string };
}

/** Level counts from mobile: AbacusLevels.COUNT, MemoryLevels, TangramLevelData, 10 worlds × 12 levels × 2 languages. */
const GAMES: GameCard[] = [
  { game: TamixaGames.ABACUS_SPEED_MATHS, path: KidPaths.abacus, title: GamesText.abacusTitle, subtitle: GamesText.abacusSubtitle, description: GamesText.abacusDescription, levels: 20, glow: "#4ADE80", button: ButtonStyles.abacus, art: { src: img("game_abacus.png") } },
  { game: TamixaGames.MEMORY_MATCH, path: KidPaths.memoryMatch, title: GamesText.memoryTitle, subtitle: GamesText.memorySubtitle, description: GamesText.memoryDescription, levels: 20, glow: "#22D3EE", button: ButtonStyles.memory, art: { emoji: "🃏" } },
  { game: TamixaGames.TANGRAM, path: KidPaths.tangram, title: GamesText.tangramTitle, subtitle: GamesText.tangramSubtitle, description: GamesText.tangramDescription, levels: 60, glow: "#FF8A5B", button: ButtonStyles.tangram, art: { src: img("game_tangram.png") } },
  { game: TamixaGames.WORD_DETECTIVE, path: KidPaths.wordDetective, title: GamesText.detectiveTitle, subtitle: GamesText.detectiveTagline, description: GamesText.detectiveDescription, levels: 240, glow: "#818CF8", button: ButtonStyles.detective, art: { emoji: "🔍" } },
];

export default function GamesTab() {
  const navigate = useNavigate();
  const { isAncient } = useTheme();
  const [progress, setProgress] = useState<Record<string, LevelSummary>>({});

  useEffect(() => {
    let alive = true;
    void Promise.all(GAMES.map(async (g) => [g.game, summarizeLevels(await getLevelResults(g.game))] as const)).then((entries) => {
      if (alive) setProgress(Object.fromEntries(entries));
    });
    return () => {
      alive = false;
    };
  }, []);

  return (
    <div className="d-games" style={{ paddingTop: 8, paddingBottom: 16 }}>
      {GAMES.map((g) => {
        const p = progress[g.game] ?? { completed: 0, stars: 0 };
        const title = g.title();
        return (
          <article key={g.game} className={isAncient ? "d-game" : "k-card d-game d-game--kin"} style={{ "--glow": g.glow } as CssVars}>
            <div className="d-row d-row--art">
              <div className="d-game-art" aria-hidden>
                {"src" in g.art ? <img src={g.art.src} alt="" /> : g.art.emoji}
              </div>
              <div className="d-grow">
                <h3>{title}</h3>
                <p className="d-text d-game-sub" style={{ fontSize: 15, fontWeight: 700, color: g.button.depth, marginTop: 2 }}>
                  {g.subtitle()}
                </p>
                <p className="d-text d-soft" style={{ fontSize: 14, lineHeight: 1.35, marginTop: 6 }}>
                  {g.description()}
                </p>
              </div>
            </div>
            <div className="d-row" style={{ marginTop: 14, gap: 8, flexWrap: "wrap" }}>
              <span className="k-chip" style={{ cursor: "default" }}>
                🧩 {GamesText.levelsCount(g.levels)}
              </span>
              <span className="k-chip" style={{ cursor: "default" }}>
                ⭐ {p.stars}
              </span>
              <span className="d-grow d-soft" style={{ fontSize: 13, fontWeight: 600, textAlign: "end" }}>
                {GamesText.levelsCompleted(p.completed, g.levels)}
              </span>
            </div>
            <div style={{ margin: "10px 0 16px" }}>
              <ProgressBar value={p.completed / g.levels} label={GamesText.levelsCompleted(p.completed, g.levels)} />
            </div>
            <Play3DButton
              label={GamesText.play()}
              style={g.button}
              onClick={() => navigate(g.path)}
              ariaLabel={`${GamesText.play()} ${title}. ${GamesText.levelsCount(g.levels)}. ${p.completed}/${g.levels}`}
            />
          </article>
        );
      })}
    </div>
  );
}
