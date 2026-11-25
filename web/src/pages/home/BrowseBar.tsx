import { Users } from "lucide-react";
import { AGE_BANDS, THEMES } from "./homeContent";

/** The age bands the app filters stories by, and the themes a parent can choose for a new story. Information only. */
export function BrowseBar() {
  return (
    <section id="themes" className="tx-browse" aria-labelledby="tx-browse-title">
      <h2 id="tx-browse-title" className="tx-visually-hidden">
        Ages and story themes
      </h2>
      <div className="tx-browse-group">
        <p className="tx-browse-label">
          <Users size={18} aria-hidden /> Made for ages
        </p>
        <ul className="tx-chips" aria-label="Age groups in the app">
          {AGE_BANDS.map((a) => (
            <li key={a} className="tx-chip">
              {a}
            </li>
          ))}
        </ul>
      </div>
      <span className="tx-browse-divider" aria-hidden />
      <div className="tx-browse-group tx-browse-group--themes">
        <p className="tx-browse-label">
          Story themes to choose from
        </p>
        <ul className="tx-chips" aria-label="Story themes">
          {THEMES.map(({ label, Icon }) => (
            <li key={label} className="tx-chip">
              <Icon size={16} aria-hidden /> {label}
            </li>
          ))}
        </ul>
      </div>
    </section>
  );
}
