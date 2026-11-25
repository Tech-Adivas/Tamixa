/**
 * Top bar shared by the Marutham pages (home page at /, Experience at /experience): logo, tagline, the
 * five links and, on the right, either search / notifications / avatar ("account") or a Sign In button.
 * Home and Experience are real pages; the other links are placeholders that call `onSoon`.
 */
import { Bell, Search, User } from "lucide-react";
import { Link } from "react-router-dom";

export type MaruthamSection = "Home" | "Experience" | "Stories" | "Investigate" | "Family Circle";

const LINKS: { label: MaruthamSection; to?: string }[] = [
  { label: "Home", to: "/" },
  { label: "Experience", to: "/experience" },
  { label: "Stories" },
  { label: "Investigate" },
  { label: "Family Circle" },
];

export function MaruthamNav({ active, right, onSoon }: { active: MaruthamSection; right: "account" | "signin"; onSoon: (what: string) => () => void }) {
  return (
    <header className="dh-nav-wrap">
      <nav className="dh-nav" aria-label="Main">
        <Link to="/" className="dh-logo" aria-label="Tamixa home">
          <img src="/tamixa-app-icon.png" alt="" width={34} height={34} />
          <span>TAMIXA</span>
        </Link>
        <span className="dh-tagline">Connecting Knowledge, Experiences, and Generations</span>
        <ul className="dh-links">
          {LINKS.map(({ label, to }) => {
            const current = label === active;
            const cls = `dh-link${current ? " is-active" : ""}`;
            return (
              <li key={label}>
                {to ? (
                  <Link to={to} className={cls} aria-current={current ? "page" : undefined}>
                    {label}
                  </Link>
                ) : (
                  <button type="button" className={cls} onClick={onSoon(label)}>
                    {label}
                  </button>
                )}
              </li>
            );
          })}
        </ul>
        <div className="dh-tools">
          {right === "account" ? (
            <>
              <button type="button" className="dh-icon" aria-label="Search" onClick={onSoon("Search")}>
                <Search size={20} aria-hidden />
              </button>
              <button type="button" className="dh-icon dh-bell" aria-label="Notifications" onClick={onSoon("Notifications")}>
                <Bell size={20} aria-hidden />
                <span className="dh-dot" aria-hidden />
              </button>
              <Link to="/login" className="dh-avatar" aria-label="Sign in">
                <img src="/app/img/home_avatar_default.png" alt="" />
              </Link>
            </>
          ) : (
            <Link to="/login" className="dh-signin">
              <User size={18} aria-hidden /> Sign In
            </Link>
          )}
        </div>
      </nav>
    </header>
  );
}
