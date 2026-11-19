import { useEffect, useRef } from "react";
import { MotionConfig } from "motion/react";
import { FamilyBand, HomeFooter } from "./home/HomeFooter";
import { HeroSection } from "./home/HeroSection";
import { WelcomeSection } from "./home/WelcomeSection";
import { HomeNav } from "./home/HomeNav";
import { MotionPrefsProvider, useMotionPrefs } from "./home/MotionPrefsProvider";
import { AboutSection } from "./home/AboutSection";
import { AppSection } from "./home/AppSection";
import { ScriptSection } from "./home/ScriptSection";
import { TraditionsSection } from "./home/TraditionsSection";
import "./home/home.css";

function HomeShell() {
  const { paused, reduced } = useMotionPrefs();
  const shellRef = useRef<HTMLDivElement>(null);

  // Pause each section's looping CSS animations while it is off-screen.
  useEffect(() => {
    const shell = shellRef.current;
    if (!shell || typeof IntersectionObserver === "undefined") return;
    const io = new IntersectionObserver(
      (entries) => entries.forEach((e) => e.target.classList.toggle("is-offscreen", !e.isIntersecting)),
      { rootMargin: "200px 0px" },
    );
    shell.querySelectorAll("main > section, .tx-footer").forEach((el) => io.observe(el));
    return () => io.disconnect();
  }, []);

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
      <div ref={shellRef} className={`tx-home${paused ? " is-paused" : ""}`}>
        <a href="#main" className="tx-skip">
          Skip to content
        </a>
        <HomeNav />
        <main id="main">
          <WelcomeSection />
          <HeroSection />
          <AppSection />
          <AboutSection />
          <TraditionsSection />
          <ScriptSection />
          <FamilyBand />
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
