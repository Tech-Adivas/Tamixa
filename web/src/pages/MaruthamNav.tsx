/**
 * The site's one top bar (the home page's design), the same on every page: logo, tagline, the links
 * (Home, Experience, Kadhaikalam, Family Circle, About Us) and, on the right, search, notifications and Sign In (the avatar, opening Profile, once signed in).
 * The current link is worked out from the address. Search and notifications are placeholders
 * that call `onSoon`.
 */
import { Bell, Search, User } from "lucide-react";
import { Link, useLocation } from "react-router-dom";
import { useOptionalAuth } from "../contexts/AuthContext";

type NavLinkItem = { label: string; to?: string };

const LINKS: NavLinkItem[] = [
  { label: "Home", to: "/" },
  { label: "Experience", to: "/experience" },
  { label: "Kadhaikalam", to: "/kadhaikalam" },
  { label: "Family Circle", to: "/family-circle" },
  { label: "About Us", to: "/about" },
];

const noop = () => () => {};

function isCurrent(to: string | undefined, pathname: string) {
  if (!to) return false;
  return to === "/" ? pathname === "/" : pathname === to || pathname.startsWith(`${to}/`);
}

export function MaruthamNav({ onSoon = noop, label = "Main" }: { onSoon?: (what: string) => () => void; label?: string }) {
  const signedIn = Boolean(useOptionalAuth()?.user);
  const { pathname } = useLocation();

  return (
    <header className="dh-nav-wrap">
      <nav className="dh-nav" aria-label={label}>
        <Link to="/" className="dh-logo" aria-label="Tamixa home">
          <img src="/tamixa-app-icon.png" alt="" width={34} height={34} />
          <span>TAMIXA</span>
        </Link>
        <span className="dh-tagline">Connecting Knowledge, Experiences, and Generations</span>
        <ul className="dh-links">
          {LINKS.map(({ label: text, to }) => {
            const current = isCurrent(to, pathname);
            const cls = `dh-link${current ? " is-active" : ""}`;
            return (
              <li key={text}>
                {to ? (
                  <Link to={to} className={cls} aria-current={current ? "page" : undefined}>
                    {text}
                  </Link>
                ) : (
                  <button type="button" className={cls} onClick={onSoon(text)}>
                    {text}
                  </button>
                )}
              </li>
            );
          })}
        </ul>
        <div className="dh-tools">
          <button type="button" className="dh-icon" aria-label="Search" onClick={onSoon("Search")}>
            <Search size={20} aria-hidden />
          </button>
          <button type="button" className="dh-icon dh-bell" aria-label="Notifications" onClick={onSoon("Notifications")}>
            <Bell size={20} aria-hidden />
            <span className="dh-dot" aria-hidden />
          </button>
          {signedIn ? (
            <Link to="/profile" className="dh-avatar" aria-label="Profile">
              <img src="/app/img/home_avatar_default.png" alt="" />
            </Link>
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
