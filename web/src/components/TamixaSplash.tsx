/**
 * Tamixa splash, about 3.2 seconds: the Tamixa logo (the app icon) fades in and settles in the middle, then TAMIXA
 * comes into focus letter by letter under it, then "Listen · Learn · Shine". Under reduced motion everything is
 * shown still. Styles: tamixaSplash.css.
 */
import { useEffect, useState } from "react";
import "./tamixaSplash.css";

const SPLASH_DURATION_MS = 3200;
const LETTERS = "TAMIXA".split("");

export function TamixaSplash({ onDone }: { onDone: () => void }) {
  const [visible, setVisible] = useState(true);

  useEffect(() => {
    const t = setTimeout(() => {
      setVisible(false);
      onDone();
    }, SPLASH_DURATION_MS);
    return () => clearTimeout(t);
  }, [onDone]);

  if (!visible) return null;

  return (
    <div
      className="tx-splash"
      role="img"
      aria-label="Tamixa – Listen, Learn, Shine"
    >
      <div className="tx-splash__glow" aria-hidden />

      <img
        src="/tamixa-app-icon.png"
        alt=""
        className="tx-splash__logo"
        draggable={false}
        aria-hidden
      />

      <p className="tx-splash__name" aria-hidden>
        {LETTERS.map((ch, i) => (
          <span key={i} style={{ "--i": i } as React.CSSProperties}>
            {ch}
          </span>
        ))}
      </p>

      <p className="tx-splash__tagline" aria-hidden>
        Listen <span>·</span> Learn <span>·</span> Shine
      </p>
    </div>
  );
}

export default TamixaSplash;
