/**
 * About Us page (/about). The film of the five Tamil landscapes (ஐந்திணை) stays behind the whole page and moves
 * with the scroll, while the page tells everything Tamixa has:
 *
 * 1. Opening: "About Tamixa" climbs out from behind the near rocks of the film's first moment (held still).
 * 2. Who we are: a short introduction and three facts.
 * 3. One land per group of features (the lands are not named on the page), in the film's order: குறிஞ்சி → Stories, முல்லை → Learning & life skills,
 *    மருதம் → Games & puzzles, நெய்தல் → Family, voice & avatar, பாலை → For parents & safety, then Coming next.
 *    While a land's section crosses the middle of the screen, the film flies through that land.
 *
 * Film: public/about/five-lands-4k.mp4 on computers, five-lands-1080.mp4 on phones (8.5 s, ends on பாலை).
 * The feature list follows what is built (mobile screens, web pages, docs/FEATURES_IMPLEMENTED.md); what is not
 * built yet (the Marutham open-world game, Family Circle, the talking avatar) is only under "Coming next".
 * Under reduced motion the film does not move: each land's still picture (public/about/<land>.webp) is shown.
 */
import { useEffect, useRef, useState } from "react";
import { Link } from "react-router-dom";
import {
  motion,
  useReducedMotion,
  useScroll,
  useTransform,
} from "motion/react";
import {
  ArrowDown,
  ArrowRight,
  Award,
  BookOpen,
  Calculator,
  CircleHelp,
  CircleUserRound,
  ClipboardCheck,
  Drama,
  Gamepad2,
  Globe,
  GraduationCap,
  Headphones,
  LayoutDashboard,
  LayoutGrid,
  LifeBuoy,
  Lightbulb,
  Mic,
  Moon,
  Music,
  Palette,
  PenLine,
  Radar,
  School,
  Search,
  Shapes,
  ShieldCheck,
  Signpost,
  Sprout,
  Sun,
  Users,
  Video,
  WandSparkles,
  Waves,
  type LucideIcon,
  Languages,
  MonitorSmartphone,
} from "lucide-react";
import { MaruthamNav } from "./MaruthamNav";
import "./maruthamHome.css";
import "./about.css";

/** The film in 4K for computer screens; phones (which can't show 4K) get the lighter 1080p copy. */
const FILM_4K = "/about/five-lands-4k.mp4";
const FILM_HD = "/about/five-lands-1080.mp4";
const pickFilm = () =>
  typeof window !== "undefined" &&
  window.matchMedia?.("(min-width: 1000px)").matches
    ? FILM_4K
    : FILM_HD;
const FILM_END = 8.45;

type Land = {
  id: string;
  ta: string;
  en: string;
  kind: string;
  /** The classical description: "the X and the places around it". */
  line: string;
  /** When the land is on screen (seconds of the film). */
  from: number;
  to: number;
};

const LANDS: Land[] = [
  {
    id: "kurinji",
    ta: "குறிஞ்சி",
    en: "Kurinji",
    kind: "Mountains",
    line: "மலையும் மலை சார்ந்த இடமும்",
    from: 0.5,
    to: 2.55,
  },
  {
    id: "mullai",
    ta: "முல்லை",
    en: "Mullai",
    kind: "Forests",
    line: "காடும் காடு சார்ந்த இடமும்",
    from: 2.55,
    to: 3.6,
  },
  {
    id: "marutham",
    ta: "மருதம்",
    en: "Marutham",
    kind: "Fields",
    line: "வயலும் வயல் சார்ந்த இடமும்",
    from: 3.6,
    to: 5,
  },
  {
    id: "neithal",
    ta: "நெய்தல்",
    en: "Neithal",
    kind: "Seashore",
    line: "கடலும் கடல் சார்ந்த இடமும்",
    from: 5,
    to: 6.9,
  },
  {
    id: "paalai",
    ta: "பாலை",
    en: "Paalai",
    kind: "Dry lands",
    line: "சுரமும் சுரம் சார்ந்த இடமும்",
    from: 6.9,
    to: 8.45,
  },
];

type Where = "App" | "Web";
type Feature = {
  title: string;
  text: string;
  Icon: LucideIcon;
  where: Where[];
  to?: string;
};
type Group = { id: string; title: string; ta: string; features: Feature[] };

const BOTH: Where[] = ["App", "Web"];

/** What Tamixa has today (App = the mobile app, Web = this website). */
const GROUPS: Group[] = [
  {
    id: "stories",
    title: "Stories",
    ta: "கதைகள்",
    features: [
      {
        title: "Story library",
        text: "Narrated stories by category, with search, favourites and your listening history.",
        Icon: BookOpen,
        where: BOTH,
      },
      {
        title: "Ethir Puthir",
        text: "One event told by different characters — then you decide what really happened.",
        Icon: Drama,
        where: BOTH,
        to: "/stories/ethir-puthir",
      },
      {
        title: "Solliyadi",
        text: "Be the hero and choose what happens next; every choice leads to its own ending.",
        Icon: Signpost,
        where: BOTH,
        to: "/stories/solliyadi",
      },
      {
        title: "Kadhaiyodu Vilaiyadu",
        text: "After each scene, try a real-life task from the story — like filling in a bank form.",
        Icon: ClipboardCheck,
        where: BOTH,
        to: "/stories/kadhaiyodu-vilaiyadu",
      },
      {
        title: "Kathai Kelu",
        text: "Sit back and listen: magical tales told as one long story, a picture for every scene.",
        Icon: Headphones,
        where: BOTH,
        to: "/stories/kathai-kelu",
      },
      {
        title: "Ethirneechal",
        text: "True stories of people who swam against the tide, read aloud with pictures.",
        Icon: Waves,
        where: ["Web"],
        to: "/stories/ethirneechal",
      },
      {
        title: "AI story maker",
        text: "Type a small idea and get a new Tamil story made just for your child.",
        Icon: WandSparkles,
        where: ["App"],
      },
      {
        title: "Rhymes",
        text: "Sing along to rhymes and play the Rhyme Catcher game.",
        Icon: Music,
        where: ["App"],
      },
      {
        title: "Story quiz",
        text: "A few questions after a story to see what stayed with you.",
        Icon: CircleHelp,
        where: BOTH,
      },
      {
        title: "Listen your way",
        text: "Carry on where you stopped, rate stories, and listen with soft background sounds.",
        Icon: Headphones,
        where: BOTH,
      },
    ],
  },
  {
    id: "learning",
    title: "Learning & life skills",
    ta: "கற்றல்",
    features: [
      {
        title: "Daily Discovery",
        text: "A Thirukkural for the day, new things to discover, and a streak to keep going.",
        Icon: Sun,
        where: BOTH,
      },
      {
        title: "Did You Know",
        text: "Surprising fact cards, saved to your own My Discoveries.",
        Icon: Lightbulb,
        where: BOTH,
      },
      {
        title: "School lessons",
        text: "Classes 1–5: Tamil vowels and English letters to match, trace, say and complete.",
        Icon: GraduationCap,
        where: ["App"],
      },
      {
        title: "World globe quiz",
        text: "Spin the globe, pick a continent and answer its quiz.",
        Icon: Globe,
        where: BOTH,
      },
      {
        title: "Hands-on activities",
        text: "Follow a step-by-step tutorial, photograph what you made, keep it in My Creations.",
        Icon: Palette,
        where: BOTH,
      },
      {
        title: "Life Readiness",
        text: "A life-skills chart that grows from the choices your child makes in stories.",
        Icon: Radar,
        where: BOTH,
      },
      {
        title: "Reading level & badges",
        text: "Reading level, new words learnt, streaks and achievement badges.",
        Icon: Award,
        where: ["App"],
      },
      {
        title: "Notes & whiteboard",
        text: "Write notes and draw freely on a whiteboard.",
        Icon: PenLine,
        where: ["App"],
      },
    ],
  },
  {
    id: "games",
    title: "Games & puzzles",
    ta: "விளையாட்டு",
    features: [
      {
        title: "Memory Match",
        text: "Flip and match the pairs, level by level.",
        Icon: LayoutGrid,
        where: ["App"],
      },
      {
        title: "Tangram",
        text: "Fit the seven shapes together to make the picture.",
        Icon: Shapes,
        where: ["App"],
      },
      {
        title: "Word Detective",
        text: "Find the hidden words and hear how they are said.",
        Icon: Search,
        where: ["App"],
      },
      {
        title: "Abacus",
        text: "Learn the abacus with tutorials, levels and a daily challenge.",
        Icon: Calculator,
        where: ["App"],
      },
    ],
  },
  {
    id: "family",
    title: "Family, voice & avatar",
    ta: "குடும்பம்",
    features: [
      {
        title: "My Voice",
        text: "A parent records their voice (with consent) and stories are read in it.",
        Icon: Mic,
        where: BOTH,
      },
      {
        title: "Avatar",
        text: "Add a photo to make your own avatar.",
        Icon: CircleUserRound,
        where: BOTH,
      },
      {
        title: "My Family",
        text: "Your family's voice, avatar, moral stories and Play the Story in one place.",
        Icon: Users,
        where: ["App"],
      },
    ],
  },
  {
    id: "parents",
    title: "For parents & safety",
    ta: "பெற்றோருக்கு",
    features: [
      {
        title: "Parent dashboard",
        text: "Listening progress, consent history, data export and accessibility settings.",
        Icon: LayoutDashboard,
        where: BOTH,
      },
      {
        title: "Bedtime reminder",
        text: "A gentle reminder when it's time for the night's story.",
        Icon: Moon,
        where: ["App"],
      },
      {
        title: "Classroom",
        text: "Join your child's class in the app.",
        Icon: School,
        where: ["App"],
      },
      {
        title: "Safe AI stories",
        text: "Every AI-made story passes safety filters and moderation before it is read.",
        Icon: ShieldCheck,
        where: BOTH,
      },
      {
        title: "Crisis help",
        text: "Helplines and a calm step-by-step guide, always one tap away.",
        Icon: LifeBuoy,
        where: BOTH,
      },
    ],
  },
];

/** Being built — shown as coming, never as live; the ones with a page open their first look ("Preview"). */
const COMING: Feature[] = [
  {
    title: "Marutham — the open-world game",
    text: "Step into a Tamil village, talk to the farmer and bring water to every field.",
    Icon: Gamepad2,
    where: [],
    to: "/experience",
  },
  {
    title: "Family Circle",
    text: "Grandparents' stories, recorded, kept safe and passed on.",
    Icon: Sprout,
    where: [],
    to: "/family-circle",
  },
  {
    title: "Talking avatar",
    text: "Stories told by your own avatar, in your own voice.",
    Icon: Video,
    where: [],
  },
];

const LANGUAGES = ["தமிழ்", "English", "हिन्दी", "తెలుగు", "ಕನ್ನಡ", "മലയാളം"];

const EASE = [0.16, 1, 0.3, 1] as const;

/** The parts of the page and the stretch of film behind each (seconds), top to bottom. */
// The opening holds the film's first moment, so the mountain ridge cut from it (ridge.webp) lines up.
const OPENING = { id: "opening", from: 0, to: 0 };
const INTRO = { id: "intro", from: 0, to: 0.5 };
const COMING_ID = "coming";

/**
 * The film's moment for the page's scroll: the part crossing the middle of the screen, and how far through it.
 * Parts without film (Coming next) hold the last moment.
 */
function filmTime(
  parts: { el: HTMLElement | null; from: number; to: number }[],
) {
  const mid = window.innerHeight / 2;
  let t = 0;
  for (const p of parts) {
    if (!p.el) continue;
    const r = p.el.getBoundingClientRect();
    if (r.top > mid) break;
    const f = Math.min(1, Math.max(0, (mid - r.top) / Math.max(1, r.height)));
    t = p.from + f * (p.to - p.from);
  }
  return t;
}

const landAt = (t: number) =>
  LANDS.find((l) => t >= l.from && t < l.to + 0.06)?.id ?? null;

/** The film (or, under reduced motion, the land's still picture) fixed behind the page, moved by the scroll. */
function useFilm(reduced: boolean) {
  const video = useRef<HTMLVideoElement>(null);
  const parts = useRef<Record<string, HTMLElement | null>>({});
  const [land, setLand] = useState<string | null>(null);

  useEffect(() => {
    const v = video.current;
    // Some phones show no picture until the film has played once.
    v?.play()
      .then(() => v.pause())
      .catch(() => {});
    const order = () => [
      { el: parts.current[OPENING.id], ...OPENING },
      { el: parts.current[INTRO.id], ...INTRO },
      ...LANDS.map((l) => ({
        el: parts.current[l.id],
        from: l.from,
        to: l.to,
      })),
      { el: parts.current[COMING_ID], from: FILM_END, to: FILM_END },
    ];
    let now = 0;
    let shown: string | null = null;
    let raf = 0;
    const tick = () => {
      const target = filmTime(order());
      const gap = target - now;
      // Ease towards the scroll position, so a jumpy wheel still feels like a smooth flight.
      if (Math.abs(gap) > 0.002) {
        now += reduced ? gap : gap * 0.16;
        if (v && !reduced && !v.seeking && v.readyState >= 1)
          v.currentTime = Math.min(now, FILM_END);
      }
      const next = landAt(now);
      if (next !== shown) {
        shown = next;
        setLand(next);
      }
      raf = requestAnimationFrame(tick);
    };
    raf = requestAnimationFrame(tick);
    return () => cancelAnimationFrame(raf);
  }, [reduced]);

  const mark = (id: string) => (el: HTMLElement | null) => {
    parts.current[id] = el;
  };
  return { video, land, mark };
}

function FeatureCard({
  f,
  reduced,
  i,
}: {
  f: Feature;
  reduced: boolean;
  i: number;
}) {
  const body = (
    <>
      <span className="ab-feature-icon">
        <f.Icon size={22} aria-hidden />
      </span>
      <span className="ab-feature-title">{f.title}</span>
      <span className="ab-feature-text">{f.text}</span>
      {f.where.length > 0 && (
        <span className="ab-feature-where">
          {f.where.map((w) => (
            <span key={w} className={`ab-chip ab-chip--${w.toLowerCase()}`}>
              {w}
            </span>
          ))}
        </span>
      )}
      {f.to && (
        <span className="ab-feature-go">
          {f.where.length ? "Open" : "Preview"}{" "}
          <ArrowRight size={14} aria-hidden />
        </span>
      )}
    </>
  );
  return (
    <motion.li
      initial={reduced ? false : { opacity: 0, y: 34 }}
      whileInView={{ opacity: 1, y: 0 }}
      viewport={{ once: true, amount: 0.2 }}
      transition={{ duration: 0.65, delay: (i % 4) * 0.08, ease: EASE }}
    >
      {f.to ? (
        <Link to={f.to} className="ab-feature is-link">
          {body}
        </Link>
      ) : (
        <div className="ab-feature">{body}</div>
      )}
    </motion.li>
  );
}

export default function About() {
  const reduced = Boolean(useReducedMotion());
  const [film] = useState(pickFilm);
  const { video, land, mark } = useFilm(reduced);

  useEffect(() => {
    const prev = document.title;
    document.title = "Tamixa — About Us";
    return () => {
      document.title = prev;
    };
  }, []);

  const rise = (delay = 0) => ({
    initial: reduced ? false : { opacity: 0, y: 28 },
    whileInView: { opacity: 1, y: 0 },
    viewport: { once: true, amount: 0.3 },
    transition: { duration: 0.8, delay, ease: EASE },
  });
  const enter = (
    delay: number,
    from: Record<string, string | number> = { opacity: 0, y: 16 },
  ) =>
    reduced
      ? {}
      : {
          initial: from,
          animate: { opacity: 1, y: 0 },
          transition: { duration: 0.9, delay, ease: EASE },
        };

  const { scrollY } = useScroll();
  const ridgeOpacity = useTransform(scrollY, [0, 160], [1, 0]);

  const still = LANDS.find((l) => l.id === land)?.id;

  return (
    <div className="dh ab">
      {/* The film behind everything. */}
      <div className="ab-stage" aria-hidden>
        {reduced ? (
          <img
            className="ab-video"
            src={still ? `/about/${still}.webp` : "/about/start.webp"}
            alt=""
          />
        ) : (
          <div className="ab-zoom">
            <video
              ref={video}
              className="ab-video"
              src={film}
              poster="/about/start.webp"
              muted
              playsInline
              preload="auto"
              tabIndex={-1}
            />
          </div>
        )}
        <div className="ab-shade" />
      </div>

      {/* The near mountains, cut from the film's first moment: the title rises from behind them. */}
      {!reduced && (
        <motion.div
          className="ab-ridge"
          style={{ opacity: ridgeOpacity }}
          aria-hidden
        >
          {/* The near rocks, cut from the film's first moment; the title climbs out from behind them. The
              picture stays still while it does. Afterwards they melt into the film (the same picture), in case a
              screen shape lets them touch the title. */}
          <motion.img
            className="ab-video"
            src="/about/ridge.webp"
            alt=""
            initial={{ opacity: 1 }}
            animate={{ opacity: 0 }}
            transition={{ delay: 3.8, duration: 0.9, ease: "easeInOut" }}
          />
        </motion.div>
      )}

      <MaruthamNav />

      <main id="main" className="ab-main">
        {/* The opening. */}
        <section
          ref={mark(OPENING.id)}
          className="ab-hero"
          aria-labelledby="ab-title"
        >
          <div className="ab-hero-top">
            <motion.p
              className="ab-kicker"
              {...(reduced
                ? {}
                : {
                    initial: { opacity: 0, letterSpacing: "0.6em" },
                    animate: { opacity: 1, letterSpacing: "0.18em" },
                    transition: { duration: 1.4, delay: 0.3, ease: EASE },
                  })}
            >
              Our story
            </motion.p>
          </div>
          <motion.h1
            id="ab-title"
            className="ab-title"
            {...(reduced
              ? {}
              : {
                  initial: { y: "46vh", letterSpacing: "0.16em" },
                  animate: { y: 0, letterSpacing: "0.06em" },
                  // A slow, steady climb, so you see it come up over the ridge.
                  transition: {
                    duration: 3.4,
                    delay: 0.4,
                    ease: [0.33, 1, 0.68, 1],
                  },
                })}
          >
            About Tamixa
          </motion.h1>
          <div className="ab-hero-foot">
            <motion.span
              className="ab-rule"
              aria-hidden
              {...(reduced
                ? {}
                : {
                    initial: { scaleX: 0 },
                    animate: { scaleX: 1 },
                    transition: { duration: 1, delay: 2.3, ease: EASE },
                  })}
            />
            <motion.p className="ab-tagline" {...enter(2.5)}>
              Connecting Knowledge, Experiences, and Generations
            </motion.p>
            <motion.p className="ab-lede" lang="ta" {...enter(2.7)}>
              தமிழ் மண்ணின் கதைகள், விளையாட்டுகள், அறிவு — ஒவ்வொரு குழந்தைக்கும்.
            </motion.p>
            <motion.p className="ab-scroll" {...enter(3.3, { opacity: 0 })}>
              <ArrowDown size={16} aria-hidden /> Scroll to travel the five
              lands
            </motion.p>
          </div>
        </section>

        {/* Who we are. */}
        <section
          ref={mark(INTRO.id)}
          className="ab-part ab-intro"
          aria-labelledby="ab-story-title"
        >
          <div className="ab-panel">
            <div className="ab-intro-main">
              <motion.p className="ab-kicker" {...rise()}>
                Who we are
              </motion.p>
              <motion.h2
                id="ab-story-title"
                className="ab-story-title"
                {...rise(0.05)}
              >
                <span lang="ta">ஐந்து நிலங்கள். ஆயிரம் கதைகள்.</span>
                <span className="ab-story-title-en">
                  Five lands. A thousand stories.
                </span>
              </motion.h2>
              <motion.span
                className="ab-intro-line"
                aria-hidden
                {...rise(0.08)}
              />
              <motion.p className="ab-story-text" {...rise(0.1)}>
                Tamixa brings the stories, games and wisdom of the Tamil land to
                every child — told in their own language, played with their own
                hands, and shared with the people who love them. It lives in the
                Tamixa mobile app and here on the web.
              </motion.p>
              <motion.p className="ab-legend" {...rise(0.2)}>
                <span className="ab-chip ab-chip--app">App</span> in the Tamixa
                mobile app
                <span className="ab-chip ab-chip--web">Web</span> on this
                website
              </motion.p>
            </div>
            <motion.ul className="ab-facts" {...rise(0.15)}>
              <li>
                <span className="ab-fact-icon" aria-hidden>
                  <Users size={22} />
                </span>
                <span className="ab-fact-text">
                  <strong>For children &amp; families</strong>
                  <span>
                    Stories made for children, with a parent beside them
                  </span>
                </span>
              </li>
              <li>
                <span className="ab-fact-icon" aria-hidden>
                  <MonitorSmartphone size={22} />
                </span>
                <span className="ab-fact-text">
                  <strong>Mobile app &amp; web</strong>
                  <span>
                    Listen, play and learn on a phone, a tablet or a computer
                  </span>
                </span>
              </li>
              <li>
                <span className="ab-fact-icon" aria-hidden>
                  <Languages size={22} />
                </span>
                <span className="ab-fact-text">
                  <strong>Six languages</strong>
                  <span className="ab-langs">
                    {LANGUAGES.map((l) => (
                      <span key={l}>{l}</span>
                    ))}
                  </span>
                </span>
              </li>
            </motion.ul>
          </div>
        </section>

        {/* One land for each group of features. */}
        {LANDS.map((l, n) => {
          const g = GROUPS[n];
          return (
            <section
              key={l.id}
              ref={mark(l.id)}
              className="ab-part ab-land-part"
              aria-labelledby={`ab-${g.id}`}
            >
              <motion.h2
                id={`ab-${g.id}`}
                className="ab-group-title"
                {...rise(0.05)}
              >
                {g.title}
                <span lang="ta">{g.ta}</span>
              </motion.h2>
              <ul className="ab-feature-grid">
                {g.features.map((f, i) => (
                  <FeatureCard key={f.title} f={f} reduced={reduced} i={i} />
                ))}
              </ul>
            </section>
          );
        })}

        {/* What is being built. */}
        <section
          ref={mark(COMING_ID)}
          className="ab-part ab-coming"
          aria-labelledby="ab-coming"
        >
          <motion.h2 id="ab-coming" className="ab-group-title" {...rise()}>
            Coming next
            <span lang="ta">விரைவில்</span>
          </motion.h2>
          <ul className="ab-feature-grid">
            {COMING.map((f, i) => (
              <FeatureCard key={f.title} f={f} reduced={reduced} i={i} />
            ))}
          </ul>
        </section>
      </main>
    </div>
  );
}
