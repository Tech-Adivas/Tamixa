import { Link } from "react-router-dom";
import { ArrowRight, GraduationCap } from "lucide-react";
import { useMotionPrefs } from "./MotionPrefsProvider";
import { Reveal } from "./SectionUi";

export function FamilyBand() {
  return (
    <section className="tx-section tx-family" aria-labelledby="tx-family-title">
      <Reveal className="tx-family-card">
        <span className="tx-family-icon" aria-hidden>
          <GraduationCap size={28} />
        </span>
        <div>
          <h2 id="tx-family-title" className="tx-family-title">
            <span className="tx-family-title-ta" lang="ta">
              குழந்தைகளுடன் கற்கிறீர்களா?
            </span>
            Learning with children?
          </h2>
          <p>
            The Tamixa app brings narrated stories, rhymes, games and daily discoveries to children aged 5 to 10, with
            parents in control.
          </p>
        </div>
        <div className="tx-family-ctas">
          <Link to="/register" className="tx-btn tx-btn--primary">
            Create a family account <ArrowRight size={18} aria-hidden />
          </Link>
          <Link to="/login" className="tx-btn tx-btn--ghost">
            Sign in
          </Link>
        </div>
      </Reveal>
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
          <p className="tx-footer-tag" lang="ta">
            யாதும் ஊரே யாவரும் கேளிர்
          </p>
        </div>
        <nav aria-label="Footer">
          <ul className="tx-footer-links">
            <li>
              <a href="#app">App</a>
            </li>
            <li>
              <a href="#about">About</a>
            </li>
            <li>
              <a href="#traditions">Culture</a>
            </li>
            <li>
              <a href="#script">Script</a>
            </li>
            <li>
              <Link to="/privacy">Privacy Policy</Link>
            </li>
            <li>
              <Link to="/terms">Terms</Link>
            </li>
          </ul>
        </nav>
        <p className="tx-footer-note">
          Content is a general introduction for learners. Dates for early works are approximate and scholarly views differ.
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
