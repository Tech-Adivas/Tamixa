/**
 * Word Detective home — port of mobile `WordDetectiveHomeScreen.kt`: Play → language (English / தமிழ், one per session)
 * → mode → world → level. Also the Discovery Album and My Progress. Rewards shown are the shared Tamixa balance.
 * The current step lives in the URL query (replace navigation), so returning from a game restores the level list.
 */
import { useCallback, useEffect, useState, type CSSProperties } from "react";
import { useNavigate, useSearchParams } from "react-router-dom";
import "../shared/puzzles.css";
import "./wordDetective.css";
import { getLanguage } from "../../../kid/i18n";
import { KidPaths } from "../../../kid/paths";
import { TamixaGames, refreshRewardSummary, type GameAchievement } from "../../../kid/rewards";
import { Chip, ScreenHeader } from "../../../kid/ui";
import { Icons } from "../../../kid/icons";
import { useGoBack, useServerLevelStars } from "../shared/hooks";
import { BalanceChip, GlowProgressBar, HUB_GOLD, HubCard, HubPanel, Play3DButton, PzStarRow } from "../shared/PuzzleUi";
import { CatcherHeroStyle, DetectiveStyle, EnglishCardStyle, TamilCardStyle, type HubStyle } from "../shared/palette";
import { RewardStrings } from "../shared/rewardStrings";
import { CATEGORIES } from "./catalog";
import { DetectiveLevels, findCategory } from "./engine";
import { DETECTIVE_LANGUAGES, DETECTIVE_MODES, categoryName, languageFromCode, modeFromName, wordIn, type DetectiveCategory, type DetectiveLanguage, type DetectiveMode } from "./model";
import { detectiveGameUrl, detectiveHomeUrl, type HomeStep } from "./paths";
import { usePronunciation } from "./pronunciation";
import {
  albumFor,
  completedLevels,
  detectiveProgressStore,
  isCategoryUnlocked,
  isLevelUnlocked,
  levelStars,
  useDetectiveProgress,
  withLanguage,
  withServerLevels,
  type AlbumEntry,
  type WordDetectiveProgress,
} from "./progress";
import { LanguageCards, detectiveStrings, formatAlbumDate, type DetectiveStrings } from "./strings";
import { DetectiveMascot } from "./WordDetectiveArt";

const MODE_EMOJI: Record<DetectiveMode, string> = { WordHunter: "🔎", MysteryPicture: "🌑", PictureQuest: "🎨", AiDetective: "🎧" };
const STEPS: readonly HomeStep[] = ["home", "language", "mode", "world", "levels", "album", "progress"];
const PARENT: Record<HomeStep, HomeStep | null> = { home: null, language: "home", album: "home", progress: "home", mode: "language", world: "mode", levels: "world" };

export default function WordDetectiveHomeScreen() {
  const navigate = useNavigate();
  const [params] = useSearchParams();
  const progress = useDetectiveProgress();
  const leave = useGoBack(KidPaths.allGames);
  const serverStars = useServerLevelStars(TamixaGames.WORD_DETECTIVE);
  const [achievements, setAchievements] = useState<GameAchievement[]>([]);

  const stepParam = params.get("step") as HomeStep | null;
  const step: HomeStep = stepParam && STEPS.includes(stepParam) ? stepParam : "home";
  const language = languageFromCode(params.get("lang")) ?? languageFromCode(progress.lastLanguage);
  const mode = modeFromName(params.get("mode")) ?? "WordHunter";
  const category = findCategory(params.get("category") ?? "");

  // Before a language is chosen, the home uses the remembered one or the app language.
  const uiLang: DetectiveLanguage = language ?? (getLanguage() === "ta" ? "ta" : "en");
  const s = detectiveStrings(uiLang);

  useEffect(() => {
    void refreshRewardSummary();
  }, []);
  // Levels finished on the family's other devices unlock here too.
  useEffect(() => {
    if (serverStars.size > 0) detectiveProgressStore.set((p) => withServerLevels(p, serverStars));
  }, [serverStars]);

  const go = useCallback(
    (next: HomeStep, over: { lang?: DetectiveLanguage; mode?: DetectiveMode; category?: string | null } = {}) => {
      navigate(detectiveHomeUrl({ step: next, lang: over.lang ?? language, mode: over.mode ?? mode, category: over.category === undefined ? category?.id : over.category }), { replace: true });
    },
    [navigate, language, mode, category],
  );

  const goBack = () => {
    const parent = PARENT[step];
    if (parent === null) leave();
    else go(parent);
  };

  // Escape = the system back of mobile.
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.key === "Escape" && !e.defaultPrevented) goBack();
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  });

  const openProgress = () => {
    go("progress");
    void refreshRewardSummary().then((summary) => setAchievements(summary?.achievements ?? []));
  };

  const ls = detectiveStrings(language ?? uiLang);
  return (
    <div className="pz-screen wd-screen">
      <ScreenHeader title={s.title()} onBack={goBack} trailing={<BalanceChip />} />
      <main className="wd-column">
        {step === "home" && <HomeStep s={s} onPlay={() => go("language")} onAlbum={() => go("album", { lang: uiLang })} onProgress={openProgress} />}
        {step === "language" && (
          <LanguageStep
            s={s}
            onChoose={(chosen) => {
              detectiveProgressStore.set((p) => withLanguage(p, chosen));
              go("mode", { lang: chosen });
            }}
          />
        )}
        {step === "mode" && <ModeStep s={ls} onChoose={(m) => go("world", { mode: m })} />}
        {step === "world" && <WorldStep s={ls} language={language ?? uiLang} progress={progress} onChoose={(c) => go("levels", { category: c.id })} />}
        {step === "levels" &&
          (category ? (
            <LevelsStep s={ls} language={language ?? uiLang} category={category} progress={progress} onChoose={(level) => navigate(detectiveGameUrl(language ?? uiLang, mode, category.id, level))} />
          ) : (
            <WorldStep s={ls} language={language ?? uiLang} progress={progress} onChoose={(c) => go("levels", { category: c.id })} />
          ))}
        {step === "album" && <AlbumStep language={uiLang} progress={progress} onLanguage={(l) => go("album", { lang: l })} />}
        {step === "progress" && <ProgressStep language={uiLang} progress={progress} achievements={achievements} />}
      </main>
    </div>
  );
}

function StepTitle({ children }: { children: string }) {
  return <h2 className="wd-step-title">{children}</h2>;
}

function HomeStep({ s, onPlay, onAlbum, onProgress }: { s: DetectiveStrings; onPlay: () => void; onAlbum: () => void; onProgress: () => void }) {
  return (
    <>
      <HubCard style={DetectiveStyle}>
        <div className="wd-hero">
          <DetectiveMascot size={120} state="IDLE" />
          <h2 className="wd-hero-title">Word Detective · சொல் வேட்டை</h2>
          <p className="wd-hero-tagline" style={{ color: DetectiveStyle.buttonDepth }}>
            {s.tagline()}
          </p>
          <p className="wd-hero-desc">{s.description()}</p>
        </div>
      </HubCard>
      <Play3DButton label={s.play()} style={DetectiveStyle} onClick={onPlay} />
      <Play3DButton label={s.album()} style={TamilCardStyle} onClick={onAlbum} showIcon={false} />
      <Play3DButton label={s.progress()} style={EnglishCardStyle} onClick={onProgress} showIcon={false} />
    </>
  );
}

function LanguageStep({ s, onChoose }: { s: DetectiveStrings; onChoose: (l: DetectiveLanguage) => void }) {
  return (
    <>
      <StepTitle>{s.chooseLanguage()}</StepTitle>
      <LanguageCard style={EnglishCardStyle} letters="A B C" title={LanguageCards.ENGLISH} subtitle={LanguageCards.ENGLISH_SUB} lang="en" onClick={() => onChoose("en")} />
      <LanguageCard style={TamilCardStyle} letters="அ ஆ இ" title={LanguageCards.TAMIL} subtitle={LanguageCards.TAMIL_SUB} lang="ta" onClick={() => onChoose("ta")} />
    </>
  );
}

function LanguageCard({ style, letters, title, subtitle, lang, onClick }: { style: HubStyle; letters: string; title: string; subtitle: string; lang: string; onClick: () => void }) {
  return (
    <HubCard style={style} onClick={onClick} label={`${title}. ${subtitle}`}>
      <span className="wd-lang-card" lang={lang}>
        <span className="wd-lang-letters" style={{ background: `linear-gradient(135deg, ${style.button.join(", ")})` }}>
          {letters}
        </span>
        <span className="wd-lang-text">
          <span className="wd-lang-title">{title}</span>
          <span className="wd-lang-sub" style={{ color: style.buttonDepth }}>
            {subtitle}
          </span>
        </span>
        <DetectiveMascot size={64} state="TALKING" />
      </span>
    </HubCard>
  );
}

const MODE_STYLES: readonly HubStyle[] = [DetectiveStyle, EnglishCardStyle, TamilCardStyle, CatcherHeroStyle];

function ModeStep({ s, onChoose }: { s: DetectiveStrings; onChoose: (m: DetectiveMode) => void }) {
  return (
    <>
      <StepTitle>{s.chooseMode()}</StepTitle>
      {DETECTIVE_MODES.map((m, i) => (
        <HubPanel key={m} glow={MODE_STYLES[i].glow} onClick={() => onChoose(m)} label={`${s.modeName(m)}. ${s.modeDescription(m)}`}>
          <span className="wd-row">
            <span className="wd-mode-badge" style={{ background: `linear-gradient(135deg, ${MODE_STYLES[i].button.join(", ")})` }} aria-hidden>
              {MODE_EMOJI[m]}
            </span>
            <span className="wd-row-text">
              <span className="wd-row-title">{s.modeName(m)}</span>
              <span className="wd-row-sub">{s.modeDescription(m)}</span>
            </span>
          </span>
        </HubPanel>
      ))}
    </>
  );
}

const WORLD_STYLES: readonly HubStyle[] = [EnglishCardStyle, TamilCardStyle, DetectiveStyle];

function WorldStep({ s, language, progress, onChoose }: { s: DetectiveStrings; language: DetectiveLanguage; progress: WordDetectiveProgress; onChoose: (c: DetectiveCategory) => void }) {
  return (
    <>
      <StepTitle>{s.chooseWorld()}</StepTitle>
      <div className="wd-grid2">
        {CATEGORIES.map((c, index) => {
          const unlocked = isCategoryUnlocked(progress, language, index, CATEGORIES);
          const done = completedLevels(progress, language, c.id);
          const style = WORLD_STYLES[index % 3];
          return (
            <HubPanel
              key={c.id}
              glow={unlocked ? style.glow : "var(--k-text-soft)"}
              onClick={() => onChoose(c)}
              disabled={!unlocked}
              label={`${categoryName(c, language)}. ${s.levelsDone(done, DetectiveLevels.COUNT)}${unlocked ? "" : `. ${s.locked()}`}`}
              className="wd-world"
            >
              <span className="wd-world-art" style={{ "--wd-halo": style.glow } as CSSProperties}>
                {unlocked ? <span className="wd-world-emoji">{c.emoji}</span> : <Icons.Lock size={30} />}
              </span>
              <span className="wd-world-name">{categoryName(c, language)}</span>
              <span className="wd-small">{s.levelsDone(done, DetectiveLevels.COUNT)}</span>
              <GlowProgressBar value={done / DetectiveLevels.COUNT} style={style} />
              {!unlocked ? <span className="wd-tiny">{s.unlockHint()}</span> : null}
            </HubPanel>
          );
        })}
      </div>
    </>
  );
}

function LevelsStep({ s, language, category, progress, onChoose }: { s: DetectiveStrings; language: DetectiveLanguage; category: DetectiveCategory; progress: WordDetectiveProgress; onChoose: (level: number) => void }) {
  return (
    <>
      <div className="wd-levels-head">
        <span className="wd-levels-emoji" aria-hidden>
          {category.emoji}
        </span>
        <h2 className="wd-step-title wd-step-title--left">
          {categoryName(category, language)} · {s.chooseLevel()}
        </h2>
      </div>
      <div className="wd-grid4">
        {Array.from({ length: DetectiveLevels.COUNT }, (_, i) => i + 1).map((level) => {
          const unlocked = isLevelUnlocked(progress, language, category.id, level);
          const stars = levelStars(progress, language, category.id, level);
          const cfg = DetectiveLevels.config(level);
          return (
            <HubPanel
              key={level}
              glow={stars > 0 ? HUB_GOLD : unlocked ? DetectiveStyle.glow : "var(--k-text-soft)"}
              corner={18}
              onClick={() => onChoose(level)}
              disabled={!unlocked}
              label={s.level(level) + (unlocked ? `. ${stars}/3 ⭐` : `. ${s.locked()}`)}
              className="wd-level"
            >
              <span className={`wd-level-num ${unlocked ? "" : "wd-level-num--locked"}`}>{level}</span>
              {unlocked ? (
                <span className="wd-level-size" style={{ color: DetectiveStyle.buttonDepth }}>
                  {cfg.size}×{cfg.size}
                </span>
              ) : (
                <Icons.Lock size={20} className="wd-level-lock" />
              )}
              <PzStarRow earned={stars} size={13} />
            </HubPanel>
          );
        })}
      </div>
    </>
  );
}

function AlbumStep({ language, progress, onLanguage }: { language: DetectiveLanguage; progress: WordDetectiveProgress; onLanguage: (l: DetectiveLanguage) => void }) {
  const s = detectiveStrings(language);
  const { speak, soundUnavailable } = usePronunciation(language);
  const entries = albumFor(progress, language);
  return (
    <>
      <StepTitle>{s.album()}</StepTitle>
      <div className="wd-chips" role="group" aria-label={s.chooseLanguage()}>
        <Chip selected={language === "en"} onClick={() => onLanguage("en")}>
          {LanguageCards.ENGLISH}
        </Chip>
        <Chip selected={language === "ta"} onClick={() => onLanguage("ta")}>
          {LanguageCards.TAMIL}
        </Chip>
      </div>
      <p className="wd-soft">{s.wordsInAlbum(entries.length)}</p>
      {soundUnavailable ? <p className="wd-soft">{s.soundUnavailable()}</p> : null}
      {entries.length === 0 ? (
        <HubPanel>
          <p className="wd-empty">{s.albumEmpty()}</p>
        </HubPanel>
      ) : (
        <div className="wd-grid2">
          {entries.map((e) => (
            <AlbumCard key={`${e.language}:${e.wordId}`} entry={e} language={language} s={s} onHear={speak} />
          ))}
        </div>
      )}
    </>
  );
}

function AlbumCard({ entry, language, s, onHear }: { entry: AlbumEntry; language: DetectiveLanguage; s: DetectiveStrings; onHear: (text: string) => void }) {
  const category = findCategory(entry.categoryId);
  const word = category?.words.find((w) => w.id === entry.wordId);
  if (!category || !word) return null;
  const text = wordIn(language, word);
  return (
    <HubPanel glow={HUB_GOLD} className="wd-album-card">
      <span className="wd-album-emoji" aria-hidden>
        {word.emoji}
      </span>
      <span className="wd-album-word">{text}</span>
      <span className="wd-small" style={{ color: DetectiveStyle.buttonDepth }}>
        {categoryName(category, language)}
      </span>
      <span className="wd-tiny">{s.discoveredOn(formatAlbumDate(entry.firstFoundAt))}</span>
      <span className="wd-tiny">{s.foundTimes(entry.timesFound)}</span>
      <button type="button" className="k-iconbtn wd-hear" aria-label={`${s.hear()} ${text}`} onClick={() => onHear(text)}>
        <Icons.Volume />
      </button>
    </HubPanel>
  );
}

function ProgressStep({ language, progress, achievements }: { language: DetectiveLanguage; progress: WordDetectiveProgress; achievements: GameAchievement[] }) {
  const s = detectiveStrings(language);
  return (
    <>
      <StepTitle>{s.progress()}</StepTitle>
      <div className="wd-center">
        <BalanceChip />
      </div>
      {DETECTIVE_LANGUAGES.map((lang) => (
        <HubPanel key={lang} glow={lang === "ta" ? TamilCardStyle.glow : EnglishCardStyle.glow}>
          <div className="wd-progress-card" lang={lang}>
            <span className="wd-row-title">{lang === "ta" ? LanguageCards.TAMIL : LanguageCards.ENGLISH}</span>
            <span className="wd-small">{detectiveStrings(lang).wordsInAlbum(albumFor(progress, lang).length)}</span>
            {CATEGORIES.map((c) => {
              const done = completedLevels(progress, lang, c.id);
              return (
                <div key={c.id} className="wd-progress-row">
                  <span className="wd-progress-name">
                    {c.emoji} {categoryName(c, lang)}
                  </span>
                  <span className="wd-progress-bar">
                    <GlowProgressBar value={done / DetectiveLevels.COUNT} style={DetectiveStyle} label={`${categoryName(c, lang)} ${done}/${DetectiveLevels.COUNT}`} />
                  </span>
                  <span className="wd-small">
                    {done}/{DetectiveLevels.COUNT}
                  </span>
                </div>
              );
            })}
          </div>
        </HubPanel>
      ))}
      {achievements.length > 0 ? (
        <>
          <h3 className="wd-step-title wd-step-title--left">{s.achievements()}</h3>
          <ul className="wd-achievements">
            {achievements.map((a) => (
              <li key={a.type} className={a.earned ? "wd-ach--earned" : "wd-ach--locked"}>
                {a.earned ? "🏅 " : "🔒 "}
                {RewardStrings.achievement(a.type, a.title, language)}
              </li>
            ))}
          </ul>
        </>
      ) : null}
    </>
  );
}
