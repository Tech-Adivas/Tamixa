import { useEffect } from "react";
import { MotionConfig } from "motion/react";
import { AdventureSection } from "./home/AdventureSection";
import { AlphabetPlayground } from "./home/AlphabetPlayground";
import { CultureSection } from "./home/CultureSection";
import { HeroSection } from "./home/HeroSection";
import { HomeNav } from "./home/HomeNav";
import { MotionPrefsProvider, useMotionPrefs } from "./home/motionPrefs";
import { HomeFooter, ParentSection } from "./home/ParentsAndFooter";
import { SongSection } from "./home/SongSection";
import { StorySection } from "./home/StorySection";
import { TreasureLibrary } from "./home/TreasureLibrary";
import "./home/home.css";

function HomeShell() {
  const { paused, reduced } = useMotionPrefs();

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
      <div className={`tx-home${paused ? " is-paused" : ""}`}>
        <a href="#main" className="tx-skip">
          Skip to content
        </a>
        <HomeNav />
        <main id="main">
          <HeroSection />
          <AdventureSection />
          <TreasureLibrary />
          <StorySection />
          <SongSection />
          <AlphabetPlayground />
          <CultureSection />
          <ParentSection />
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
