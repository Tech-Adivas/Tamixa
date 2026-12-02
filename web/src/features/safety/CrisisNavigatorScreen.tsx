/** Step-by-step emergency guide — port of mobile `CrisisNavigatorScreen.kt`: pick a situation, read or hear the steps. */
import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { useLanguage } from "../../kid/i18n";
import { Chip, Page, PrimaryButton, ScreenHeader } from "../../kid/ui";
import { EXPERTS } from "./content";
import { HelplineCard } from "./HelplineCard";
import { SafetyPaths } from "./paths";
import { t } from "./strings";
import "./safety.css";

type Workflow = "money" | "police" | "medical";

const SCRIPT = {
  money: ["crisisNavigatorWorkflowMoney", "crisisNavigatorScriptMoneyTitle", "crisisNavigatorScriptMoneyBody"],
  police: ["crisisNavigatorWorkflowPolice", "crisisNavigatorScriptPoliceTitle", "crisisNavigatorScriptPoliceBody"],
  medical: ["crisisNavigatorWorkflowMedical", "crisisNavigatorScriptMedicalTitle", "crisisNavigatorScriptMedicalBody"],
} as const;

const SPEECH_LANG: Record<string, string> = { en: "en-IN", ta: "ta-IN", hi: "hi-IN", te: "te-IN", kn: "kn-IN", ml: "ml-IN" };
const canSpeak = () => typeof window !== "undefined" && "speechSynthesis" in window && typeof SpeechSynthesisUtterance !== "undefined";
const stopSpeech = () => {
  if (canSpeak()) window.speechSynthesis.cancel();
};

export default function CrisisNavigatorScreen() {
  const lang = useLanguage();
  const navigate = useNavigate();
  const [flow, setFlow] = useState<Workflow>("money");
  const [speaking, setSpeaking] = useState(false);
  const [, title, body] = SCRIPT[flow];

  useEffect(() => stopSpeech, []);

  const stop = () => {
    stopSpeech();
    setSpeaking(false);
  };

  const listen = () => {
    if (!canSpeak()) return;
    window.speechSynthesis.cancel();
    const u = new SpeechSynthesisUtterance(`${t(title)}. ${t(body)}`);
    u.lang = SPEECH_LANG[lang] ?? "en-IN";
    u.onend = () => setSpeaking(false);
    u.onerror = () => setSpeaking(false);
    setSpeaking(true);
    window.speechSynthesis.speak(u);
  };

  return (
    <Page className="sf-page">
      <ScreenHeader title={`🧭 ${t("crisisNavigatorTitle")}`} />
      <p className="sf-intro">{t("crisisNavigatorIntro")}</p>

      <h2 className="sf-section-title">{t("crisisNavigatorChoosePrompt")}</h2>
      <div className="sf-choices" role="group" aria-label={t("crisisNavigatorChoosePrompt")}>
        {(Object.keys(SCRIPT) as Workflow[]).map((w) => (
          <Chip
            key={w}
            selected={flow === w}
            onClick={() => {
              stop();
              setFlow(w);
            }}
          >
            {t(SCRIPT[w][0])}
          </Chip>
        ))}
      </div>

      <section className="k-card sf-steps" aria-labelledby="sf-flow-title" aria-live="polite">
        <h2 id="sf-flow-title">{t(title)}</h2>
        <ol>
          {t(body)
            .split("\n")
            .map((s) => (
              <li key={s}>{s.replace(/^\d+\)\s*/, "")}</li>
            ))}
        </ol>
        {canSpeak() && (
          <PrimaryButton small variant="secondary" onClick={speaking ? stop : listen}>
            {speaking ? `⏹ ${t("crisisNavigatorStopSpeaking")}` : `🔊 ${t("crisisNavigatorListenAloud")}`}
          </PrimaryButton>
        )}
      </section>

      <section className="sf-section" aria-labelledby="sf-experts">
        <h2 id="sf-experts" className="sf-section-title">
          {t("crisisNavigatorExpertsTitle")}
        </h2>
        <p className="sf-line-sub">{t("crisisNavigatorExpertsIntro")}</p>
        <ul className="sf-lines">
          {EXPERTS[lang].map((l) => (
            <HelplineCard key={l.title} line={l} />
          ))}
        </ul>
      </section>

      <PrimaryButton block onClick={() => navigate(SafetyPaths.help)}>
        📇 {t("crisisNavigatorOpenHelplines")}
      </PrimaryButton>
      <p className="sf-disclaimer">{t("crisisHelpDisclaimer")}</p>
    </Page>
  );
}
