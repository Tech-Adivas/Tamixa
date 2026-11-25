/** "Things I've discovered" — port of mobile `MyDiscoveriesScreen.kt`: a calm visual grid, no counts to chase, no streaks. */
import { useEffect, useMemo, useState } from "react";
import { useNavigate } from "react-router-dom";
import { getLanguage } from "../../kid/i18n";
import { KidPaths } from "../../kid/paths";
import { useStore } from "../../kid/storage";
import { EmptyState, Page, ScreenHeader, Skeleton } from "../../kid/ui";
import { CATEGORY_EMOJI, resolve } from "./model";
import type { DiscoveryProfile } from "./repository";
import { LOCAL_ZONE, dayLabel } from "./rules";
import { discoveryRepository, discoveryStore } from "./services";
import { S } from "./strings";
import "./discovery.css";

function seenLabel(at: number): string {
  const l = dayLabel(at, Date.now(), LOCAL_ZONE);
  if (l.kind === "date") return S.seen(l.text);
  return S.seen(l.kind === "today" ? S.today() : S.yesterday());
}

export default function MyDiscoveriesScreen() {
  const navigate = useNavigate();
  const save = useStore(discoveryStore);
  const [profile, setProfile] = useState<DiscoveryProfile | null>(null);
  useEffect(() => {
    let active = true;
    void discoveryRepository.profile().then((p) => {
      if (active) setProfile(p);
    });
    return () => {
      active = false;
    };
  }, []);
  // `save` changes whenever the repository writes; re-read the list then.
  const items = useMemo(() => (profile && save ? discoveryRepository.myDiscoveries(profile.id) : []), [profile, save]);
  const lang = getLanguage();

  return (
    <Page>
      <ScreenHeader title={`📚 ${S.myDiscoveries()}`} subtitle={S.myDiscoveriesSubtitle()} />
      {!profile ? (
        <div className="dyk-grid" aria-busy="true">
          {[0, 1, 2, 3].map((i) => (
            <Skeleton key={i} height={190} />
          ))}
        </div>
      ) : items.length === 0 ? (
        <EmptyState emoji="✨" text={S.noDiscoveriesYet()} />
      ) : (
        <ul className="dyk-grid" style={{ listStyle: "none", margin: 0, padding: 0 }}>
          {items.map(({ history, discovery: d }) => {
            const title = resolve(d.title, lang);
            return (
              <li key={history.discoveryId} style={{ minWidth: 0 }}>
                <button type="button" className="k-card dyk-card" style={{ font: "inherit", textAlign: "left", cursor: "var(--cursor-point)" }} onClick={() => navigate(KidPaths.doYouKnow(d.id))}>
                  <span className="dyk-card-art" aria-hidden>
                    {d.illustration.emoji}
                  </span>
                  <span className="dyk-card-body">
                    <span className="dyk-card-title">{title}</span>
                    <span className="dyk-card-meta">
                      {CATEGORY_EMOJI[d.category] ?? "✨"} {S.category(d.category)}
                    </span>
                    {history.firstViewedAt != null ? <span className="dyk-card-meta">{seenLabel(history.firstViewedAt)}</span> : null}
                  </span>
                </button>
              </li>
            );
          })}
        </ul>
      )}
    </Page>
  );
}
