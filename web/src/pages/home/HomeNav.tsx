import { useEffect, useRef, useState } from "react";
import { Link } from "react-router-dom";
import { AnimatePresence, motion } from "motion/react";
import { Menu, X } from "lucide-react";
import { useOptionalAuth } from "../../contexts/AuthContext";
import { KidPaths } from "../../kid/paths";

const LINKS = [
  { id: "top", label: "Home" },
  { id: "app", label: "App" },
  { id: "about", label: "About" },
  { id: "traditions", label: "Culture" },
  { id: "script", label: "Script" },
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

export function HomeNav() {
  const signedIn = Boolean(useOptionalAuth()?.user);
  const active = useActiveSection(IDS);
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
      <nav className="tx-nav" aria-label="Main">
        <Link to="/" className="tx-logo" aria-label="Tamixa home">
          <span className="tx-logo-mark">
            <img src="/tamixa-app-icon.png" alt="" width={40} height={40} />
                      </span>
          <span className="tx-logo-word">Tamixa</span>
        </Link>

        <ul className="tx-nav-links">
          {LINKS.map((link) => (
            <li key={link.id}>
              <a href={`#${link.id}`} className={`tx-nav-link${active === link.id ? " is-active" : ""}`} aria-current={active === link.id ? "true" : undefined}>
                {active === link.id && <motion.span layoutId="tx-nav-pill" className="tx-nav-pill" transition={{ type: "spring", stiffness: 380, damping: 32 }} />}
                <span className="tx-nav-text">{link.label}</span>
              </a>
            </li>
          ))}
        </ul>

        <div className="tx-nav-actions">
          {signedIn ? (
            <Link to={KidPaths.home} className="tx-btn tx-btn--primary tx-btn--sm">
              My library
            </Link>
          ) : (
            <>
              <Link to="/login" className="tx-nav-signin">
                Sign In
              </Link>
              <Link to="/register" className="tx-btn tx-btn--primary tx-btn--sm">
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
              {LINKS.map((link) => (
                <li key={link.id}>
                  <a href={`#${link.id}`} onClick={() => setOpen(false)} className={active === link.id ? "is-active" : undefined}>
                    {link.label}
                  </a>
                </li>
              ))}
            </ul>
            <div className="tx-mobile-actions">
              {signedIn ? (
                <Link to={KidPaths.home} className="tx-btn tx-btn--primary">
                  My library
                </Link>
              ) : (
                <>
                  <Link to="/login" className="tx-btn tx-btn--ghost">
                    Sign In
                  </Link>
                  <Link to="/register" className="tx-btn tx-btn--primary">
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
