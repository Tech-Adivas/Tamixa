import type { CSSProperties } from "react";
import { Link } from "react-router-dom";
import { Ear, Heart, Languages, Landmark, ShieldCheck, Users } from "lucide-react";
import { Kolam, Lamp, Village } from "./art";
import { useMotionPrefs } from "./motionPrefs";
import { Reveal, SectionHead } from "./ui";

const BENEFITS = [
  { Icon: Languages, title: "Tamil language", text: "Children hear, read and trace Tamil letters and words in a playful way.", color: "#FFD447" },
  { Icon: Landmark, title: "Cultural roots", text: "Stories, landscapes and traditions connect kids to Tamil heritage.", color: "#FF934A" },
  { Icon: Ear, title: "Listening & pronunciation", text: "Read-aloud verses and word-by-word highlighting support listening skills.", color: "#6ACDFF" },
  { Icon: Heart, title: "Moral learning", text: "Every story ends with a simple lesson about kindness, honesty or sharing.", color: "#FF69AC" },
  { Icon: Users, title: "Parent-guided", text: "Family accounts let you choose what your child listens to and explores.", color: "#7138DB" },
  { Icon: ShieldCheck, title: "Age-appropriate", text: "Content is written for ages 5 to 12, with gentle retellings of classic tales.", color: "#62D99B" },
];

export function ParentSection() {
  return (
    <section id="parents" className="tx-section tx-parents" aria-labelledby="tx-parents-title">
      <SectionHead
        id="tx-parents-title"
        eyebrow="For parents"
        title="Ancient Wisdom. Modern Learning."
        sub="Tamixa brings 2,000 years of Tamil literature to today's children through stories, songs and play."
      />
      <div className="tx-benefits">
        {BENEFITS.map(({ Icon, title, text, color }, i) => (
          <Reveal key={title} className="tx-benefit" delay={i * 0.05}>
            <span className="tx-benefit-icon" style={{ "--c": color } as CSSProperties} aria-hidden>
              <Icon size={26} />
            </span>
            <h3 className="tx-benefit-title">{title}</h3>
            <p>{text}</p>
          </Reveal>
        ))}
      </div>
      <Reveal className="tx-parents-cta">
        <Lamp className="tx-parents-lamp" />
        <Link to="/register" className="tx-btn tx-btn--primary tx-btn--lg">
          Create Free Family Account
        </Link>
        <Link to="/login" className="tx-parents-signin">
          Already have an account? Sign in
        </Link>
      </Reveal>
    </section>
  );
}

export function HomeFooter() {
  const { paused, togglePaused } = useMotionPrefs();
  return (
    <footer className="tx-footer">
      <Village className="tx-footer-village" />
      <Kolam className="tx-footer-kolam" />
      <div className="tx-footer-inner">
        <Link to="/" className="tx-logo tx-logo--footer" aria-label="Tamixa home">
          <span className="tx-logo-mark">
            <img src="/tamixa-app-icon.png" alt="" width={40} height={40} />
          </span>
          <span className="tx-logo-word">Tamixa</span>
        </Link>
        <p className="tx-footer-tag">
          <span lang="ta">கேள் · பாடு · கற்றுக்கொள்</span> · Listen · Sing · Learn
        </p>
        <nav aria-label="Footer">
          <ul className="tx-footer-links">
            <li>
              <a href="#stories">Stories</a>
            </li>
            <li>
              <a href="#songs">Songs</a>
            </li>
            <li>
              <a href="#parents">About</a>
            </li>
            <li>
              <a href="#parents">Parent information</a>
            </li>
            <li>
              <Link to="/privacy">Privacy Policy</Link>
            </li>
            <li>
              <Link to="/terms">Terms</Link>
            </li>
          </ul>
        </nav>
        <button type="button" className="tx-footer-motion" onClick={togglePaused} aria-pressed={paused}>
          {paused ? "Turn animations back on" : "Pause animations"}
        </button>
        <p className="tx-footer-copy">© {new Date().getFullYear()} Tamixa</p>
      </div>
    </footer>
  );
}
