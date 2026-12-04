import type { Helpline } from "./content";
import { t } from "./strings";

/** One verified helpline: name, what it is for, and call / SMS / website actions. */
export function HelplineCard({ line }: { line: Helpline }) {
  return (
    <li className="k-card sf-line">
      <h3 className="sf-line-title">{line.title}</h3>
      {line.subtitle && <p className="sf-line-sub">{line.subtitle}</p>}
      {line.note && <p className="sf-line-note">{line.note}</p>}
      <div className="sf-actions">
        {line.phoneNumbers.map((n) => (
          <a key={n} className="sf-action sf-action--call" href={`tel:${n}`}>
            📞 {n}
          </a>
        ))}
        {line.smsNumber && (
          <a className="sf-action" href={`sms:${line.smsNumber}`}>
            💬 SMS {line.smsNumber}
          </a>
        )}
        {line.websiteUrl && (
          <a className="sf-action" href={line.websiteUrl} target="_blank" rel="noopener noreferrer">
            🌐 {t("crisisHelpOpenWebsite")}
          </a>
        )}
      </div>
    </li>
  );
}
