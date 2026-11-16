/**
 * Kid-experience shell: themed sky / heritage background, bottom bar on phones (side rail on desktop), toast host.
 * Mirrors mobile `TamixaBottomBar` tabs: Home, Categories, Fun & Learn, Profile.
 */
import { useEffect, type ReactNode } from "react";
import { NavLink } from "react-router-dom";
import "./kid.css";
import { Common, useLanguage } from "./i18n";
import { useTheme } from "./theme";
import { refreshRewardSummary } from "./rewards";
import { KidPaths } from "./paths";
import { ToastHost } from "./ui";
import { Icons } from "./icons";

const tabs = [
  { to: KidPaths.home, label: Common.home, Icon: Icons.Home },
  { to: KidPaths.categories, label: Common.categories, Icon: Icons.Grid },
  { to: KidPaths.funAndLearn, label: Common.funAndLearn, Icon: Icons.Sparkle },
  { to: KidPaths.profile, label: Common.profile, Icon: Icons.Person },
];

function NavItems() {
  return (
    <>
      {tabs.map(({ to, label, Icon }) => (
        <NavLink key={to} to={to} end={to === KidPaths.home} className={({ isActive }) => `k-navitem ${isActive ? "k-navitem--active" : ""}`}>
          <span className="k-navbubble">
            <Icon />
          </span>
          <span className="k-navlabel">{label()}</span>
        </NavLink>
      ))}
    </>
  );
}

export function KidShell({ children, fullScreen = false }: { children: ReactNode; fullScreen?: boolean }) {
  const lang = useLanguage(); // re-render everything on language change
  const { mode, assets } = useTheme();

  useEffect(() => {
    void refreshRewardSummary();
  }, []);

  return (
    <div className="kid-app" data-kid-theme={mode} lang={lang} key={lang}>
      <div className="k-bg" aria-hidden>
        {mode === "modern" ? (
          <>
            <span className="k-cloud" style={{ top: "6%", left: "-6%", width: 280, height: 90 }} />
            <span className="k-cloud" style={{ top: "38%", right: "-8%", width: 320, height: 100 }} />
            <span className="k-cloud" style={{ top: "72%", left: "8%", width: 240, height: 80 }} />
          </>
        ) : null}
      </div>
      <a href="#kid-main" className="skip-to-content">
        Skip to main content
      </a>
      <div className="k-shell">
        {!fullScreen ? (
          <nav className="k-rail" aria-label="Main">
            <img className="k-rail-logo" src={assets.logo} alt="Tamixa" />
            <NavItems />
          </nav>
        ) : null}
        <main id="kid-main" className={`k-main ${fullScreen ? "k-main--full" : ""}`}>
          {children}
        </main>
      </div>
      {!fullScreen ? (
        <nav className="k-bottombar" aria-label="Main">
          <NavItems />
        </nav>
      ) : null}
      <ToastHost />
    </div>
  );
}
