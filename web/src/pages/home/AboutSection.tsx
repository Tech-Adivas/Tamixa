import { ArrowRight, Landmark, Mountain, Smartphone, Type } from "lucide-react";
import { Reveal, SectionHead } from "./SectionUi";

/** The parts of the site, each a link to its own section. Tamil first, then English. */
const PARTS = [
  { href: "#landscapes", Icon: Mountain, tamil: "ஐந்திணை", title: "The five landscapes", text: "Mountain, forest, farmland, seashore and wasteland: the worlds of Sangam poetry." },
  { href: "#app", Icon: Smartphone, tamil: "தமிக்ஸா செயலி", title: "The Tamixa app", text: "Stories, rhymes and games for children aged 5 to 10, with parents in control." },
  { href: "#traditions", Icon: Landmark, tamil: "கலைகளும் மரபுகளும்", title: "Arts and traditions", text: "Dance, music, temples, festivals and everyday customs." },
  { href: "#script", Icon: Type, tamil: "தமிழ் எழுத்துகள்", title: "The script", text: "All 247 letters, and how vowels and consonants combine." },
] as const;

export function AboutSection() {
  return (
    <section id="about" className="tx-section tx-about" aria-labelledby="tx-about-title">
      <SectionHead
        id="tx-about-title"
        eyebrow="About"
        tamil="தமிக்ஸா பற்றி"
        title="About Tamixa"
        sub="A clear, friendly way into Tamil literature and culture, in Tamil and English side by side."
      />

      <div className="tx-about-grid">
        <Reveal className="tx-about-story">
          <p>
            Tamixa brings together the poems, epics and wisdom of Tamil, the ages they were written in, the landscapes they describe and
            the arts and traditions that carry the culture forward.
          </p>
          <p>
            Every part is short and plain, made for first-time readers as well as people who grew up with the language. Dates for early
            works are approximate and scholars sometimes differ; we say so where it matters.
          </p>
          <figure className="tx-about-quote">
            <blockquote>
              <p lang="ta">யாதும் ஊரே யாவரும் கேளிர்</p>
              <p className="tx-about-quote-en">“Every town is our town; everyone is our kin.”</p>
            </blockquote>
            <figcaption>Kaniyan Poongundranar · Purananuru 192</figcaption>
          </figure>
        </Reveal>

        <ul className="tx-about-parts">
          {PARTS.map(({ href, Icon, tamil, title, text }, i) => (
            <Reveal as="li" key={href} delay={i * 0.05}>
              <a className="tx-about-part" href={href}>
                <span className="tx-about-icon" aria-hidden>
                  <Icon size={20} />
                </span>
                <span className="tx-about-part-text">
                  <span className="tx-about-part-ta" lang="ta">
                    {tamil}
                  </span>
                  <span className="tx-about-part-title">{title}</span>
                  <span className="tx-about-part-desc">{text}</span>
                </span>
                <ArrowRight className="tx-about-arrow" size={18} aria-hidden />
              </a>
            </Reveal>
          ))}
        </ul>
      </div>
    </section>
  );
}
