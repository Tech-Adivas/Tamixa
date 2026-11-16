import type { ReactNode } from "react";
import { motion } from "motion/react";
import { Info, Star } from "lucide-react";

export function Reveal({ children, className, delay = 0, as = "div" }: { children: ReactNode; className?: string; delay?: number; as?: "div" | "li" | "article" }) {
  const Component = motion[as];
  return (
    <Component
      className={className}
      initial={{ opacity: 0, y: 28 }}
      whileInView={{ opacity: 1, y: 0 }}
      viewport={{ once: true, margin: "0px 0px -10% 0px" }}
      transition={{ duration: 0.6, delay, ease: [0.16, 1, 0.3, 1] }}
    >
      {children}
    </Component>
  );
}

export function SectionHead({ id, eyebrow, tamil, title, sub }: { id: string; eyebrow: string; tamil?: string; title: string; sub?: string }) {
  return (
    <Reveal className="tx-head">
      <p className="tx-eyebrow">{eyebrow}</p>
      <h2 id={id} className="tx-title">
        {tamil && (
          <span className="tx-title-ta" lang="ta">
            {tamil}
          </span>
        )}
        <span className="tx-title-en">{title}</span>
      </h2>
      {sub && <p className="tx-sub">{sub}</p>}
    </Reveal>
  );
}

export function StarRow({ filled, total = 3, label }: { filled: number; total?: number; label?: string }) {
  return (
    <span className="tx-stars" role="img" aria-label={label ?? `${filled} of ${total} stars`}>
      {Array.from({ length: total }, (_, i) => (
        <Star key={i} size={18} className={i < filled ? "is-on" : undefined} aria-hidden />
      ))}
    </span>
  );
}

/** Explains honestly what audio this device can play. */
export function VoiceNotice({ supported, voicesLoaded, hasTamilVoice }: { supported: boolean; voicesLoaded: boolean; hasTamilVoice: boolean }) {
  if (supported && (!voicesLoaded || hasTamilVoice)) return null;
  return (
    <p className="tx-voice-notice" role="note">
      <Info size={16} aria-hidden />
      {!supported
        ? "This browser can't read aloud, so read along with the words instead."
        : "No Tamil voice is installed on this device, so you'll hear the English meanings and can read the Tamil words. Adding a Tamil (ta-IN) voice in your device's speech settings turns on Tamil audio."}
    </p>
  );
}
