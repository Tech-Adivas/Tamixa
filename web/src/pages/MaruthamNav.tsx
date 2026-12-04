/**
 * The site's one top bar (the home page's design), the same on every page: logo, tagline, the links
 * (Home, Stories, Family Circle, About Us) and, on the right, search, notifications and Sign In (the avatar, opening
 * Profile, once signed in; favourites (♥) and notifications show only then). On a phone or small screen the links move into a menu (the ☰ button), which closes when a
 * link is picked, on a tap outside or with Escape.
 * The current link is worked out from the address. Search and notifications are placeholders
 * that call `onSoon`.
 */
import { useEffect, useRef, useState } from "react";
import { Bell, Heart, Menu, User, X } from "lucide-react";
import { Link, useLocation } from "react-router-dom";
import { useOptionalAuth } from "../contexts/AuthContext";

type NavLinkItem = { label: string; to?: string };

const LINKS: NavLinkItem[] = [
  { label: "Home", to: "/" },
  { label: "Stories", to: "/stories" },
  { label: "Family Circle", to: "/family-circle" },
  { label: "About Us", to: "/about" },
];

const noop = () => () => {};

function isCurrent(to: string | undefined, pathname: string) {
  if (!to) return false;
  return to === "/"
    ? pathname === "/"
    : pathname === to || pathname.startsWith(`${to}/`);
}

export function MaruthamNav({
  onSoon = noop,
  label = "Main",
}: {
  onSoon?: (what: string) => () => void;
  label?: string;
}) {
  const signedIn = Boolean(useOptionalAuth()?.user);
  const { pathname } = useLocation();
  const [menuOpen, setMenuOpen] = useState(false);
  const navRef = useRef<HTMLElement>(null);

  // The phone menu closes on a new page, a tap outside the bar, or Escape.
  useEffect(() => setMenuOpen(false), [pathname]);
  useEffect(() => {
    if (!menuOpen) return;
    const onKey = (e: KeyboardEvent) => {
      if (e.key === "Escape") setMenuOpen(false);
    };
    const onDown = (e: PointerEvent) => {
      if (!navRef.current?.contains(e.target as Node)) setMenuOpen(false);
    };
    window.addEventListener("keydown", onKey);
    window.addEventListener("pointerdown", onDown);
    return () => {
      window.removeEventListener("keydown", onKey);
      window.removeEventListener("pointerdown", onDown);
    };
  }, [menuOpen]);

  return (
    <header className="dh-nav-wrap">
      <nav
        ref={navRef}
        className={`dh-nav${menuOpen ? " is-menu-open" : ""}`}
        aria-label={label}
      >
        <Link to="/" className="dh-logo" aria-label="Tamixa home">
          <img src="/tamixa-app-icon.png" alt="" width={34} height={34} />
          <span>TAMIXA</span>
        </Link>
        <span className="dh-tagline">
          Connecting Knowledge, Experiences, and Generations
        </span>
        <ul id="dh-menu" className="dh-links">
          {LINKS.map(({ label: text, to }) => {
            const current = isCurrent(to, pathname);
            const cls = `dh-link${current ? " is-active" : ""}`;
            return (
              <li key={text}>
                {to ? (
                  <Link
                    to={to}
                    className={cls}
                    aria-current={current ? "page" : undefined}
                    onClick={() => setMenuOpen(false)}
                  >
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
          {/* My favourites (♥) and notifications are for signed-in families only. */}
          {signedIn ? (
            <>
              <Link
                to="/favourites"
                className={`dh-icon${isCurrent("/favourites", pathname) ? " is-active" : ""}`}
                aria-label="My favourites"
                aria-current={
                  isCurrent("/favourites", pathname) ? "page" : undefined
                }
              >
                <Heart size={20} aria-hidden />
              </Link>
              <button
                type="button"
                className="dh-icon dh-bell"
                aria-label="Notifications"
                onClick={onSoon("Notifications")}
              >
                <Bell size={20} aria-hidden />
                <span className="dh-dot" aria-hidden />
              </button>
            </>
          ) : null}
          {signedIn ? (
            <Link to="/profile" className="dh-avatar" aria-label="Profile">
              <img src="/app/img/home_avatar_default.png" alt="" />
            </Link>
          ) : (
            <Link to="/login" className="dh-signin">
              <User size={18} aria-hidden /> Sign In
            </Link>
          )}
          <button
            type="button"
            className="dh-menu-btn"
            aria-label={menuOpen ? "Close menu" : "Menu"}
            aria-expanded={menuOpen}
            aria-controls="dh-menu"
            onClick={() => setMenuOpen((o) => !o)}
          >
            {menuOpen ? (
              <X size={22} aria-hidden />
            ) : (
              <Menu size={22} aria-hidden />
            )}
          </button>
        </div>
      </nav>
    </header>
  );
}
