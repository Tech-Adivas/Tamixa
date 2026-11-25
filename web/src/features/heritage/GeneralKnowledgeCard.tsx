/**
 * General Knowledge (பொது அறிவு) on the library page: opens the World globe, as the mobile Home storybook's
 * "General Knowledge" page does.
 */
import { ArrowRight } from "lucide-react";
import { Link } from "react-router-dom";
import { KidPaths } from "../../kid/paths";
import type { UiLang } from "./strings";

const COPY = {
  en: { title: "General Knowledge", sub: "Spin the globe, tap a continent and read its questions and answers.", card: "The World", open: "Open the globe" },
  ta: { title: "General Knowledge", sub: "உலக உருண்டையைச் சுற்றி, ஒரு கண்டத்தைத் தொட்டு, அதன் கேள்வி-பதில்களைப் படி.", card: "உலகம்", open: "உலகத்தைத் திற" },
} as const;

export function GeneralKnowledgeCard({ lang }: { lang: UiLang }) {
  const t = COPY[lang];
  return (
    <section className="hh-section hh-gk" aria-labelledby="hh-gk-title">
      <div className="hh-head">
        <h2 id="hh-gk-title">
          <span lang="ta" className="hh-ta">
            பொது அறிவு
          </span>
          {t.title}
        </h2>
      </div>
      <Link className="hh-gk-card" to={KidPaths.world}>
        <span className="hh-gk-globe" aria-hidden />
        <span className="hh-gk-text">
          <strong>{t.card}</strong>
          <span>{t.sub}</span>
        </span>
        <span className="hh-gk-go">
          {t.open} <ArrowRight size={18} aria-hidden />
        </span>
      </Link>
    </section>
  );
}
