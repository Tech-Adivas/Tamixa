/**
 * After the last step (mobile `ActivityResultScreens.kt`): "You made it!", the optional photo, and what the app
 * noticed. The creation and badge are already saved before any of these screens — a photo is never required.
 */
import { useEffect, useRef, useState, type ChangeEvent } from "react";
import { Navigate, useNavigate, useParams } from "react-router-dom";
import { useLanguage } from "../../kid/i18n";
import { logger } from "../../lib/logger";
import { Icons } from "../../kid/icons";
import { useReducedMotion } from "../../kid/useReducedMotion";
import { findActivity } from "./catalog";
import { readAloudText, spokenText } from "./helpers";
import { resolveL, type CraftActivity, type Creation, type LText } from "./model";
import { narrator, trackActivity } from "./narrator";
import { noticingOutcomeFrom, type NoticingOutcome } from "./noticing";
import { ActivityPaths } from "./paths";
import { notice, savePhoto, skipNoticing } from "./photoFlow";
import { ActivitiesSaves, useActivitiesSave } from "./store";
import { ActivitiesStrings as S } from "./strings";
import { ActivitiesScreen, ActivityArt, BadgeDialog, BadgeMedal, BigButton, Body, ConfettiBurst, CreationPhoto, Headline, InfoCard, ParentGateDialog, PulsingEmoji, SoftButton } from "./ui";

const TAG = "activities-photo";

const BigEmoji = ({ emoji }: { emoji: string }) => (
  <div style={{ fontSize: 64, lineHeight: 1.1 }} aria-hidden>
    {emoji}
  </div>
);

// ---------- You made it! ----------

export function ActivityCompleteScreen() {
  const { activityId, creationId } = useParams();
  const activity = findActivity(activityId);
  if (!activity || !creationId) return <Navigate to={ActivityPaths.home} replace />;
  return <ActivityComplete key={creationId} activity={activity} creationId={creationId} />;
}

function ActivityComplete({ activity, creationId }: { activity: CraftActivity; creationId: string }) {
  const navigate = useNavigate();
  const lang = useLanguage();
  const reducedMotion = useReducedMotion();
  const [savedPop, setSavedPop] = useState(false);
  const timer = useRef<ReturnType<typeof setTimeout> | undefined>(undefined);
  useEffect(() => () => clearTimeout(timer.current), []);

  const onSaveToCreations = () => {
    if (savedPop) return;
    setSavedPop(true);
    timer.current = setTimeout(() => navigate(ActivityPaths.myCreations, { replace: true }), reducedMotion ? 300 : 900);
  };

  return (
    <>
      <ActivitiesScreen title="" closeIcon onBack={() => navigate(ActivityPaths.home)}>
        <div className="ka-stack ka-center">
          <BigEmoji emoji="🎉" />
          <h2 className="ka-title-xl ka-onbg" aria-live="polite" style={{ fontSize: 32 }}>
            {S.youMadeIt()}
          </h2>
          <InfoCard style={{ width: "100%" }}>
            <div className="ka-row-line" style={{ textAlign: "left" }}>
              <ActivityArt activity={activity} emojiSize={46} style={{ width: 84, height: 84, borderRadius: 18, flexShrink: 0 }} />
              <div style={{ minWidth: 0 }}>
                <div className="ka-text" style={{ fontSize: 20, fontWeight: 800 }}>
                  {resolveL(activity.title, lang)}
                </div>
                <div className="ka-soft" style={{ fontSize: 16 }}>
                  {S.youFinished()}
                </div>
              </div>
            </div>
          </InfoCard>
          <InfoCard style={{ width: "100%" }}>
            <div className="ka-row-line" style={{ textAlign: "left" }}>
              <BadgeMedal icon={activity.badge.icon} size={84} />
              <div style={{ minWidth: 0 }}>
                <div className="ka-soft" style={{ fontSize: 14, fontWeight: 700 }}>
                  🏅 {S.newBadge()}
                </div>
                <div className="ka-text" style={{ fontSize: 20, fontWeight: 800 }}>
                  {resolveL(activity.badge.title, lang)}
                </div>
              </div>
            </div>
          </InfoCard>
          <BigButton text={S.showMyCreation()} onClick={() => navigate(ActivityPaths.photo(activity.id, creationId), { replace: true })} />
          <SoftButton text={S.saveToMyCreations()} onClick={onSaveToCreations} style={{ width: "100%" }} />
          {savedPop ? (
            <div className="k-card ka-pill-note" role="status">
              <span aria-hidden style={{ fontSize: 22 }}>
                🖼
              </span>
              {S.savedToCreations()}
            </div>
          ) : null}
        </div>
      </ActivitiesScreen>
      <ConfettiBurst reducedMotion={reducedMotion} />
    </>
  );
}

// ---------- Optional photo ----------

type PhotoStage = { kind: "Choose" } | { kind: "Saving" } | { kind: "TryAgain"; storageFull: boolean } | { kind: "AskParent" };

/** "Want to show us what you made?" — camera / gallery / skip, local checks, and the grown-up gate when required. */
export function ActivityPhotoScreen() {
  const { activityId, creationId } = useParams();
  const save = useActivitiesSave();
  const activity = findActivity(activityId);
  const creation = creationId ? ActivitiesSaves.creation(save, creationId) : null;
  if (!activity || !creation) return <Navigate to={ActivityPaths.myCreations} replace />;
  return <ActivityPhoto key={creation.id} activity={activity} creation={creation} />;
}

function ActivityPhoto({ activity, creation }: { activity: CraftActivity; creation: Creation }) {
  const navigate = useNavigate();
  const lang = useLanguage();
  const [stage, setStage] = useState<PhotoStage>({ kind: "Choose" });
  const cameraInput = useRef<HTMLInputElement>(null);
  const galleryInput = useRef<HTMLInputElement>(null);
  const mounted = useRef(true);

  useEffect(() => {
    mounted.current = true;
    trackActivity("photo_option_shown", activity.id);
    return () => {
      mounted.current = false;
    };
  }, [activity.id]);

  const goNoticing = () => navigate(ActivityPaths.noticing(activity.id, creation.id), { replace: true });

  const onFile = (e: ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0] ?? null;
    e.target.value = ""; // picking the same file again must fire change again
    if (!file) return; // cancelled: stay on the choice
    trackActivity("photo_taken", activity.id);
    setStage({ kind: "Saving" });
    savePhoto(creation.id, file).then(
      (result) => {
        if (!mounted.current) return;
        if (result.kind === "TryAgain") setStage({ kind: "TryAgain", storageFull: false });
        else if (result.kind === "CouldNotSave") setStage({ kind: "TryAgain", storageFull: result.storageFull });
        else if (result.upload === "AskParent") setStage({ kind: "AskParent" });
        else goNoticing();
      },
      (err: unknown) => {
        // savePhoto handles its own failures; this is only an unexpected error. No photo data in the log.
        logger.warn(TAG, "unexpected photo save error", { activityId: activity.id, err: String(err) });
        if (mounted.current) setStage({ kind: "TryAgain", storageFull: false });
      },
    );
  };

  const skip = () => {
    trackActivity("photo_skipped", activity.id);
    navigate(ActivityPaths.myCreations, { replace: true });
  };

  return (
    <ActivitiesScreen title={resolveL(activity.title, lang)}>
      {/* Hidden pickers: `capture` opens the camera on phones; desktop browsers fall back to a file chooser. */}
      <input ref={cameraInput} className="ka-hidden-input" type="file" accept="image/*" capture="environment" tabIndex={-1} aria-hidden onChange={onFile} />
      <input ref={galleryInput} className="ka-hidden-input" type="file" accept="image/*" tabIndex={-1} aria-hidden onChange={onFile} />
      <div className="ka-stack ka-center">
        {stage.kind === "Saving" ? (
          <>
            <div style={{ height: 40 }} />
            <PulsingEmoji emoji="📸" />
            <Headline text={S.savingPhoto()} />
          </>
        ) : stage.kind === "TryAgain" ? (
          <>
            <div style={{ height: 24 }} />
            <BigEmoji emoji="📸" />
            <Headline text={S.betterLook()} />
            <Body text={stage.storageFull ? S.storageFull() : S.betterLookHint()} />
            <BigButton text={S.tryAgain()} onClick={() => setStage({ kind: "Choose" })} />
            <SoftButton text={S.skip()} onClick={skip} style={{ width: "100%" }} />
          </>
        ) : (
          <>
            <ActivityArt activity={activity} emojiSize={64} style={{ width: 120, height: 120, borderRadius: 28 }} />
            <Headline text={S.wantToShow()} />
            <InfoCard style={{ width: "100%", textAlign: "left" }}>
              <TipRow emoji="🪑" text={S.tipTable()} />
              <TipRow emoji="🖼" text={S.tipFrame()} />
              <TipRow emoji="☀️" text={S.tipBright()} />
            </InfoCard>
            <BigButton text={S.takePhoto()} onClick={() => cameraInput.current?.click()} />
            <SoftButton text={S.choosePhoto()} onClick={() => galleryInput.current?.click()} style={{ width: "100%" }} />
            <SoftButton text={S.skip()} onClick={skip} style={{ width: "100%" }} />
          </>
        )}
      </div>
      {stage.kind === "AskParent" ? (
        <ParentGateDialog
          message={S.parentGateUploadInfo()}
          onApproved={goNoticing}
          onDeclined={() => {
            skipNoticing(creation.id);
            goNoticing();
          }}
        />
      ) : null}
    </ActivitiesScreen>
  );
}

function TipRow({ emoji, text }: { emoji: string; text: string }) {
  return (
    <div className="ka-row-line">
      <span aria-hidden style={{ fontSize: 24 }}>
        {emoji}
      </span>
      <span className="ka-text" style={{ fontSize: 16, fontWeight: 600 }}>
        {text}
      </span>
    </div>
  );
}

// ---------- Noticing ----------

/**
 * After a photo: "Looking at your creation…", then what the app noticed (visible details only), an authored bonus
 * idea and — when Maker Tips is on — one authored technique tip. Never a score.
 */
export function ActivityNoticingScreen() {
  const { creationId } = useParams();
  const save = useActivitiesSave();
  const creation = creationId ? ActivitiesSaves.creation(save, creationId) : null;
  const activity = creation ? findActivity(creation.activityId) : null;
  if (!creation || !activity) return <Navigate to={ActivityPaths.myCreations} replace />;
  return <ActivityNoticing key={creation.id} creation={creation} activity={activity} makerTipsEnabled={save.settings.makerTipsEnabled} />;
}

const OBSERVATION_MARKS = ["🟢", "🟠"];

function ActivityNoticing({ creation, activity, makerTipsEnabled }: { creation: Creation; activity: CraftActivity; makerTipsEnabled: boolean }) {
  const navigate = useNavigate();
  const lang = useLanguage();
  const reducedMotion = useReducedMotion();
  const [showBadge, setShowBadge] = useState(false);
  const started = useRef(false);

  const waiting = creation.photoUri != null && creation.aiStatus === "NotRequested";

  // Runs once per photo: only when a photo is waiting and noticing is allowed (NotRequested after savePhoto).
  useEffect(() => {
    if (!waiting || started.current) return;
    started.current = true;
    notice(creation.id).then(
      (outcome) => trackActivity(outcome.kind === "CouldNotLook" ? "ai_feedback_failed" : "ai_feedback_completed", activity.id),
      (err: unknown) => {
        trackActivity("ai_feedback_failed", activity.id);
        logger.warn(TAG, "unexpected noticing error", { activityId: activity.id, err: String(err) });
      },
    );
  }, [waiting, creation.id, activity.id]);

  useEffect(() => () => narrator.stop(), []);

  const outcome: NoticingOutcome = waiting ? { kind: "Looking" } : noticingOutcomeFrom(creation);
  const title = resolveL(activity.title, lang);
  const bonus = creation.bonusIdeaShown != null ? (activity.bonusIdeas[creation.bonusIdeaShown] ?? null) : null;
  const tip = creation.makerTipShown != null && makerTipsEnabled ? (activity.makerTips[creation.makerTipShown] ?? null) : null;

  const toMyCreations = () => navigate(ActivityPaths.myCreations, { replace: true });
  const toHome = () => navigate(ActivityPaths.home);
  const takeAnother = () => navigate(ActivityPaths.photo(activity.id, creation.id), { replace: true });
  const celebrate = outcome.kind === "Noticed" || outcome.kind === "SavedWithoutLooking";

  const card = (lines: string[]) => {
    const heading = S.youMadeA(title);
    return (
      <>
        <NoticingCard
          creation={creation}
          activity={activity}
          heading={heading}
          lines={lines}
          bonus={bonus}
          tip={tip}
          onReadAloud={() => narrator.speak(spokenText(readAloudText(heading, lines, bonus, tip)), lang)}
        />
        <div className="ka-btnrow">
          <SoftButton text={S.myBadge()} onClick={() => setShowBadge(true)} />
          <SoftButton text={S.myCreationsCta()} onClick={toMyCreations} />
        </div>
        <BigButton text={S.makeAnother()} onClick={toHome} />
      </>
    );
  };

  let content;
  switch (outcome.kind) {
    case "Looking":
      content = (
        <>
          <div style={{ height: 40 }} />
          <PulsingEmoji emoji="🔍" />
          <Headline text={S.lookingAtCreation()} />
        </>
      );
      break;
    case "Noticed": {
      const lines = outcome.observations.map((o) => S.iCanSee(o.feature));
      content = card(lines.length > 0 ? lines : [S.whatACreation()]);
      break;
    }
    case "SavedWithoutLooking":
      content = card([S.creationSavedParty()]);
      break;
    case "LooksUnrelated":
      content = (
        <>
          <BigEmoji emoji="🎨" />
          <Headline text={S.looksCreative()} />
          <Body text={S.lookingFor(title)} />
          <Body text={S.canYouShow(title)} />
          <BigButton text={S.takeAnotherPhoto()} onClick={takeAnother} />
          <SoftButton text={S.skip()} onClick={toMyCreations} style={{ width: "100%" }} />
        </>
      );
      break;
    case "ThanksForSharing":
      content = (
        <>
          <BigEmoji emoji="💛" />
          <Headline text={S.thanksForSharing()} />
          <Body text={S.creationSaved()} />
          <BigButton text={S.myCreationsCta()} onClick={toMyCreations} />
          <SoftButton text={S.makeAnother()} onClick={toHome} style={{ width: "100%" }} />
        </>
      );
      break;
    case "CouldNotLook":
      content = (
        <>
          <BigEmoji emoji="☁️" />
          <Headline text={S.oopsCouldNotLook()} />
          <Body text={S.stillSaved()} />
          <BigButton text={S.goToMyCreations()} onClick={toMyCreations} />
          <SoftButton text={S.tryLater()} onClick={toHome} style={{ width: "100%" }} />
        </>
      );
      break;
  }

  return (
    <>
      <ActivitiesScreen title="" closeIcon onBack={toMyCreations}>
        <div className="ka-stack ka-center">{content}</div>
      </ActivitiesScreen>
      {celebrate ? <ConfettiBurst reducedMotion={reducedMotion} /> : null}
      {showBadge ? <BadgeDialog activity={activity} onDismiss={() => setShowBadge(false)} /> : null}
    </>
  );
}

function NoticingCard({ creation, activity, heading, lines, bonus, tip, onReadAloud }: { creation: Creation; activity: CraftActivity; heading: string; lines: string[]; bonus: LText | null; tip: LText | null; onReadAloud: () => void }) {
  const title = resolveL(activity.title);
  const single = lines.length === 1 && creation.observations.length === 0;
  return (
    <InfoCard style={{ width: "100%", textAlign: "left" }}>
      <div style={{ borderRadius: 20, overflow: "hidden" }}>
        {creation.photoUri ? (
          <CreationPhoto photoRef={creation.photoUri} alt={S.photoOf(title)} style={{ aspectRatio: "4 / 3" }} />
        ) : (
          <ActivityArt activity={activity} hero emojiSize={80} style={{ height: 150 }} />
        )}
      </div>
      <h3 className="ka-text" style={{ fontSize: 20, fontWeight: 900, margin: "8px 0 4px" }}>
        {activity.icon} {heading}
      </h3>
      {lines.map((line, i) => (
        <div key={line} className="ka-row-line">
          <span aria-hidden style={{ fontSize: 20 }}>
            {single ? "✨" : OBSERVATION_MARKS[i % OBSERVATION_MARKS.length]}
          </span>
          <span className="ka-text" style={{ fontSize: 17, fontWeight: 700 }}>
            {line}
          </span>
        </div>
      ))}
      <BonusAndTip bonus={bonus} tip={tip} />
      <div className="ka-row-line" style={{ marginTop: 4 }}>
        <SoftButton text={S.readAloud()} onClick={onReadAloud} style={{ flex: 1 }} />
        <span aria-hidden style={{ color: "var(--k-link)" }}>
          <Icons.Volume size={28} />
        </span>
      </div>
    </InfoCard>
  );
}

/** Bonus idea + maker tip block (also used on the creation details screen). */
export function BonusAndTip({ bonus, tip }: { bonus: LText | null; tip: LText | null }) {
  return (
    <>
      {bonus ? (
        <div style={{ marginTop: 4 }}>
          <div style={{ fontSize: 14, fontWeight: 700, color: "var(--k-link)" }}>{S.bonusIdea()}</div>
          <div className="ka-text" style={{ fontSize: 17, fontWeight: 800 }}>
            {resolveL(bonus)}!
          </div>
        </div>
      ) : null}
      {tip ? (
        <div style={{ marginTop: 4 }}>
          <div style={{ fontSize: 14, fontWeight: 700, color: "var(--k-link)" }}>{S.makerTip()}</div>
          <div className="ka-text" style={{ fontSize: 16 }}>
            {resolveL(tip)}
          </div>
        </div>
      ) : null}
    </>
  );
}
