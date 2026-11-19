import { useRef, useState, type KeyboardEvent } from "react";
import { Drum, Flame, Landmark, Music, Sparkles } from "lucide-react";
import { CULTURE } from "./reference";
import { Reveal, SectionHead } from "./SectionUi";

const TOPIC_ICONS: Record<string, typeof Music> = {
  arts: Music,
  architecture: Landmark,
  festivals: Flame,
  instruments: Drum,
  traditions: Sparkles,
};

export function TraditionsSection() {
  const [topicId, setTopicId] = useState(CULTURE[0].id);
  const topic = CULTURE.find((t) => t.id === topicId) ?? CULTURE[0];
  const tabRefs = useRef<(HTMLButtonElement | null)[]>([]);

  const onTabKey = (e: KeyboardEvent<HTMLButtonElement>, i: number) => {
    const dir = e.key === "ArrowRight" ? 1 : e.key === "ArrowLeft" ? -1 : 0;
    if (!dir) return;
    e.preventDefault();
    const next = (i + dir + CULTURE.length) % CULTURE.length;
    setTopicId(CULTURE[next].id);
    tabRefs.current[next]?.focus();
  };

  return (
    <section id="traditions" className="tx-section tx-traditions" aria-labelledby="tx-traditions-title">
      <SectionHead
        id="tx-traditions-title"
        eyebrow="Traditions"
        tamil="கலைகளும் மரபுகளும்"
        title="Arts, places and traditions"
        sub="The dance, music, temples, festivals and everyday customs that carry Tamil culture forward."
      />
      <div className="tx-tabs tx-tabs--compact" role="tablist" aria-label="Culture topics">
        {CULTURE.map((c, i) => {
          const Icon = TOPIC_ICONS[c.id] ?? Sparkles;
          return (
            <button
              key={c.id}
              ref={(el) => (tabRefs.current[i] = el)}
              type="button"
              role="tab"
              id={`tx-ctab-${c.id}`}
              aria-selected={c.id === topicId}
              aria-controls="tx-culture-panel"
              tabIndex={c.id === topicId ? 0 : -1}
              className={`tx-tab${c.id === topicId ? " is-active" : ""}`}
              onClick={() => setTopicId(c.id)}
              onKeyDown={(e) => onTabKey(e, i)}
            >
              <Icon size={16} aria-hidden />
              <span className="tx-tab-en">{c.title}</span>
            </button>
          );
        })}
      </div>
      <div key={topic.id} id="tx-culture-panel" role="tabpanel" aria-labelledby={`tx-ctab-${topic.id}`}>
        <ul className="tx-topic-grid">
          {topic.items.map((item, i) => (
            <Reveal as="li" key={item.name} className="tx-topic" delay={i * 0.05}>
              <h3 className="tx-topic-name">
                <span lang="ta">{item.tamil}</span>
                {item.name}
              </h3>
              <p>{item.text}</p>
            </Reveal>
          ))}
        </ul>
      </div>
    </section>
  );
}
