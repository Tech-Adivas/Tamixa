/**
 * Kid-experience shell: themed sky / heritage background, the site's one top bar (the same on every page),
 * the app's tabs in a bottom bar on phones, toast host.
 * Tabs: Home, Fun & Learn, Profile (Categories opens from the Family circle on the library home).
 */
import { SiteNav } from "../components/SiteNav";
import { useEffect, type ReactNode } from "react";
import { NavLink } from "react-router-dom";
import "./kid.css";
import { Common, useLanguage } from "./i18n";
import { useAppearance, useTheme } from "./theme";
import { refreshRewardSummary } from "./rewards";
import { KidPaths } from "./paths";
import { isHiddenPath } from "./hidden";
import { ToastHost } from "./ui";
import { Icons } from "./icons";

const tabs = [
  { to: KidPaths.home, label: Common.home, Icon: Icons.Home },
  { to: KidPaths.funAndLearn, label: Common.funAndLearn, Icon: Icons.Sparkle },
  { to: KidPaths.profile, label: Common.profile, Icon: Icons.Person },
].filter((t) => !isHiddenPath(t.to));

function NavItems({ activeTab }: { activeTab?: string }) {
  return (
    <>
      {tabs.map(({ to, label, Icon }) => (
        <NavLink
          key={to}
          to={to}
          end={to === KidPaths.home}
          className={({ isActive }) => `k-navitem ${isActive || activeTab === to ? "k-navitem--active" : ""}`}
          aria-current={activeTab === to ? "page" : undefined}
        >
          <span className="k-navbubble">
            <Icon />
          </span>
          <span className="k-navlabel">{label()}</span>
        </NavLink>
      ))}
    </>
  );
}

/**
 * `activeTab` highlights a tab for pages that are not under it in the URL (the parent pages: Stories under Home,
 * the rest under Profile, where they are listed).
 */
export function KidShell({ children, fullScreen = false, activeTab }: { children: ReactNode; fullScreen?: boolean; activeTab?: string }) {
  const lang = useLanguage(); // re-render everything on language change
  const { mode } = useTheme();
  const appearance = useAppearance();

  useEffect(() => {
    void refreshRewardSummary();
  }, []);

  return (
    <div className="kid-app" data-kid-theme={mode} data-appearance={appearance} lang={lang} key={lang}>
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
        <main id="kid-main" className={`k-main ${fullScreen ? "k-main--full" : ""}`}>
          {/* The site's top bar, above every page except full-screen games and players. */}
          {!fullScreen ? <SiteNav /> : null}
          {children}
        </main>
      </div>
      {!fullScreen ? (
        <nav className="k-bottombar" aria-label="Main">
          <NavItems activeTab={activeTab} />
        </nav>
      ) : null}
      <ToastHost />
    </div>
  );
}
