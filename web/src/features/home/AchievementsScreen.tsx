/**
 * Goals (achievements) — port of mobile `AchievementsScreen`: the family's story badges from `GET /achievements/me`,
 * earned ones ticked.
 */
import { Common } from "../../kid/i18n";
import { EmptyState, ErrorState, Page, ScreenHeader, Skeleton } from "../../kid/ui";
import { Icons } from "../../kid/icons";
import { fetchMyAchievements } from "./api";
import { S } from "./strings";
import { useAsync } from "./useAsync";
import "./home.css";

export default function AchievementsScreen() {
  const state = useAsync(fetchMyAchievements, "achievements-me", "achievements");
  const list = state.data ?? [];
  const earned = list.filter((a) => a.earned).length;

  return (
    <Page>
      <div className="hm-narrow">
        <ScreenHeader title={S.achievements()} subtitle={list.length > 0 ? `${earned} / ${list.length}` : undefined} />
        {state.loading && !state.data ? (
          <div className="hm-list" aria-busy="true" aria-label={Common.loading()}>
            {[0, 1, 2, 3].map((i) => (
              <Skeleton key={i} height={72} style={{ borderRadius: 24 }} />
            ))}
          </div>
        ) : state.error && !state.data ? (
          <ErrorState onRetry={state.reload} />
        ) : (
          <>
            <p className="hm-sub">{S.achievementsSubtitle()}</p>
            {list.length === 0 ? (
              <EmptyState emoji="🏆" text={S.achievementsSubtitle()} />
            ) : (
              <ul className="hm-list" style={{ listStyle: "none", margin: 0, padding: "0 0 16px" }}>
                {list.map((a) => (
                  <li key={a.type} className="k-card hm-ach">
                    <span className={`hm-ach-mark ${a.earned ? "hm-ach-mark--earned" : ""}`} aria-hidden>
                      <Icons.Check size={18} />
                    </span>
                    <div className="hm-ach-text">
                      <p className="hm-ach-name">
                        {a.name}
                        <span className="k-sr-only">{a.earned ? " ✓" : ""}</span>
                      </p>
                      {a.description ? <p className="hm-ach-desc">{a.description}</p> : null}
                    </div>
                  </li>
                ))}
              </ul>
            )}
          </>
        )}
      </div>
    </Page>
  );
}
