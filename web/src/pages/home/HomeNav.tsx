import { useEffect, useRef, useState, type ReactNode } from "react";
import { Link } from "react-router-dom";
import { AnimatePresence, motion } from "motion/react";
import { Menu, Moon, Sun, X } from "lucide-react";
import { setAppearance, useAppearance } from "../../kid/theme";
import { useOptionalAuth } from "../../contexts/AuthContext";
import { KidPaths } from "../../kid/paths";

const LINKS = [
  { id: "top", label: "Home" },
];

function useActiveSection(ids: string[]) {
  const [active, setActive] = useState(ids[0]);
  useEffect(() => {
    if (typeof IntersectionObserver === "undefined") return;
    const observer = new IntersectionObserver(
      (entries) => {
        entries.forEach((entry) => {
          if (entry.isIntersecting) setActive(entry.target.id);
        });
      },
      { rootMargin: "-45% 0px -50% 0px" },
    );
    ids.forEach((id) => {
      const el = document.getElementById(id);
      if (el) observer.observe(el);
    });
    return () => observer.disconnect();
  }, [ids]);
  return active;
}

const IDS = LINKS.map((l) => l.id);

const NO_IDS: string[] = [];

type NavLinkProps = { onHome: boolean; current: boolean; id: string; className?: string; onClick?: () => void; children: ReactNode };

/** Same-page anchor on the home page; a router link to the home page elsewhere, so the app is not reloaded. */
function NavLink({ onHome, current, id, className, onClick, children }: NavLinkProps) {
  return onHome ? (
    <a href={`#${id}`} className={className} onClick={onClick} aria-current={current ? "true" : undefined}>
      {children}
    </a>
  ) : (
    <Link to={id === "top" ? "/" : `/#${id}`} className={className} onClick={onClick}>
      {children}
    </Link>
  );
}

/**
 * The site's top bar. On the home page its links scroll to the page's sections; on every other page
 * (`onHome={false}`) they go back to the home page, and the bar is labelled "Site" so it is not
 * confused with the app's own "Main" rail.
 */
/** The signed-in app's own tabs (Home, Categories, Fun & Learn, Profile), shown in the bar on app pages. */
export type AppNavLink = { to: string; label: string; icon: ReactNode; active: boolean };

export function HomeNav({ onHome = true, appLinks }: { onHome?: boolean; appLinks?: AppNavLink[] }) {
  const signedIn = Boolean(useOptionalAuth()?.user);
  const appearance = useAppearance();
  const tracked = useActiveSection(onHome ? IDS : NO_IDS);
  const active = onHome ? tracked : null;
  const [open, setOpen] = useState(false);
  const [scrolled, setScrolled] = useState(false);
  const menuButton = useRef<HTMLButtonElement>(null);

  useEffect(() => {
    const onScroll = () => setScrolled(window.scrollY > 24);
    onScroll();
    window.addEventListener("scroll", onScroll, { passive: true });
    return () => window.removeEventListener("scroll", onScroll);
  }, []);

  useEffect(() => {
    if (!open) return;
    const onKey = (e: KeyboardEvent) => {
      if (e.key === "Escape") {
        setOpen(false);
        menuButton.current?.focus();
      }
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [open]);


  return (
    <header className={`tx-nav-wrap${scrolled ? " is-scrolled" : ""}`}>
      <nav className="tx-nav" aria-label={onHome ? "Main" : "Site"}>
        {/* On the old home page (now at /old-home) the logo returns to the top of it; elsewhere it opens the home page. */}
        <Link to={onHome ? "/old-home" : "/"} className="tx-logo" aria-label="Tamixa home">
          <span className="tx-logo-mark">
            <img src="/tamixa-app-icon.png" alt="" width={40} height={40} />
                      </span>
          <span className="tx-logo-word">Tamixa</span>
        </Link>

        <ul className="tx-nav-links">
          {appLinks?.map((link) => (
            <li key={link.to}>
              <Link to={link.to} className={`tx-nav-link tx-nav-link--app${link.active ? " is-active" : ""}`} aria-current={link.active ? "page" : undefined}>
                {link.active && <motion.span layoutId="tx-nav-pill" className="tx-nav-pill" transition={{ type: "spring", stiffness: 380, damping: 32 }} />}
                <span className="tx-nav-text">
                  {link.icon}
                  {link.label}
                </span>
              </Link>
            </li>
          ))}
          {!appLinks && LINKS.map((link) => (
            <li key={link.id}>
              <NavLink onHome={onHome} current={active === link.id} id={link.id} className={`tx-nav-link${active === link.id ? " is-active" : ""}`}>
                {active === link.id && <motion.span layoutId="tx-nav-pill" className="tx-nav-pill" transition={{ type: "spring", stiffness: 380, damping: 32 }} />}
                <span className="tx-nav-text">{link.label}</span>
              </NavLink>
            </li>
          ))}
        </ul>

        <div className="tx-nav-actions">
          <button
            type="button"
            className="tx-icon-btn tx-appearance-btn"
            onClick={() => setAppearance(appearance === "dark" ? "light" : "dark")}
            aria-label={appearance === "dark" ? "Switch to light appearance" : "Switch to dark appearance"}
            title={appearance === "dark" ? "Light appearance" : "Dark appearance"}
          >
            {appearance === "dark" ? <Sun size={18} aria-hidden /> : <Moon size={18} aria-hidden />}
          </button>
          {appLinks ? null : signedIn ? (
            <Link to={KidPaths.home} className="tx-btn tx-btn--plum tx-btn--sm">
              My library
            </Link>
          ) : (
            <>
              <Link to="/login" className="tx-nav-signin">
                Sign In
              </Link>
              <Link to="/register" className="tx-btn tx-btn--plum tx-btn--sm">
                Get started
              </Link>
            </>
          )}
          <button
            ref={menuButton}
            type="button"
            className="tx-icon-btn tx-menu-btn"
            aria-expanded={open}
            aria-controls="tx-mobile-menu"
            aria-label={open ? "Close menu" : "Open menu"}
            onClick={() => setOpen((o) => !o)}
          >
            {open ? <X size={22} aria-hidden /> : <Menu size={22} aria-hidden />}
          </button>
        </div>
      </nav>

      <AnimatePresence>
        {open && (
          <motion.div
            id="tx-mobile-menu"
            className="tx-mobile-menu"
            initial={{ opacity: 0, y: -12, scale: 0.98 }}
            animate={{ opacity: 1, y: 0, scale: 1 }}
            exit={{ opacity: 0, y: -12, scale: 0.98 }}
            transition={{ duration: 0.22 }}
          >
            <ul>
              {appLinks?.map((link) => (
                <li key={link.to}>
                  <Link to={link.to} onClick={() => setOpen(false)} className={link.active ? "is-active" : undefined} aria-current={link.active ? "page" : undefined}>
                    {link.label}
                  </Link>
                </li>
              ))}
              {!appLinks && LINKS.map((link) => (
                <li key={link.id}>
                  <NavLink onHome={onHome} current={active === link.id} id={link.id} onClick={() => setOpen(false)} className={active === link.id ? "is-active" : undefined}>
                    {link.label}
                  </NavLink>
                </li>
              ))}
            </ul>
            <div className="tx-mobile-actions">
              {appLinks ? null : signedIn ? (
                <Link to={KidPaths.home} className="tx-btn tx-btn--plum">
                  My library
                </Link>
              ) : (
                <>
                  <Link to="/login" className="tx-btn tx-btn--ghost">
                    Sign In
                  </Link>
                  <Link to="/register" className="tx-btn tx-btn--plum">
                    Get started
                  </Link>
                </>
              )}
            </div>
          </motion.div>
        )}
      </AnimatePresence>
    </header>
  );
}
