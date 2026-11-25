/**
 * First-run welcome — web counterpart of mobile `LanguageSelectionScreen` + the five onboarding screens
 * (hook, demo, interactive preview, voice invitation, avatar invitation). Every step can be skipped.
 */
import { useState, type ReactNode } from "react";
import { useNavigate } from "react-router-dom";
import { LANGUAGE_NAMES, SUPPORTED_LANGUAGES, setLanguage, useLanguage } from "../../kid/i18n";
import { KidPaths } from "../../kid/paths";
import { PrimaryButton } from "../../kid/ui";
import { w } from "./strings";
import { welcomeDone } from "./state";
import "./welcome.css";

type Step = { art: string; headline: () => string; extra?: () => ReactNode };

const STEPS: Step[] = [
  {
    art: "/app/img/onboarding_hook_hero.png",
    headline: () => w("onboardingHookHeadline"),
    extra: () => <span className="wl-pill">🛡️ {w("onboardingHookPillLearnSafety")}</span>,
  },
  { art: "/app/img/onboarding_demo_hero.png", headline: () => w("onboardingDemoHeadline") },
  {
    art: "/app/img/onboarding_home_hero.png",
    headline: () => w("onboardingInteractiveHeadline"),
    extra: () => (
      <div className="wl-choice" aria-label={w("onboardingInteractiveCardTeaser")}>
        <p>{w("onboardingInteractiveCardTeaser")}</p>
        <span>🌳 {w("onboardingInteractiveChoiceA")}</span>
        <span>🏡 {w("onboardingInteractiveChoiceB")}</span>
      </div>
    ),
  },
  { art: "/app/img/onboarding_voice_hero.png", headline: () => w("onboardingVoiceHeadline"), extra: () => <span className="wl-pill">🎙️ {w("onboardingVoiceCardLabel")}</span> },
  { art: "/app/img/onboarding_avatar_hero.png", headline: () => w("onboardingAvatarHeadline"), extra: () => <span className="wl-pill">✨ {w("onboardingAvatarCardLabel")}</span> },
];

export default function WelcomeScreen() {
  const lang = useLanguage();
  const navigate = useNavigate();
  // -1 = choose a language, then 0..4 = the tour.
  const [step, setStep] = useState(-1);

  const finish = (to: string = KidPaths.home) => {
    welcomeDone.set(true);
    navigate(to, { replace: true });
  };

  if (step === -1) {
    return (
      <div className="wl">
        <div className="wl-card">
          <img className="wl-logo" src="/tamixa-app-icon.png" alt="" width={72} height={72} />
          <h1 className="wl-title">🌐 {LANGUAGE_NAMES[lang]}</h1>
          <p className="wl-sub">{w("languageSelectionSubtitle")}</p>
          <div className="wl-langs" role="radiogroup" aria-label="Language">
            {SUPPORTED_LANGUAGES.map((l) => (
              <button key={l} type="button" role="radio" aria-checked={l === lang} className={`wl-lang${l === lang ? " is-selected" : ""}`} lang={l} onClick={() => setLanguage(l)}>
                {LANGUAGE_NAMES[l]}
              </button>
            ))}
          </div>
          <PrimaryButton block onClick={() => setStep(0)}>
            {w("continueLabel")}
          </PrimaryButton>
        </div>
      </div>
    );
  }

  const s = STEPS[step];
  const last = step === STEPS.length - 1;
  return (
    <div className="wl">
      <div className="wl-card">
        <button type="button" className="wl-skip" onClick={() => finish()}>
          {w("skip")}
        </button>
        <img className="wl-art" src={s.art} alt="" />
        <h1 className="wl-title">{s.headline()}</h1>
        {s.extra?.()}
        <div className="wl-dots" aria-hidden>
          {STEPS.map((_, i) => (
            <span key={i} className={i === step ? "is-on" : undefined} />
          ))}
        </div>
        <p className="wl-sr" aria-live="polite">{`${step + 1} / ${STEPS.length}`}</p>
        {step === 3 && (
          <PrimaryButton variant="secondary" block onClick={() => finish(KidPaths.parent.voice)}>
            🎙️ {w("onboardingAddMyVoice")}
          </PrimaryButton>
        )}
        <PrimaryButton block onClick={() => (last ? finish() : setStep(step + 1))}>
          {last ? w("startStoryMagic") : w("continueLabel")}
        </PrimaryButton>
      </div>
    </div>
  );
}
