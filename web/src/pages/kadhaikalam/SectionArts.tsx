/**
 * The கதையோடு விளையாடு and சொல்லியடி pictures on the Kadhaikalam hub, in layers so parts of them can move when
 * the section is hovered or focused (no sound). Like EthirPuthirArt: every layer is the whole picture's size, so
 * at rest they make exactly the original picture; the board / post / path behind the moving parts is filled in,
 * so nothing leaves a hole when it moves. Layers in public/kadhaikalam/<section>/; styling in kadhaikalam.css.
 *
 * - கதையோடு விளையாடு: the golden dice rolls, then each piece hops in turn (the girl, the two boys, the king),
 *   and the girl says "உன் முறை!" (your turn!).
 * - சொல்லியடி: the two signboards swing on their post, the lamps' flames flicker, and the woman sways as she
 *   asks which way to go, then says you decide.
 * Under reduced motion only the speech bubbles appear.
 */
import type { CSSProperties, ReactNode } from "react";

/** "932 / 527" → 1.768… (for sizing the picture to its stage). */
const artRatio = (r: string) => {
  const [w, h] = r.split("/").map(Number);
  return w / h;
};

type Bubble = { id: string; line: string; style: CSSProperties };

function LayeredArt({
  dir,
  ratio,
  layers,
  extra,
  bubbles,
  className,
}: {
  dir: string;
  /** The picture's width / height, e.g. "932 / 527". */
  ratio: string;
  /** Layer names, bottom first ("base" is the picture with the moving parts taken out). */
  layers: string[];
  extra?: ReactNode;
  bubbles: Bubble[];
  className: string;
}) {
  return (
    <span
      className={`kk-art ep-art ${className}`}
      style={
        {
          "--art-ratio": ratio,
          "--art-r": String(artRatio(ratio)),
        } as CSSProperties
      }
      aria-hidden
    >
      {layers.map((name) => (
        <img
          key={name}
          className={`ep-layer sa-part sa-part--${name}`}
          src={`${dir}/${name}.webp`}
          alt=""
        />
      ))}
      {extra}
      {bubbles.map((b) => (
        <span
          key={b.id}
          className={`ep-bubble sa-bubble sa-bubble--${b.id}`}
          style={b.style}
          lang="ta"
        >
          {b.line}
        </span>
      ))}
    </span>
  );
}

export function KadhaiyoduArt() {
  return (
    <LayeredArt
      className="sa-kv"
      dir="/kadhaikalam/kadhaiyodu-vilaiyadu"
      ratio="932 / 527"
      layers={["base", "king", "boy2", "boy1", "girl", "dice"]}
      bubbles={[
        { id: "turn", line: "உன் முறை!", style: { left: "22%", bottom: "84%" } },
      ]}
    />
  );
}

/** Where the lamps' flames are (fractions of the picture). */
const FLAMES = [
  [0.029, 0.541],
  [0.455, 0.527],
  [0.244, 0.642],
  [0.917, 0.77],
  [0.282, 0.881],
  [0.969, 0.872],
];

export function SolliyadiArt() {
  return (
    <LayeredArt
      className="sa-sl"
      dir="/kadhaikalam/solliyadi"
      ratio="710 / 900"
      layers={["base", "sign-bottom", "sign-top", "woman"]}
      extra={FLAMES.map(([x, y], i) => (
        <span
          key={i}
          className="sa-flame"
          style={{
            left: `${x * 100}%`,
            top: `${y * 100}%`,
            animationDelay: `${(i * 0.37) % 1}s`,
          }}
        />
      ))}
      bubbles={[
        {
          id: "ask",
          line: "எந்தப் பக்கம் போகலாம்?",
          style: { left: "38%", bottom: "100%" },
        },
        {
          id: "you",
          line: "நீயே சொல்லியடி!",
          style: { left: "38%", bottom: "100%" },
        },
      ]}
    />
  );
}
