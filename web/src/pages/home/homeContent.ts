import type { LucideIcon } from "lucide-react";
import {
  Bird,
  Compass,
  FlaskConical,
  Leaf,
  Moon,
  PartyPopper,
  Rocket,
  Sparkles,
  Swords,
} from "lucide-react";

/**
 * Everything the public home page says about the Tamixa app.
 * Every line describes something the mobile app has today; keep it that way when editing.
 * Pictures are the app's own artwork, in /public/home-art.
 */

/** Cards in the curved row at the top of the page: the app's own artwork, each named after what it shows. */
export const HERO_CARDS = [
  { id: "stories", image: "/home-art/stories.webp", title: "Stories", position: "center 40%" },
  { id: "play", image: "/home-art/play-the-story.webp", title: "Kadhaiyodu Vilayaadu", position: "center 35%" },
  { id: "rhymes", image: "/home-art/rhymes-singing.webp", title: "Rhymes", position: "center 35%" },
  { id: "pov", image: "/home-art/point-of-view.webp", title: "Point of view", position: "center 40%" },
  { id: "voice", image: "/home-art/your-voice.webp", title: "Your voice", position: "center 40%" },
  { id: "learn", image: "/home-art/learn-with-tamixa.webp", title: "Learn with Tamixa", position: "center 30%" },
  { id: "avatar", image: "/home-art/storyteller.webp", title: "Storyteller", position: "center 35%" },
  { id: "library", image: "/home-art/story-library.webp", title: "Story library", position: "center 35%" },
];

export const AGE_BANDS = ["5–6", "7–8", "9–10"] as const;

/** The themes a parent can pick when making a new story in the app. */
export const THEMES: { label: string; Icon: LucideIcon }[] = [
  { label: "Adventure", Icon: Compass },
  { label: "Fantasy", Icon: Sparkles },
  { label: "Animals", Icon: Bird },
  { label: "Nature", Icon: Leaf },
  { label: "Space", Icon: Rocket },
  { label: "Bedtime", Icon: Moon },
  { label: "History & heroes", Icon: Swords },
  { label: "Festivals", Icon: PartyPopper },
  { label: "Science & discovery", Icon: FlaskConical },
];

