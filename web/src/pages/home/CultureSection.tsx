import { useState, type CSSProperties } from "react";
import { AnimatePresence, motion } from "motion/react";
import { Kolam, Lamp, Parai, ThinaiArt, Yazh } from "./art";
import { THINAI } from "./content";
import { recordActivity } from "./progress";
import { Reveal, SectionHead } from "./ui";

const TRADITIONS = [
  {
    id: "yazh",
    name: "Yazh",
    tamil: "யாழ்",
    text: "An ancient Tamil stringed instrument, often mentioned in Sangam poems. It was plucked like a harp.",
    Art: Yazh,
  },
  {
    id: "parai",
    name: "Parai",
    tamil: "பறை",
    text: "One of the oldest Tamil drums. It is a round frame drum played with two sticks at festivals.",
    Art: Parai,
  },
  {
    id: "agal",
    name: "Agal vilakku",
    tamil: "அகல் விளக்கு",
    text: "A small clay oil lamp. Rows of them glow at doorways during the Karthigai Deepam festival.",
    Art: Lamp,
  },
  {
    id: "kolam",
    name: "Kolam",
    tamil: "கோலம்",
    text: "Patterns drawn around dots with rice flour at the doorstep every morning, to welcome the day.",
    Art: Kolam,
  },
];

export function CultureSection() {
  const [openId, setOpenId] = useState<string | null>(null);

  const toggle = (id: string) => {
    setOpenId((cur) => (cur === id ? null : id));
    recordActivity("thinai", id);
  };

  return (
    <section id="culture" className="tx-section tx-culture" aria-labelledby="tx-culture-title">
      <Kolam className="tx-culture-kolam tx-culture-kolam--a" />
      <Kolam className="tx-culture-kolam tx-culture-kolam--b" />
      <SectionHead
        id="tx-culture-title"
        eyebrow="Explore Culture"
        tamil="ஐந்திணை"
        title="The five landscapes of Sangam poetry"
        sub="Ancient Tamil poets sorted their world into five landscapes, called thinai. Tap one to visit it."
      />

      <div className="tx-thinai">
        {THINAI.map((t, i) => {
          const open = openId === t.id;
          return (
            <Reveal key={t.id} className={`tx-thinai-card${open ? " is-open" : ""}`} delay={i * 0.06}>
              <button
                type="button"
                className="tx-thinai-btn"
                onClick={() => toggle(t.id)}
                aria-expanded={open}
                aria-controls={`tx-thinai-${t.id}`}
                style={{ "--c1": t.colors[0], "--c2": t.colors[1] } as CSSProperties}
              >
                <span className="tx-thinai-scene">
                  <ThinaiArt id={t.id} colors={t.colors} />
                </span>
                <span className="tx-thinai-name">
                  <span lang="ta">{t.tamil}</span>
                  <small>
                    {t.name} · {t.land}
                  </small>
                </span>
              </button>
              <AnimatePresence initial={false}>
                {open && (
                  <motion.div
                    id={`tx-thinai-${t.id}`}
                    className="tx-thinai-facts"
                    initial={{ height: 0, opacity: 0 }}
                    animate={{ height: "auto", opacity: 1 }}
                    exit={{ height: 0, opacity: 0 }}
                  >
                    <p>
                      <strong>Flower:</strong> {t.flower}
                    </p>
                    <p>{t.life}</p>
                  </motion.div>
                )}
              </AnimatePresence>
            </Reveal>
          );
        })}
      </div>

      <h3 className="tx-subhead">Tamil treasures around us</h3>
      <div className="tx-traditions">
        {TRADITIONS.map(({ id, name, tamil, text, Art }, i) => (
          <Reveal key={id} className="tx-tradition" delay={i * 0.06}>
            <span className="tx-tradition-art" aria-hidden>
              <Art />
            </span>
            <h4 className="tx-tradition-name">
              <span lang="ta">{tamil}</span> · {name}
            </h4>
            <p>{text}</p>
          </Reveal>
        ))}
      </div>
    </section>
  );
}
