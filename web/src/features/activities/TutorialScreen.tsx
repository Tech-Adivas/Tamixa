/**
 * The step-by-step player (mobile `ActivityTutorialScreen.kt`). The child sets the pace: the animation loops, can be
 * replayed, paused and heard again, and only "I Did It!" moves on. Every step change is saved, so leaving and coming
 * back resumes on the same step.
 */
import { useEffect, useRef, useState } from "react";
import { Navigate, useNavigate, useParams } from "react-router-dom";
import { useLanguage } from "../../kid/i18n";
import { ProgressBar } from "../../kid/ui";
import { Icons } from "../../kid/icons";
import { useReducedMotion } from "../../kid/useReducedMotion";
import { ActivityMediaRegistry, findActivity } from "./catalog";
import { CraftSceneView } from "./CraftSceneView";
import { resolveL, type CraftActivity } from "./model";
import { narrator, trackActivity } from "./narrator";
import { ActivityPaths } from "./paths";
import { ActivitiesSaves, activitiesStore, newCreationId, updateSave } from "./store";
import { ActivitiesStrings as S } from "./strings";
import { Tutorial, type TutorialState } from "./tutorialState";
import { ActivitiesScreen, BigButton } from "./ui";

export default function ActivityTutorialScreen() {
  const activity = findActivity(useParams().activityId);
  if (!activity) return <Navigate to={ActivityPaths.home} replace />;
  return <ActivityTutorial key={activity.id} activity={activity} />;
}

function ActivityTutorial({ activity }: { activity: CraftActivity }) {
  const navigate = useNavigate();
  const lang = useLanguage();
  const reducedMotion = useReducedMotion();
  const [state, setState] = useState<TutorialState | null>(null);
  const [celebrating, setCelebrating] = useState(false);
  const [busy, setBusy] = useState(false);
  const [bounce, setBounce] = useState(0);
  /** Direction of the last step change, for the slide-in animation. */
  const [direction, setDirection] = useState<1 | -1>(1);
  const latest = useRef<TutorialState | null>(null);
  latest.current = state;
  const timer = useRef<ReturnType<typeof setTimeout> | undefined>(undefined);

  // Open (or resume) the run.
  useEffect(() => {
    const previouslyMade = activitiesStore().get().creations.length > 0;
    const save = updateSave((s) => ActivitiesSaves.startOrResume(s, activity.id, Date.now()));
    const progress = save.progress[activity.id];
    const step = progress?.currentStep ?? 0;
    if (progress && progress.currentStep === 0 && progress.startedAt === progress.lastOpenedAt) {
      trackActivity(previouslyMade ? "next_activity_started" : "activity_started", activity.id);
    }
    setState(Tutorial.resume(activity.steps.length, step));
  }, [activity]);

  // Abandonment step for the funnel: reported once if the child leaves before finishing.
  useEffect(
    () => () => {
      clearTimeout(timer.current);
      narrator.stop();
      const s = latest.current;
      if (s && !s.finished) trackActivity("tutorial_left", activity.id, Tutorial.stepNumber(s));
    },
    [activity.id],
  );

  const currentStep = state?.currentStep;
  const step = currentStep != null ? activity.steps[currentStep] : null;

  // Speak each step once when it opens (and on "Hear Again"); never on a loop.
  useEffect(() => {
    if (step) narrator.speak(step.voiceLine, lang);
  }, [step, lang]);

  const title = resolveL(activity.title, lang);
  const close = () => navigate(-1);

  if (!state || !step) {
    return (
      <ActivitiesScreen title={`${activity.icon} ${title}`} onBack={close} closeIcon>
        <span />
      </ActivitiesScreen>
    );
  }

  const s = state;
  const video = ActivityMediaRegistry.videoPath(step.clip);

  const goPrevious = () => {
    const next = Tutorial.previous(s);
    setDirection(-1);
    setState(next);
    updateSave((save) => ActivitiesSaves.setStep(save, activity.id, next.currentStep, Date.now()));
  };

  const onIDidIt = () => {
    if (busy) return;
    setBusy(true);
    setCelebrating(true);
    if (!reducedMotion) setBounce((b) => b + 1);
    timer.current = setTimeout(
      () => {
        setCelebrating(false);
        trackActivity("tutorial_step_completed", activity.id, Tutorial.stepNumber(s));
        const next = Tutorial.iDidIt(s);
        if (next.finished) {
          narrator.stop();
          latest.current = next;
          setState(next);
          const result = ActivitiesSaves.complete(activitiesStore().get(), activity.id, Date.now(), newCreationId());
          updateSave(() => result.save);
          const creationId = result.creation?.id ?? null;
          trackActivity("activity_completed", activity.id);
          trackActivity("creation_saved", activity.id);
          setBusy(false);
          // The tutorial leaves the history: Back from "You made it!" does not return to the last step.
          if (creationId) navigate(ActivityPaths.complete(activity.id, creationId), { replace: true });
        } else {
          setDirection(1);
          setState(next);
          updateSave((save) => ActivitiesSaves.setStep(save, activity.id, next.currentStep, Date.now()));
          setBusy(false);
        }
      },
      reducedMotion ? 150 : 550,
    );
  };

  return (
    <ActivitiesScreen title={`${activity.icon} ${title}`} onBack={close} closeIcon>
      <div className="ka-stack">
        <p className="ka-onbg" style={{ margin: 0, fontSize: 18, fontWeight: 800 }} aria-live="polite">
          {S.stepOf(Tutorial.stepNumber(s), s.stepCount)}
        </p>
        <ProgressBar value={Tutorial.progress(s)} label={S.stepOf(Tutorial.stepNumber(s), s.stepCount)} />

        <div key={s.currentStep} className={reducedMotion ? "ka-stack" : `ka-stack ka-step-anim ${direction < 0 ? "ka-step-anim--back" : ""}`}>
          <div className="k-card ka-scene" role="img" aria-label={S.tutorialAnimation(s.currentStep + 1)}>
            {video ? (
              // Bundled clip: loops muted; "Show Me Again" restarts it.
              <video key={s.replayToken} src={video} autoPlay loop muted playsInline style={{ width: "100%", height: "100%", objectFit: "cover", borderRadius: 18 }} aria-hidden />
            ) : (
              <CraftSceneView scene={step.scene} replayToken={s.replayToken} paused={s.paused} durationMs={step.optionalDurationMs} reducedMotion={reducedMotion} />
            )}
            {!video && !reducedMotion ? (
              <button type="button" className="ka-scene-pause" aria-label={s.paused ? S.play() : S.pause()} title={s.paused ? S.play() : S.pause()} onClick={() => setState(Tutorial.togglePause(s))}>
                {s.paused ? <Icons.Play size={26} /> : <Icons.Pause size={26} />}
              </button>
            ) : null}
          </div>
          <h2 className="ka-instruction">{resolveL(step.textInstruction, lang)}</h2>
        </div>

        <div className="ka-controls">
          <button type="button" className="k-card ka-control" disabled={Tutorial.isFirst(s)} onClick={goPrevious}>
            <Icons.Back />
            {S.previous()}
          </button>
          <button type="button" className="k-card ka-control" onClick={() => setState(Tutorial.replay(s))}>
            <Icons.Refresh />
            {S.showMeAgain()}
          </button>
          <button type="button" className="k-card ka-control" onClick={() => narrator.speak(step.voiceLine, lang)}>
            <Icons.Volume />
            {S.hearAgain()}
          </button>
        </div>

        <div className="ka-didit">
          <BigButton key={bounce} className={bounce > 0 ? "ka-bounce" : ""} text={`${S.iDidIt()} ✓`} onClick={onIDidIt} disabled={busy} />
          {celebrating ? (
            <span className="ka-check" aria-hidden>
              <Icons.Check />
            </span>
          ) : null}
        </div>
      </div>
    </ActivitiesScreen>
  );
}
