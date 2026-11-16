import type { CSSProperties } from "react";
import { Link } from "react-router-dom";
import { ArrowRight, Lock, Target } from "lucide-react";
import { IslandArt, Kili } from "./art";
import { BADGES, ISLANDS, challengeForDay, islandStars, levelFor, totalStars, useProgress } from "./progress";
import { Reveal, SectionHead, StarRow } from "./ui";

const ISLAND_COLORS = ["#6ACDFF", "#7138DB", "#FF934A", "#FFD447", "#62D99B"];

function encouragement(stars: number, challengeDone: boolean) {
  if (challengeDone) return { ta: "அருமை! இன்றைய சவாலை முடித்துவிட்டாய்!", en: "Amazing! You finished today's challenge!" };
  if (stars === 0) return { ta: "வா, நம் பயணத்தைத் தொடங்கலாம்!", en: "Come, let's start our journey!" };
  if (stars < 6) return { ta: "நன்றாகச் செய்கிறாய்!", en: "You're doing great! Keep exploring." };
  return { ta: "நீ ஒரு தமிழ் நட்சத்திரம்!", en: "You're a Tamil superstar!" };
}

export function AdventureSection() {
  const progress = useProgress();
  const stars = totalStars(progress);
  const level = levelFor(stars);
  const challenge = challengeForDay(progress.day);
  const challengeCount = Math.min(challenge.target, challenge.progress(progress));
  const challengeDone = challengeCount >= challenge.target;
  const message = encouragement(stars, challengeDone);
  const maxStars = ISLANDS.length * 3;

  return (
    <section id="adventure" className="tx-section tx-adventure" aria-labelledby="tx-adventure-title">
      <SectionHead
        id="tx-adventure-title"
        eyebrow="My Tamil Adventure"
        tamil="என் தமிழ்ப் பயணம்"
        title="Explore the magical islands"
        sub="Visit each island, play, and collect stars. No timers, no losing. Every try counts!"
      />

      <div className="tx-adventure-grid">
        <ol className="tx-islands">
          {ISLANDS.map((island, i) => {
            const s = islandStars(island, progress);
            return (
              <Reveal as="li" key={island.id} className="tx-island" delay={i * 0.07}>
                <a
                  href={island.target}
                  className="tx-island-link"
                  style={{ "--island": ISLAND_COLORS[i], "--i": i } as CSSProperties}
                  aria-label={`${island.name}: ${s} of 3 stars. ${island.hint}.`}
                >
                  <span className="tx-island-float">
                    <IslandArt id={island.id} />
                  </span>
                  <span className="tx-island-name">{island.name}</span>
                  <span className="tx-island-ta" lang="ta">
                    {island.tamil}
                  </span>
                  <StarRow filled={s} />
                  <span className="tx-island-hint">{island.hint}</span>
                </a>
              </Reveal>
            );
          })}
        </ol>

        <Reveal className="tx-journal" delay={0.1}>
          <div className="tx-journal-level">
            <span className="tx-level-badge" aria-hidden>
              {level.index + 1}
            </span>
            <div>
              <p className="tx-eyebrow">Level {level.index + 1}</p>
              <p className="tx-level-name">
                <span lang="ta">{level.tamil}</span> · {level.name}
              </p>
            </div>
          </div>
          <div className="tx-progress tx-progress--stars" role="img" aria-label={`${stars} of ${maxStars} stars collected`}>
            <span className="tx-progress-fill" style={{ width: `${(stars / maxStars) * 100}%` }} />
          </div>
          <p className="tx-journal-stars">
            ⭐ {stars} / {maxStars} stars{level.nextAt !== null ? ` · ${level.nextAt - stars} more to grow!` : " · Top level reached!"}
          </p>

          <div className="tx-challenge">
            <p className="tx-challenge-title">
              <Target size={18} aria-hidden /> Today's challenge
            </p>
            <p className="tx-challenge-text">{challenge.text}</p>
            <div className="tx-progress" aria-hidden>
              <span className="tx-progress-fill" style={{ width: `${(challengeCount / challenge.target) * 100}%` }} />
            </div>
            <p className="tx-challenge-count">
              {challengeDone ? "Done! 🎉" : `${challengeCount} / ${challenge.target}`}
              {!challengeDone && (
                <a href={challenge.anchor} className="tx-challenge-go">
                  Let's go <ArrowRight size={16} aria-hidden />
                </a>
              )}
            </p>
          </div>

          <div className="tx-kili-says">
            <span className="tx-kili-says-bird" aria-hidden>
              <Kili />
            </span>
            <p className="tx-bubble">
              <span lang="ta">{message.ta}</span>
              <span>{message.en}</span>
            </p>
          </div>

          <p className="tx-eyebrow">Badges</p>
          <ul className="tx-badges">
            {BADGES.map((b) => {
              const earned = b.earned(progress);
              return (
                <li key={b.id} className={`tx-badge${earned ? " is-earned" : ""}`}>
                  <span className="tx-badge-icon" aria-hidden>
                    {earned ? b.emoji : <Lock size={18} />}
                  </span>
                  <span className="tx-badge-name">{b.name}</span>
                  <span className="tx-visually-hidden">{earned ? "earned" : "not earned yet"}</span>
                </li>
              );
            })}
          </ul>
          <p className="tx-fineprint">
            Progress is saved in this browser only. <Link to="/register">Create a family account</Link> to keep learning
            across devices.
          </p>
        </Reveal>
      </div>
    </section>
  );
}
