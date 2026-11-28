import { useEffect } from "react";
import { MotionConfig } from "motion/react";
import { BrowseBar } from "./home/BrowseBar";
import { FeaturedHero } from "./home/FeaturedHero";
import { HomeFooter, JoinBand } from "./home/HomeFooter";
import { SiteNav } from "../components/SiteNav";
import { NewSection } from "./home/NewSection";
import { MotionPrefsProvider, useMotionPrefs } from "./home/MotionPrefsProvider";
import { useAppearance } from "../kid/theme";
import "./home/home.css";

/** The public home page: a streaming-style showcase of the Tamixa app. */
function HomeShell() {
  const { paused, reduced } = useMotionPrefs();
  // Shared with the signed-in app: Light or Dark chosen in either place applies to both.
  const appearance = useAppearance();

  useEffect(() => {
    if (reduced) return;
    const root = document.documentElement;
    const previous = root.style.scrollBehavior;
    root.style.scrollBehavior = "smooth";
    return () => {
      root.style.scrollBehavior = previous;
    };
  }, [reduced]);

  return (
    <MotionConfig reducedMotion={reduced ? "always" : "user"}>
      <div className={`tx-home${paused ? " is-paused" : ""}`} data-appearance={appearance}>
        <a href="#main" className="tx-skip">
          Skip to content
        </a>
        {/* The site's one top bar (the home page's design). */}
        <SiteNav />
        <main id="main">
          <FeaturedHero />
          <BrowseBar />
          <NewSection />
          <JoinBand />
        </main>
        <HomeFooter />
      </div>
    </MotionConfig>
  );
}

export default function Home() {
  return (
    <MotionPrefsProvider>
      <HomeShell />
    </MotionPrefsProvider>
  );
}
