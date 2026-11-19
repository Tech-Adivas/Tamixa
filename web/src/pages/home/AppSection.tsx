import type { LucideIcon } from "lucide-react";
import {
  Award,
  BookOpen,
  Brain,
  Calculator,
  Check,
  Drama,
  Gamepad2,
  Headphones,
  Lock,
  Mic,
  Music,
  Puzzle,
  Scissors,
  Search,
  ShieldCheck,
  Sparkles,
  Sun,
  UserRound,
} from "lucide-react";
import { Reveal, SectionHead } from "./SectionUi";

/**
 * The Tamixa mobile app: what is in it today, for parents deciding whether to install it.
 * Every line here describes a feature that exists in the app; keep it that way when editing.
 */

type Card = { Icon: LucideIcon; tamil: string; title: string; text: string; tag?: string };

const LANGUAGES = [
  { label: "தமிழ்", lang: "ta" },
  { label: "English", lang: "en" },
  { label: "हिन्दी", lang: "hi" },
  { label: "తెలుగు", lang: "te" },
  { label: "ಕನ್ನಡ", lang: "kn" },
  { label: "മലയാളം", lang: "ml" },
] as const;

const STEPS = [
  { tamil: "பெற்றோர் கணக்கு", title: "A parent signs up", text: "With a phone number, an email code, or email and password. Only a parent or guardian can create the account." },
  { tamil: "மொழியைத் தேர்ந்தெடுங்கள்", title: "Pick a language", text: "A short welcome tour shows what's inside, and you can skip it." },
  { tamil: "கேள், விளையாடு, வளர்", title: "Listen, play and grow", text: "Children earn stars and coins, build listening streaks and collect badges." },
] as const;

const FEATURES: Card[] = [
  { Icon: BookOpen, tamil: "கதைகள்", title: "Stories", text: "Narrated moral tales, interactive stories where children answer by tapping or by speaking, and quizzes after each story. Filter by age: 5–6, 7–8 and 9–10." },
  { Icon: Drama, tamil: "கதையில் விளையாடு", title: "Play the story", text: "Your child becomes a character and makes choices, with small activities on the way: mazes, jigsaws, memory, counting, matching and logic puzzles." },
  { Icon: Sparkles, tamil: "புதிய கதை", title: "Make a new story", text: "Choose a theme such as Adventure, Animals, Space or Festivals, add your child's name and an idea, and Tamixa writes a new Tamil story. Bedtime mode keeps it calm." },
  { Icon: Music, tamil: "பாடல்கள்", title: "Rhymes", text: "Rhymes with lyrics and narration to sing along to." },
  { Icon: Headphones, tamil: "குழந்தைகளுக்கான ஒலி இயக்கி", title: "A player made for children", text: "Play, pause and skip, change the speed, set a sleep timer of 5 to 30 minutes, and download stories to the phone." },
  { Icon: Mic, tamil: "உங்கள் குரலில் கதை", title: "Your voice, your story", text: "Record a parent's voice and stories can be narrated in it. Your consent is recorded first.", tag: "Premium" },
];

const GAMES: Card[] = [
  { Icon: Search, tamil: "சொல் வேட்டை", title: "Word Detective", text: "Word search in Tamil or English: 10 themes, 12 levels each, and four ways to play, including riddles and pictures." },
  { Icon: Calculator, tamil: "மணிச்சட்டக் கணக்கு", title: "Abacus Speed Maths", text: "Learn the soroban over 20 levels of adding, subtracting, multiplying and dividing, plus Time Attack and a Daily Challenge." },
  { Icon: Puzzle, tamil: "தங்கிராம்", title: "Tangram", text: "61 puzzles: fit the seven pieces into each shape." },
  { Icon: Brain, tamil: "நினைவுப் பொருத்தம்", title: "Memory Match", text: "20 levels of picture pairs across 12 themes, with hints and up to three stars." },
  { Icon: Mic, tamil: "பாடல் பிடிப்பு", title: "Rhymes Catcher", text: "Sing the rhyme into the phone and Tamixa tells you how well you did, with help after a few tries." },
];

const DAILY: Card[] = [
  { Icon: Sun, tamil: "இன்று தமிக்ஸாவில்", title: "Something new every day", text: "A Thirukkural and a traditional Tamil proverb, never written by AI, with riddles, tongue twisters, a word of the day and brain teasers." },
  { Icon: Scissors, tamil: "கைவினை", title: "Crafts", text: "Six step-by-step crafts, from a jumping paper frog to a cardboard robot, and a gallery for what your child makes." },
  { Icon: Award, tamil: "முன்னேற்றம்", title: "Progress", text: "Listening streaks, stars and badges, reading level, new words learned, and joining a class with a teacher's code." },
];

const SAFETY = [
  "No ads anywhere in the app.",
  "Only a parent or guardian can create the account.",
  "Download a copy of your data, or delete the account, at any time from Settings.",
  "See the consent you have given, and when.",
  "The app's own usage records keep IDs only, never photos or children's details.",
  "Crisis help for families: Indian helplines such as Cyber Crime 1930, and steps to take after an online scam.",
] as const;

const FREE = ["Stories, rhymes and all five games", "Daily discoveries and crafts", "A limited number of new AI stories"] as const;
const PREMIUM = ["Everything in Free", "Unlimited new stories", "Your own voice as the narrator", "A talking storyteller avatar"] as const;

const FAQ = [
  { q: "What ages is Tamixa for?", a: "Children aged 5 to 10. Some games, such as Word Detective, also suit younger children." },
  { q: "Which languages does it use?", a: "The app works in Tamil, English, Hindi, Telugu, Kannada and Malayalam. New AI-made stories are in Tamil." },
  { q: "Does it work offline?", a: "Downloaded stories play offline, and rewards earned offline are saved until you reconnect. Most other features need the internet." },
  { q: "What happens to our photos and voice?", a: "They are used only for the features you turn on: the storyteller avatar, your narrator voice and your child's character in Play the story. Some of this is done by AI services, and your consent for your voice is recorded first." },
  { q: "Can I cancel Premium?", a: "Yes. Payment opens in your browser, and you can cancel or manage your plan at any time." },
] as const;

function CardGrid({ items, className }: { items: Card[]; className: string }) {
  return (
    <ul className={`tx-app-cards ${className}`}>
      {items.map(({ Icon, tamil, title, text, tag }, i) => (
        <Reveal as="li" key={title} className="tx-app-card" delay={(i % 3) * 0.06}>
          <span className="tx-app-icon" aria-hidden>
            <Icon size={22} />
          </span>
          <h4 className="tx-app-card-title">
            <span lang="ta">{tamil}</span>
            {title}
            {tag && <span className="tx-app-tag">{tag}</span>}
          </h4>
          <p>{text}</p>
        </Reveal>
      ))}
    </ul>
  );
}

function SubHead({ tamil, title, Icon }: { tamil: string; title: string; Icon: LucideIcon }) {
  return (
    <h3 className="tx-app-subhead">
      <Icon size={22} aria-hidden />
      <span>
        <span lang="ta">{tamil}</span>
        {title}
      </span>
    </h3>
  );
}

export function AppSection() {
  return (
    <section id="app" className="tx-section tx-app" aria-labelledby="tx-app-title">
      <SectionHead
        id="tx-app-title"
        eyebrow="The Tamixa app"
        tamil="கேள் · கற்றுக் கொள் · ஒளிர்"
        title="Listen · Learn · Shine"
        sub="Stories, rhymes, games and daily discoveries rooted in Tamil culture, made for children aged 5 to 10, with parents in control."
      />

      <div className="tx-app-intro">
        <Reveal className="tx-app-intro-card">
          <img className="tx-app-mascot" src="/app-mascot.webp" alt="" width={600} height={600} loading="lazy" decoding="async" />
          <div className="tx-app-intro-text">
            <p className="tx-app-lead">
              <span lang="ta">உங்கள் மொழியில் கற்கும் மகிழ்ச்சி.</span>
              The joy of learning in your own language.
            </p>
            <p className="tx-app-langs-label">Available in six languages</p>
            <ul className="tx-app-langs" aria-label="Languages">
              {LANGUAGES.map((l) => (
                <li key={l.lang} lang={l.lang}>
                  {l.label}
                </li>
              ))}
            </ul>
          </div>
        </Reveal>

        <ol className="tx-app-steps" aria-label="How it works">
          {STEPS.map((s, i) => (
            <Reveal as="li" key={s.title} className="tx-app-step" delay={i * 0.06}>
              <span className="tx-app-step-num" aria-hidden>
                {i + 1}
              </span>
              <span>
                <span className="tx-app-step-ta" lang="ta">
                  {s.tamil}
                </span>
                <strong>{s.title}</strong>
                <span className="tx-app-step-text">{s.text}</span>
              </span>
            </Reveal>
          ))}
        </ol>
      </div>

      <SubHead tamil="செயலியில் என்ன இருக்கிறது" title="What's inside" Icon={BookOpen} />
      <CardGrid items={FEATURES} className="tx-app-cards--three" />

      <SubHead tamil="விளையாட்டுகள்" title="Games" Icon={Gamepad2} />
      <p className="tx-app-note">All games share one reward system of stars and coins. Rewards earned offline are kept until the phone reconnects.</p>
      <CardGrid items={GAMES} className="tx-app-cards--games" />

      <SubHead tamil="ஒவ்வொரு நாளும்" title="Every day" Icon={Sun} />
      <CardGrid items={DAILY} className="tx-app-cards--three" />

      <div className="tx-app-parents">
        <Reveal className="tx-app-panel">
          <SubHead tamil="பெற்றோருக்கு" title="Safety and control" Icon={ShieldCheck} />
          <ul className="tx-app-checks">
            {SAFETY.map((s) => (
              <li key={s}>
                <Check size={18} aria-hidden />
                {s}
              </li>
            ))}
          </ul>
        </Reveal>

        <Reveal className="tx-app-panel" delay={0.06}>
          <SubHead tamil="திட்டங்கள்" title="Plans" Icon={UserRound} />
          <div className="tx-app-plans">
            <div className="tx-app-plan">
              <p className="tx-app-plan-name">Free</p>
              <ul className="tx-app-checks">
                {FREE.map((s) => (
                  <li key={s}>
                    <Check size={18} aria-hidden />
                    {s}
                  </li>
                ))}
              </ul>
            </div>
            <div className="tx-app-plan tx-app-plan--premium">
              <p className="tx-app-plan-name">
                Premium <Lock size={15} aria-hidden />
              </p>
              <ul className="tx-app-checks">
                {PREMIUM.map((s) => (
                  <li key={s}>
                    <Check size={18} aria-hidden />
                    {s}
                  </li>
                ))}
              </ul>
            </div>
          </div>
          <p className="tx-app-note tx-app-note--left">Monthly plan. Payment opens in your browser, and you can cancel any time.</p>
        </Reveal>
      </div>

      <SubHead tamil="அடிக்கடி கேட்கப்படும் கேள்விகள்" title="Questions parents ask" Icon={Sparkles} />
      <Reveal className="tx-app-faq">
        {FAQ.map(({ q, a }) => (
          <details key={q}>
            <summary>{q}</summary>
            <p>{a}</p>
          </details>
        ))}
      </Reveal>
    </section>
  );
}
