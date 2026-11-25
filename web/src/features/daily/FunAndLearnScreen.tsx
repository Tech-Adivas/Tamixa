/**
 * Fun & Learn tab — port of mobile `ShortContentScreen` as wired in `TamixaNavHost`: with Daily Discovery the screen
 * is just two tabs, Today (Daily Discovery) and Games; the old short-content list tabs are not shown.
 * Modern look: a wide page with no background picture, and "kinetic" glass cards (as on Categories): each
 * card's picture or emoji in a glowing ring of its own colour, laid out in an even grid.
 */
import { useRef, type KeyboardEvent } from "react";
import { useNavigate, useSearchParams } from "react-router-dom";
import { Common, getLanguage } from "../../kid/i18n";
import { KidPaths } from "../../kid/paths";
import { Page, ScreenHeader } from "../../kid/ui";
import DailyDiscovery from "./DailyDiscovery";
import GamesTab from "./GamesTab";
import { defaultContentLanguage } from "./content";
import { dailyStrings, GamesText } from "./strings";
import "./daily.css";

type Tab = "today" | "games";

export default function FunAndLearnScreen() {
  const navigate = useNavigate();
  const [params, setParams] = useSearchParams();
  const tab: Tab = params.get("tab") === "games" ? "games" : "today";
  const tabRefs = useRef<Record<Tab, HTMLButtonElement | null>>({ today: null, games: null });

  // Mobile: DailyStrings(if (prefLang == "ta") "ta" else "en").tab()
  const tabs: { id: Tab; label: string }[] = [
    { id: "today", label: dailyStrings(defaultContentLanguage(getLanguage())).tab() },
    { id: "games", label: GamesText.gamesTab() },
  ];

  const select = (id: Tab) => setParams(id === "today" ? {} : { tab: id }, { replace: true });

  const onKey = (e: KeyboardEvent<HTMLButtonElement>) => {
    if (e.key !== "ArrowLeft" && e.key !== "ArrowRight") return;
    e.preventDefault();
    const next: Tab = tab === "today" ? "games" : "today";
    select(next);
    tabRefs.current[next]?.focus();
  };

  return (
    <Page className="dl-page">
      <ScreenHeader title={Common.funAndLearn()} onBack={() => navigate(KidPaths.home)} />
      <div className="d-tabs" role="tablist" aria-label={Common.funAndLearn()}>
        {tabs.map((t) => (
          <button
            key={t.id}
            ref={(el) => {
              tabRefs.current[t.id] = el;
            }}
            type="button"
            role="tab"
            id={`fun-tab-${t.id}`}
            aria-selected={tab === t.id}
            aria-controls={`fun-panel-${t.id}`}
            tabIndex={tab === t.id ? 0 : -1}
            className="d-tab"
            onClick={() => select(t.id)}
            onKeyDown={onKey}
          >
            {t.label}
          </button>
        ))}
      </div>
      <div role="tabpanel" id={`fun-panel-${tab}`} aria-labelledby={`fun-tab-${tab}`}>
        {tab === "today" ? <DailyDiscovery /> : <GamesTab />}
      </div>
    </Page>
  );
}
