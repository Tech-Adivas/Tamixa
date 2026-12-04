/** Crisis help & safety — port of mobile `CrisisHelpScreen.kt`: verified helplines, the first-hour fraud checklist and an on-device notebook. */
import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { useLanguage } from "../../kid/i18n";
import { useStore } from "../../kid/storage";
import { Page, PrimaryButton, ScreenHeader } from "../../kid/ui";
import { DIRECTORY } from "./content";
import { HelplineCard } from "./HelplineCard";
import { notebookStore } from "./notebook";
import { SafetyPaths } from "./paths";
import { t } from "./strings";
import "./safety.css";

export default function CrisisHelpScreen() {
  const lang = useLanguage();
  const navigate = useNavigate();
  const saved = useStore(notebookStore);
  const [draft, setDraft] = useState(saved);
  const [justSaved, setJustSaved] = useState(false);

  return (
    <Page className="sf-page">
      <ScreenHeader title={`🛟 ${t("crisisHelpTitle")}`} subtitle={t("crisisHelpSettingsSubtitle")} />
      <p className="sf-intro">{t("crisisHelpIntro")}</p>

      <PrimaryButton variant="gold" block onClick={() => navigate(SafetyPaths.steps)}>
        🧭 {t("crisisNavigatorEntryFromHelp")}
      </PrimaryButton>

      <section className="k-card sf-steps" aria-labelledby="sf-first-hour">
        <h2 id="sf-first-hour">⏱️ {t("crisisNavigatorScriptMoneyTitle")}</h2>
        <ol>
          {t("crisisHelpCyberFirstHourSteps")
            .split("\n")
            .map((s) => (
              <li key={s}>{s.replace(/^\d+\)\s*/, "")}</li>
            ))}
        </ol>
      </section>

      {DIRECTORY[lang].map((section) => (
        <section key={section.title} className="sf-section" aria-label={section.title}>
          <h2 className="sf-section-title">{section.title}</h2>
          <ul className="sf-lines">
            {section.lines.map((l) => (
              <HelplineCard key={l.title} line={l} />
            ))}
          </ul>
        </section>
      ))}

      <section className="k-card sf-notebook" aria-labelledby="sf-notebook">
        <h2 id="sf-notebook">🔒 {t("crisisHelpVaultTitle")}</h2>
        <p className="sf-line-sub">{t("crisisHelpVaultHint")}</p>
        <label className="sf-visually-hidden" htmlFor="sf-notebook-text">
          {t("crisisHelpVaultTitle")}
        </label>
        <textarea
          id="sf-notebook-text"
          rows={5}
          value={draft}
          placeholder={t("crisisHelpVaultPlaceholder")}
          onChange={(e) => {
            setDraft(e.target.value);
            setJustSaved(false);
          }}
        />
        <div className="sf-notebook-row">
          <PrimaryButton
            small
            onClick={() => {
              notebookStore.set(draft);
              setJustSaved(true);
            }}
          >
            {t("crisisHelpVaultSave")}
          </PrimaryButton>
          {justSaved && <span role="status">{t("crisisHelpVaultSaved")}</span>}
        </div>
      </section>

      <p className="sf-disclaimer">{t("crisisHelpDisclaimer")}</p>
    </Page>
  );
}
