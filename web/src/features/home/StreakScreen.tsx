/**
 * Reading streak — port of mobile `StreakScreen`: current streak, best streak and last listened date of the
 * family's first child (`GET /reading-streaks/{childId}`). No child / no streak yet → friendly empty state.
 */
import { useNavigate } from "react-router-dom";
import { Common } from "../../kid/i18n";
import { EmptyState, ErrorState, Page, PrimaryButton, ScreenHeader, Skeleton } from "../../kid/ui";
import { fetchFirstChildId, fetchReadingStreak, type ReadingStreak } from "./api";
import { FlameIcon } from "./common";
import { StoryLinks } from "./homeLogic";
import { S } from "./strings";
import { useAsync } from "./useAsync";
import "./home.css";

async function loadStreak(): Promise<ReadingStreak | null> {
  const childId = await fetchFirstChildId();
  return childId != null ? fetchReadingStreak(childId) : null;
}

export default function StreakScreen() {
  const navigate = useNavigate();
  const state = useAsync(loadStreak, "reading-streak", "streak");
  const streak = state.data;
  const active = streak ? (streak.isActive ?? streak.active ?? false) : false;

  return (
    <Page>
      <div className="hm-narrow">
        <ScreenHeader title={S.readingStreakTitle()} />
        {state.loading && streak == null ? (
          <div className="hm-list" aria-busy="true" aria-label={Common.loading()}>
            <Skeleton height={200} style={{ borderRadius: 24 }} />
            <Skeleton height={56} style={{ borderRadius: 24 }} />
          </div>
        ) : state.error && streak == null ? (
          <ErrorState onRetry={state.reload} />
        ) : streak == null ? (
          <EmptyState emoji="🔥" text={S.streakNoDataYet()} action={<PrimaryButton onClick={() => navigate(StoryLinks.tales)}>{S.stories()}</PrimaryButton>} />
        ) : (
          <div className="hm-list">
            <section className="k-card hm-streak-hero" aria-label={S.readingStreakTitle()}>
              <span className={`hm-streak-flame ${active ? "" : "hm-streak-flame--off"}`}>
                <FlameIcon size={56} />
              </span>
              <span className="hm-streak-num">{streak.currentStreak}</span>
              <span className="hm-streak-sub">{S.streakLengthSubtitle(streak.currentStreak)}</span>
              {active ? <span className="k-chip k-chip--selected">{S.streakStatusActive()}</span> : null}
            </section>
            <div className="k-card hm-kv">
              <span className="hm-kv-label">{S.streakBestLabel()}</span>
              <span className="hm-kv-value">{S.streakBestDays(streak.longestStreak)}</span>
            </div>
            {streak.lastReadAt ? (
              <div className="k-card hm-kv">
                <span className="hm-kv-label">{S.streakLastReadLabel()}</span>
                <span className="hm-kv-value">{formatDate(streak.lastReadAt)}</span>
              </div>
            ) : null}
          </div>
        )}
      </div>
    </Page>
  );
}

/** Mobile shows the date part only; the web shows it in the user's locale (falls back to YYYY-MM-DD). */
function formatDate(iso: string): string {
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return iso.slice(0, 10);
  return d.toLocaleDateString(document.documentElement.lang || undefined, { year: "numeric", month: "short", day: "numeric" });
}
