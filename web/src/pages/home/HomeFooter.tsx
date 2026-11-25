import { Link } from "react-router-dom";
import { ArrowRight } from "lucide-react";
import { useMotionPrefs } from "./MotionPrefsProvider";

/** Closing call to action before the footer. */
export function JoinBand() {
  return (
    <section className="tx-join" aria-labelledby="tx-join-title">
      <div className="tx-join-card">
        <img className="tx-join-art" src="/home-art/children.webp" alt="" width={720} height={637} loading="lazy" decoding="async" />
        <div className="tx-join-copy">
          <h2 id="tx-join-title" className="tx-row-title">
            Start with your family
          </h2>
          <p className="tx-row-sub">Create a parent account to set up Tamixa for your children aged 5 to 10.</p>
          <div className="tx-join-ctas">
            <Link to="/register" className="tx-btn tx-btn--gold">
              Create a family account <ArrowRight size={18} aria-hidden />
            </Link>
            <Link to="/login" className="tx-btn tx-btn--ghost">
              Sign in
            </Link>
          </div>
        </div>
      </div>
    </section>
  );
}

export function HomeFooter() {
  const { paused, togglePaused } = useMotionPrefs();
  return (
    <footer className="tx-footer">
      <div className="tx-footer-inner">
        <div className="tx-footer-brand">
          <Link to="/" className="tx-logo" aria-label="Tamixa home">
            <span className="tx-logo-mark">
              <img src="/tamixa-app-icon.png" alt="" width={40} height={40} />
            </span>
            <span className="tx-logo-word">Tamixa</span>
          </Link>
        </div>
        <nav aria-label="Footer">
          <ul className="tx-footer-links">
            <li>
              <Link to="/privacy">Privacy Policy</Link>
            </li>
            <li>
              <Link to="/terms">Terms</Link>
            </li>
          </ul>
        </nav>
        <p className="tx-footer-note">
          Tamixa is a Tamil learning app for children aged 5 to 10. Pictures on this page are from the app.
        </p>
        <div className="tx-footer-bottom">
          <span>© {new Date().getFullYear()} Tamixa</span>
          <button type="button" className="tx-footer-motion" onClick={togglePaused} aria-pressed={paused}>
            {paused ? "Turn animations back on" : "Pause animations"}
          </button>
        </div>
      </div>
    </footer>
  );
}
