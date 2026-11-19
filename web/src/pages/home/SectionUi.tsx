import type { ReactNode } from "react";
import { motion } from "motion/react";
import { Info } from "lucide-react";
import { useMotionPrefs } from "./MotionPrefsProvider";

export function Reveal({ children, className, delay = 0, as = "div" }: { children: ReactNode; className?: string; delay?: number; as?: "div" | "li" | "article" }) {
  const Component = motion[as];
  const { reduced } = useMotionPrefs();
  // With reduced motion the content is simply there: no hidden start state and no fade.
  if (reduced) return <Component className={className}>{children}</Component>;
  return (
    <Component
      className={className}
      initial={{ opacity: 0, y: 24 }}
      whileInView={{ opacity: 1, y: 0 }}
      viewport={{ once: true, margin: "0px 0px -8% 0px" }}
      transition={{ duration: 0.6, delay, ease: [0.16, 1, 0.3, 1] }}
    >
      {children}
    </Component>
  );
}

export function SectionHead({ id, eyebrow, tamil, title, sub, align = "center" }: { id: string; eyebrow: string; tamil?: string; title: string; sub?: string; align?: "center" | "left" }) {
  return (
    <Reveal className={`tx-head${align === "left" ? " tx-head--left" : ""}`}>
      <p className="tx-eyebrow">{eyebrow}</p>
      <h2 id={id} className="tx-title">
        {tamil && (
          <span className="tx-title-ta" lang="ta">
            {tamil}
          </span>
        )}
        {title}
      </h2>
      {sub && <p className="tx-sub">{sub}</p>}
    </Reveal>
  );
}

/** Explains honestly what audio this device can play. */
export function VoiceNotice({ supported, voicesLoaded, hasTamilVoice }: { supported: boolean; voicesLoaded: boolean; hasTamilVoice: boolean }) {
  if (supported && (!voicesLoaded || hasTamilVoice)) return null;
  return (
    <p className="tx-voice-notice" role="note">
      <Info size={16} aria-hidden />
      {!supported
        ? "This browser can't read aloud."
        : "No Tamil voice is installed on this device, so only the English will be read aloud. Add a Tamil (ta-IN) voice in your device's speech settings to hear the Tamil."}
    </p>
  );
}
