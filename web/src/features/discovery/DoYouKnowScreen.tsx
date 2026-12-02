/**
 * One discovery, unfolding stage by stage for the child's age — port of mobile `DoYouKnowScreen.kt`:
 *  4–6:  tell (reveal) → find / choose → feedback → explain → go further
 *  7–10: teaser → what do you think? (picture choices) → reveal → why → go further
 * Opening it saves it to My Discoveries and (first time) schedules the day-2 and day-7 Remember? reviews.
 */
import { useEffect, useMemo, useRef, useState, type ReactNode } from "react";
import { useNavigate, useParams } from "react-router-dom";
import { Common, getLanguage } from "../../kid/i18n";
import { KidPaths } from "../../kid/paths";
import { useStore } from "../../kid/storage";
import { EmptyState, Modal, Page, PrimaryButton } from "../../kid/ui";
import { Icons } from "../../kid/icons";
import { useReducedMotion } from "../../kid/useReducedMotion";
import { resolve, version, type Text } from "./model";
import type { DiscoveryProfile } from "./repository";
import { discoveryStages, exploreLinkFromKey, type DiscoveryStage } from "./rules";
import { explorePath } from "./links";
import { discoveryRepository, discoveryStore, narrate, narrationSupported, stopNarration } from "./services";
import { findRelatedActivity } from "./relatedActivities";
import { DiscoveryReveal } from "./DiscoveryReveal";
import { PictureChoices } from "./PictureChoices";
import { S } from "./strings";
import "./discovery.css";

function mergedWith(a: Text, b: Text | null | undefined): Text {
  if (!b) return a;
  const out: Text = {};
  for (const k of new Set([...Object.keys(a), ...Object.keys(b)])) out[k] = `${resolve(a, k)} ${resolve(b, k)}`;
  return out;
}

/** Back within the app when there is history, else Home (deep links). */
function useGoBack() {
  const navigate = useNavigate();
  return () => {
    const idx = (window.history.state as { idx?: number } | null)?.idx ?? 0;
    if (idx > 0) navigate(-1);
    else navigate(KidPaths.home, { replace: true });
  };
}

function Confetti() {
  const colors = ["#F59E0B", "#8B5CF6", "#10B981", "#3B82F6", "#EC4899"];
  return (
    <div className="dyk-confetti" aria-hidden>
      {Array.from({ length: 24 }, (_, i) => (
        <span key={i} style={{ left: `${(i * 37) % 100}%`, background: colors[i % colors.length], animationDelay: `${(i % 6) * 70}ms` }} />
      ))}
    </div>
  );
}

export default function DoYouKnowScreen() {
  const { id = "" } = useParams();
  const goBack = useGoBack();
  const navigate = useNavigate();
  const save = useStore(discoveryStore);
  const discovery = save.cachedContent[id] ?? null;
  const reduced = useReducedMotion();
  const [profile, setProfile] = useState<DiscoveryProfile | null>(null);

  useEffect(() => {
    if (!discovery) return;
    let active = true;
    void discoveryRepository.profile().then((p) => {
      if (!active) return;
      setProfile(p);
      discoveryRepository.markViewed(p.id, id);
    });
    return () => {
      active = false;
    };
    // Mark once per opened discovery, not on every content refresh.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [id, discovery != null]);

  useEffect(() => () => stopNarration(), []);

  if (!discovery) {
    return (
      <Page>
        <Header title={`✨ ${S.doYouKnow()}`} onClose={goBack} />
        <EmptyState emoji="🔍" text={S.notFound()} action={<PrimaryButton onClick={() => navigate(KidPaths.home)}>{Common.home()}</PrimaryButton>} />
      </Page>
    );
  }
  if (!profile) {
    return (
      <Page>
        <Header title={`✨ ${S.doYouKnow()}`} onClose={goBack} />
        <p className="k-on-bg-soft" role="status">
          {Common.loading()}
        </p>
      </Page>
    );
  }
  return <DiscoveryFlowView key={discovery.id} discoveryId={discovery.id} profile={profile} reduced={reduced} onBack={goBack} />;
}

function Header({ title, onClose, trailing }: { title: string; onClose: () => void; trailing?: ReactNode }) {
  return (
    <header className="k-header k-header--banner">
      <button type="button" className="k-iconbtn" aria-label={Common.close()} onClick={onClose}>
        <Icons.Close />
      </button>
      <div style={{ flex: 1, minWidth: 0 }}>
        <h1 style={{ overflowWrap: "anywhere" }}>{title}</h1>
      </div>
      {trailing}
    </header>
  );
}

function DiscoveryFlowView({ discoveryId, profile, reduced, onBack }: { discoveryId: string; profile: DiscoveryProfile; reduced: boolean; onBack: () => void }) {
  const navigate = useNavigate();
  const discovery = useStore(discoveryStore).cachedContent[discoveryId]!;
  const lang = getLanguage();
  const age = profile.ageGroup;
  const v = version(discovery, age);
  const question = v.question ?? null;
  const stages = useMemo(() => discoveryStages(age, discovery.interactionType, question != null), [age, discovery.interactionType, question]);
  const [reached, setReached] = useState(0);
  const [picked, setPicked] = useState<number | null>(null);
  const [askAdult, setAskAdult] = useState(false);
  const current = stages[reached];
  const at = (stage: DiscoveryStage) => {
    const i = stages.indexOf(stage);
    return i >= 0 && i <= reached;
  };
  const advance = () => {
    const next = Math.min(reached + 1, stages.length - 1);
    if (next !== reached && stages[next] === "goFurther") discoveryRepository.track("daily_discovery_completed", discovery.id);
    setReached(next);
  };
  const revealed = at("tell") || at("reveal");

  // Voice first: the youngest hear the discovery as soon as it is shown.
  useEffect(() => {
    if (age === "age4to6" && current === "tell") narrate(v.short, lang);
  }, [age, current, v.short, lang]);

  const pickTimer = useRef<ReturnType<typeof setTimeout> | undefined>(undefined);
  useEffect(() => () => clearTimeout(pickTimer.current), []);

  const narration: Text =
    current === "teaser" ? mergedWith(v.teaser, question?.prompt) : current === "choose" ? (question?.prompt ?? v.short) : current === "tell" || current === "reveal" ? v.short : v.voice;

  const explore = exploreLinkFromKey(discovery.relatedExploreId);
  const activity = findRelatedActivity(discovery.relatedActivityId);
  const goActivity = () => {
    if (!activity) return;
    discoveryRepository.track("related_activity_tapped", discovery.id);
    navigate(KidPaths.activityDetails(activity.id));
  };
  const titleText = revealed ? resolve(discovery.title, lang) : S.doYouKnow();

  return (
    <Page className="dyk-screen">
      <Header
        title={`✨ ${S.doYouKnow()}`}
        onClose={onBack}
        trailing={
          narrationSupported() ? (
            <PrimaryButton onClick={() => narrate(narration, lang)}>
              <Icons.Volume size={20} />
              <span>{S.tellMe()}</span>
            </PrimaryButton>
          ) : null
        }
      />
      <div className="dyk-stack">
        <div className="k-card dyk-hero">
          <DiscoveryReveal
            illustration={discovery.illustration}
            template={discovery.animationTemplate}
            revealed={revealed}
            reducedMotion={reduced}
            description={S.illustrationOf(titleText)}
            subjectSize={150}
          />
        </div>

        {at("teaser") ? (
          <>
            <h2 className="dyk-big" aria-live="polite">
              {resolve(v.teaser, lang)}
            </h2>
            {current === "teaser" ? (
              <PrimaryButton block onClick={advance}>
                {stages.includes("choose") ? S.whatDoYouThink() : S.revealIt()}
              </PrimaryButton>
            ) : null}
          </>
        ) : null}

        {at("tell") ? (
          <>
            <h2 className="dyk-big" aria-live="polite">
              {discovery.illustration.emoji} {resolve(v.short, lang)}
            </h2>
            {current === "tell" ? (
              <PrimaryButton block onClick={advance}>
                {S.next()}
              </PrimaryButton>
            ) : null}
          </>
        ) : null}

        {at("choose") && question ? (
          <div className="dyk-unfold" style={{ display: "flex", flexDirection: "column", gap: 12 }}>
            <p className="dyk-prompt">{resolve(question.prompt, lang)}</p>
            <PictureChoices
              prompt={question}
              picked={picked}
              onPick={(i) => {
                if (picked != null) return;
                setPicked(i);
                if (reduced) advance();
                else pickTimer.current = setTimeout(advance, 900);
              }}
            />
            <div aria-live="polite">
              {picked != null ? (
                <p className="dyk-feedback-line dyk-feedback">
                  {(() => {
                    const answer = resolve(question.choices[question.correctIndex]?.label, lang);
                    const right = picked === question.correctIndex;
                    const text = age === "age4to6" ? (right ? S.youFoundIt() : S.lookHere(answer)) : right ? S.yesItIs(answer) : S.goodGuess(answer);
                    return `${right ? "✨" : "👉"} ${text}`;
                  })()}
                </p>
              ) : null}
            </div>
          </div>
        ) : null}

        {at("reveal") ? (
          <>
            <h2 className="dyk-big dyk-unfold" aria-live="polite">
              {resolve(v.short, lang)}
            </h2>
            {current === "reveal" ? (
              <PrimaryButton block onClick={advance}>
                {S.whyTitle()}
              </PrimaryButton>
            ) : null}
          </>
        ) : null}

        {at("explain") ? (
          <section className="k-card dyk-info dyk-unfold">
            <h2>💡 {S.whyTitle()}</h2>
            <p>{resolve(v.detail, lang)}</p>
            {discovery.claimType === "scientistsThink" ? <p className="dyk-note">🔬 {S.scientistsThink()}</p> : null}
            {discovery.claimType === "countOrRecord" && discovery.asOf ? <p className="dyk-note">📅 {S.asOf(discovery.asOf)}</p> : null}
            {current === "explain" ? (
              <PrimaryButton block onClick={advance}>
                {S.next()}
              </PrimaryButton>
            ) : null}
          </section>
        ) : null}

        {at("goFurther") ? (
          <div className="dyk-unfold" style={{ display: "flex", flexDirection: "column", gap: 12 }}>
            {explore ? (
              <PrimaryButton
                block
                onClick={() => {
                  discoveryRepository.track("explore_more_tapped", discovery.id);
                  navigate(explorePath(explore));
                }}
              >
                🧭 {S.exploreMore()}
              </PrimaryButton>
            ) : null}
            {activity ? (
              <PrimaryButton block variant="secondary" onClick={() => (activity.adultHelp === "required" ? setAskAdult(true) : goActivity())}>
                🎨 {S.tryIt()}: {activity.icon} {resolve(activity.title, lang)}
              </PrimaryButton>
            ) : null}
            <p className="dyk-saved">
              <span aria-hidden style={{ fontSize: 20 }}>
                📚
              </span>
              {S.savedToDiscoveries()}
            </p>
            <PrimaryButton block variant="secondary" onClick={onBack}>
              {S.done()}
            </PrimaryButton>
          </div>
        ) : null}
      </div>

      {at("explain") && question && picked === question.correctIndex && !reduced ? <Confetti /> : null}

      <Modal open={askAdult} onClose={() => setAskAdult(false)} label={S.adultHelpNeeded()}>
        <div style={{ display: "flex", flexDirection: "column", alignItems: "center", gap: 12, textAlign: "center", color: "var(--k-text)" }}>
          <div style={{ fontSize: 40 }} aria-hidden>
            🧑‍🤝‍🧑
          </div>
          <h2 style={{ margin: 0, fontSize: 20, fontWeight: 800 }}>{S.adultHelpNeeded()}</h2>
          <p style={{ margin: 0, color: "var(--k-text-soft)" }}>{S.askGrownUpFirst()}</p>
          <PrimaryButton
            block
            onClick={() => {
              setAskAdult(false);
              goActivity();
            }}
          >
            {S.letsGo()}
          </PrimaryButton>
          <PrimaryButton block variant="secondary" onClick={() => setAskAdult(false)}>
            {S.notNow()}
          </PrimaryButton>
        </div>
      </Modal>
    </Page>
  );
}
