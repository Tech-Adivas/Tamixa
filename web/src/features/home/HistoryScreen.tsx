/**
 * Listening History — port of mobile `ListeningHistoryScreen`: the most recent playback positions
 * (`GET /playback/recent?enriched=true`), each resuming the story where it was left.
 */
import { useNavigate } from "react-router-dom";
import { apiJson, type PlaybackPositionEnriched } from "../../lib/api";
import { Common } from "../../kid/i18n";
import { EmptyState, ErrorState, Page, ScreenHeader, Skeleton } from "../../kid/ui";
import { Icons } from "../../kid/icons";
import { StoryRow } from "./common";
import { splitMinutesSeconds, StoryLinks } from "./homeLogic";
import { S } from "./strings";
import { useAsync } from "./useAsync";
import "./home.css";

/** Mobile `TamixaConstants.RECENT_PLAYBACK_LIMIT`. */
const RECENT_PLAYBACK_LIMIT = 10;

async function loadHistory(): Promise<PlaybackPositionEnriched[]> {
  // apiJson (not getRecentPlayback) so a failure shows the error state instead of an empty list.
  const list = await apiJson<PlaybackPositionEnriched[]>(`/playback/recent?limit=${RECENT_PLAYBACK_LIMIT}&enriched=true`);
  return Array.isArray(list) ? list : [];
}

export default function HistoryScreen() {
  const navigate = useNavigate();
  const state = useAsync(loadHistory, "listening-history", "history");
  const items = state.data ?? [];

  return (
    <Page>
      <div className="hm-narrow">
        <ScreenHeader title={S.listeningHistory()} />
        {state.loading && !state.data ? (
          <div className="hm-list" aria-busy="true" aria-label={Common.loading()}>
            {[0, 1, 2].map((i) => (
              <Skeleton key={i} height={80} style={{ borderRadius: 24 }} />
            ))}
          </div>
        ) : state.error && !state.data ? (
          <ErrorState onRetry={state.reload} />
        ) : items.length === 0 ? (
          <EmptyState
            emoji="🎧"
            text={
              <>
                {S.noListeningHistoryYet()}
                <span className="hm-state-hint" style={{ display: "block" }}>
                  {S.noListeningHistoryHint()}
                </span>
              </>
            }
          />
        ) : (
          <div className="hm-list">
            {items.map((item) => {
              const { min, sec } = splitMinutesSeconds(item.positionSeconds);
              const title = item.title?.trim() || `#${item.storyId}`;
              const open = () => navigate(StoryLinks.resume(item.storyId, item.storySource));
              return (
                <StoryRow
                  key={`${item.storyId}-${item.storySource}`}
                  title={title}
                  meta={S.continueFrom(min, sec)}
                  cover={item.coverImageUrl}
                  openLabel={S.play()}
                  onOpen={open}
                  trailing={
                    <button type="button" className="hm-playbubble hm-playbubble--small" style={{ border: 0, cursor: "var(--cursor-point)" }} aria-label={`${S.play()}: ${title}`} onClick={open}>
                      <Icons.Play size={22} />
                    </button>
                  }
                />
              );
            })}
          </div>
        )}
      </div>
    </Page>
  );
}
