/**
 * The எதிர் புதிர் picture on the Kadhaikalam hub, in layers so its three people can come alive: the frames and the
 * boy (base), the grandmother, the girl and the man (each clipped to the inside of their mirror, so they never
 * move over a frame), and the boy's head in front of the girl. At rest the layers make exactly the original picture
 * (public/kadhaikalam/ethir-puthir.webp; layers in public/kadhaikalam/ethir-puthir/).
 *
 * When the section is hovered or focused, the three speak in turn, each telling their own side in a speech bubble
 * (no sound), and move as they talk: the grandmother nods, the girl sways, the man laughs. Under reduced motion
 * the bubbles appear without the movement. All styling is in kadhaikalam.css (.ep-*).
 */
const DIR = "/kadhaikalam/ethir-puthir";

/** Who speaks, what they say (their own version of what happened), and their mirror. */
const PEOPLE = [
  { id: "grandma", line: "நான் பார்த்தது வேற!" },
  { id: "girl", line: "இல்லை, இப்படித்தான் நடந்துச்சு!" },
  { id: "man", line: "என் கண்ணால பார்த்தேன்!" },
] as const;

const WINDOW: Record<(typeof PEOPLE)[number]["id"], string> = {
  grandma: "left",
  girl: "center",
  man: "right",
};

export function EthirPuthirArt() {
  return (
    <span className="kk-art ep-art" aria-hidden>
      <img className="ep-layer" src={`${DIR}/base.webp`} alt="" />
      {PEOPLE.map((p) => (
        <span
          key={p.id}
          className={`ep-window ep-window--${p.id}`}
          style={{
            maskImage: `url(${DIR}/window-${WINDOW[p.id]}.png)`,
            WebkitMaskImage: `url(${DIR}/window-${WINDOW[p.id]}.png)`,
          }}
        >
          <img
            className={`ep-layer ep-person ep-person--${p.id}`}
            src={`${DIR}/${p.id}.webp`}
            alt=""
          />
        </span>
      ))}
      <img className="ep-layer" src={`${DIR}/boy-head.webp`} alt="" />
      {PEOPLE.map((p) => (
        <span key={p.id} className={`ep-bubble ep-bubble--${p.id}`} lang="ta">
          {p.line}
        </span>
      ))}
    </span>
  );
}
