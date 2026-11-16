/**
 * One Daily Discovery item — port of mobile `DailyItemScreen`. Thirukkural: verified couplet, meaning, age notes,
 * explanation, moral, example and today's small activity. Proverb: sourced proverb, meanings and a quick question.
 * Riddle: typed answer with hint and reveal. Brain teaser: multiple choice with hint and steps. Tongue twister:
 * pronunciation and practice. Correct answers earn shared Tamixa rewards; Listen reads aloud (speechSynthesis).
 */
import { useCallback, useEffect, useRef, useState } from "react";
import { useNavigate, useParams } from "react-router-dom";
import { Chip, Page, Skeleton } from "../../kid/ui";
import { Icons } from "../../kid/icons";
import { KidPaths } from "../../kid/paths";
import { reportCompletion, TamixaGames, type RewardOutcome } from "../../kid/rewards";
import { logger } from "../../lib/logger";
import { fetchDailyItem, postDailyProgress, setDailyFavorite } from "./api";
import { BrainTeaserBody, KuralBody, ProverbBody, RiddleBody, TongueTwisterBody } from "./bodies";
import { dailyLevelKey, isCompleted, starsForAttempts } from "./content";
import { Confetti, Panel, Play3DButton } from "./parts";
import { useSpeech } from "./speech";
import { invalidateDailyPackage, markDailyItemCompleted, setDailyLanguage, useDailySettings } from "./store";
import { dailyStrings } from "./strings";
import { ButtonStyles } from "./styles";
import { AGE_BAND_KEY, DailyCategories, type DailyItem } from "./types";
import "./daily.css";

/** Analytics hook of mobile (`trackDaily`): logged without personal data. */
function track(action: string, category: string, language: string | null) {
  logger.info("daily", "track", { action, category, language });
}

export default function DailyItemScreen() {
  const { id } = useParams();
  const itemId = Number(id);
  const navigate = useNavigate();
  const { lang, band } = useDailySettings();
  const s = dailyStrings(lang);
  const speech = useSpeech();

  const [reload, setReload] = useState(0);
  const [item, setItem] = useState<DailyItem | null>(null);
  const [failed, setFailed] = useState(false);
  const [completed, setCompleted] = useState(false);
  const [favorite, setFavorite] = useState(false);
  const [celebrate, setCelebrate] = useState(false);
  const [rewardOutcome, setRewardOutcome] = useState<RewardOutcome | undefined>(undefined);
  const langRef = useRef(lang);
  langRef.current = lang;

  useEffect(() => {
    let alive = true;
    setFailed(false);
    setItem(null);
    if (!Number.isInteger(itemId) || itemId <= 0) {
      setFailed(true);
      return;
    }
    fetchDailyItem(itemId)
      .then((it) => {
        if (!alive) return;
        setItem(it);
        setCompleted(isCompleted(it));
        setFavorite(it.favorite === true);
        setRewardOutcome(undefined);
        track("opened", it.category, langRef.current);
      })
      .catch((err: unknown) => {
        logger.warn("daily", "item load failed", { itemId, err: err instanceof Error ? err.name : String(err) });
        if (alive) setFailed(true);
      });
    return () => {
      alive = false;
    };
  }, [itemId, reload]);

  const { stop } = speech;
  useEffect(() => stop, [itemId, stop]);

  const complete = useCallback(
    (correct: boolean | null, attempts: number) => {
      if (!item) return;
      const first = !completed;
      setCompleted(true);
      postDailyProgress(item.id, { completed: true, correct, attempts, language: lang, ageBand: AGE_BAND_KEY[band] })
        .then(() => markDailyItemCompleted(item.id))
        .catch((err: unknown) => {
          logger.warn("daily", "progress failed", { itemId: item.id, err: err instanceof Error ? err.name : String(err) });
          invalidateDailyPackage();
        });
      if (first) {
        setCelebrate(true);
        track("completed", item.category, lang);
      }
    },
    [item, completed, lang, band],
  );

  /** Shared Tamixa rewards for a solved item: first try 3 stars, second 2, later 1. */
  const reward = useCallback(
    (attempts: number) => {
      if (!item) return;
      setRewardOutcome(undefined);
      void reportCompletion(TamixaGames.DAILY_DISCOVERY, dailyLevelKey(item.id), starsForAttempts(attempts)).then(setRewardOutcome);
    },
    [item],
  );

  const answerQuiz = useCallback(
    (correct: boolean, attempts: number) => {
      if (!item) return;
      track(correct ? "answer_correct" : "answer_wrong", item.category, lang);
      if (correct) {
        complete(attempts === 1, attempts);
        reward(attempts);
      }
    },
    [item, lang, complete, reward],
  );

  const revealQuiz = useCallback(() => {
    if (!item) return;
    track("revealed", item.category, lang);
    complete(false, 3);
  }, [item, lang, complete]);

  const toggleFavorite = () => {
    if (!item) return;
    const next = !favorite;
    setFavorite(next);
    track(next ? "favorite" : "unfavorite", item.category, null);
    setDailyFavorite(item.id, next).catch((err: unknown) => {
      logger.warn("daily", "favorite failed", { itemId: item.id, err: err instanceof Error ? err.name : String(err) });
      setFavorite(!next);
    });
  };

  const onLanguage = (l: "ta" | "en") => {
    setDailyLanguage(l);
    speech.stop();
    if (item) track("language", item.category, l);
  };

  const common = item ? { item, lang, band, s, completed, listen: speech } : null;
  let body;
  if (failed && !item) {
    body = (
      <Panel glow="#A78BFA">
        <div className="d-pad-lg d-stack d-center">
          <p className="d-text" role="alert" style={{ fontSize: 16 }}>
            {s.loadFailed()}
          </p>
          <div style={{ width: 220, maxWidth: "100%" }}>
            <Play3DButton label={s.retry()} style={ButtonStyles.hero} icon={false} onClick={() => setReload((r) => r + 1)} />
          </div>
        </div>
      </Panel>
    );
  } else if (!item || !common) {
    body = (
      <div className="d-stack" aria-busy="true" aria-label={s.loading()}>
        {[0, 1, 2, 3].map((i) => (
          <Skeleton key={i} height={90} style={{ borderRadius: 22 }} />
        ))}
      </div>
    );
  } else {
    const quiz = { rewardOutcome, onAnswer: answerQuiz, onRevealed: revealQuiz };
    const onHint = () => track("hint", item.category, lang);
    switch (item.category) {
      case DailyCategories.THIRUKKURAL:
        body = <KuralBody key={item.id} {...common} onDone={() => complete(null, 0)} />;
        break;
      case DailyCategories.PROVERB:
        body = <ProverbBody key={item.id} {...common} {...quiz} />;
        break;
      case DailyCategories.RIDDLE:
        body = <RiddleBody key={item.id} {...common} {...quiz} onHint={onHint} />;
        break;
      case DailyCategories.BRAIN_TEASER:
        body = <BrainTeaserBody key={item.id} {...common} {...quiz} onHint={onHint} />;
        break;
      case DailyCategories.TONGUE_TWISTER:
        body = <TongueTwisterBody key={item.id} {...common} onDone={() => complete(null, 0)} />;
        break;
      default:
        body = (
          <Panel glow="#A78BFA">
            <p className="d-text d-pad-lg">{s.preparing()}</p>
          </Panel>
        );
    }
  }

  return (
    <Page>
      <div className="d-col">
        <header className="d-topbar">
          <button type="button" className="k-iconbtn" aria-label={s.back()} onClick={() => (window.history.length > 1 ? navigate(-1) : navigate(KidPaths.funAndLearn))}>
            <Icons.Back />
          </button>
          <h1>{item ? s.shortCategory(item.category) : s.title()}</h1>
          <Chip selected={lang === "ta"} onClick={() => onLanguage("ta")}>
            <span lang="ta" aria-label="தமிழ்">
              த
            </span>
          </Chip>
          <Chip selected={lang === "en"} onClick={() => onLanguage("en")}>
            <span lang="en" aria-label="English">
              En
            </span>
          </Chip>
          {item ? (
            <button type="button" className={`k-iconbtn ${favorite ? "d-fav--on" : ""}`} aria-label={s.favorite()} aria-pressed={favorite} onClick={toggleFavorite}>
              <Icons.Heart />
            </button>
          ) : null}
        </header>
        <div className="d-stack" style={{ gap: 14, paddingTop: 4, paddingBottom: 16 }}>
          {body}
        </div>
      </div>
      {celebrate ? <Confetti /> : null}
    </Page>
  );
}
