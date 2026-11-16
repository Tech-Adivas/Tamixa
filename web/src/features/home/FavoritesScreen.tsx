/**
 * Favorites — port of mobile `FavoritesScreen`: the family's favourite stories (`GET /favorites`) resolved to titles
 * and covers from the library and the parent's own stories, with a heart to remove each one.
 */
import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { getFavorites, getLibraryStories, getMyStories, removeFavorite } from "../../lib/api";
import { logger } from "../../lib/logger";
import { Common, getLanguage } from "../../kid/i18n";
import { EmptyState, ErrorState, Page, PrimaryButton, ScreenHeader, Skeleton } from "../../kid/ui";
import { showToast } from "../../kid/toast";
import { HeartFilledIcon, StoryRow } from "./common";
import { resolveFavorites, StoryLinks, type ResolvedStory, type StorySummary } from "./homeLogic";
import { S } from "./strings";
import { useAsync } from "./useAsync";
import "./home.css";

/** Titles are a best effort: if a story list fails, the favourite is still shown (with its id as title). */
async function settled<T>(p: Promise<T[]>, what: string): Promise<T[]> {
  try {
    return await p;
  } catch (err) {
    logger.warn("favorites", `${what} unavailable`, { err: err instanceof Error ? err.message : String(err) });
    return [];
  }
}

async function loadFavorites(): Promise<ResolvedStory[]> {
  const favorites = await getFavorites();
  if (favorites.length === 0) return [];
  const [library, mine] = await Promise.all([
    settled<StorySummary>(getLibraryStories(getLanguage(), 0, 200), "library"),
    settled<StorySummary>(getMyStories(0, 100).then((p) => p.content ?? []), "my stories"),
  ]);
  return resolveFavorites(favorites, library, mine);
}

export default function FavoritesScreen() {
  const navigate = useNavigate();
  const state = useAsync(loadFavorites, "favorites", "favorites");
  const [removed, setRemoved] = useState<Set<number>>(new Set());
  const [busy, setBusy] = useState<number | null>(null);

  const remove = async (story: ResolvedStory) => {
    setBusy(story.storyId);
    try {
      await removeFavorite(story.storyId);
      setRemoved((r) => new Set(r).add(story.storyId));
    } catch (err) {
      logger.warn("favorites", "remove failed", { storyId: story.storyId, err: err instanceof Error ? err.message : String(err) });
      showToast(S.somethingWentWrong());
    } finally {
      setBusy(null);
    }
  };

  const items = (state.data ?? []).filter((s) => !removed.has(s.storyId));

  return (
    <Page>
      <div className="hm-narrow">
        <ScreenHeader title={S.favorites()} />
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
            emoji="💖"
            text={
              <>
                {S.noFavoritesYet()}
                <span className="hm-state-hint" style={{ display: "block" }}>
                  {S.noFavoritesHint()}
                </span>
                <span className="hm-state-hint" style={{ display: "block" }}>
                  {S.tapToAddFavorites()}
                </span>
              </>
            }
            action={<PrimaryButton onClick={() => navigate(StoryLinks.tales)}>{S.stories()}</PrimaryButton>}
          />
        ) : (
          <div className="hm-list">
            {items.map((s) => (
              <StoryRow
                key={`${s.storyId}-${s.storySource}`}
                title={s.title}
                meta={s.theme && s.theme !== s.title ? s.theme : undefined}
                cover={s.coverImageUrl}
                openLabel={Common.play()}
                onOpen={() => navigate(StoryLinks.resume(s.storyId, s.storySource))}
                trailing={
                  <button type="button" className="hm-rowbtn" aria-label={`${S.removeFromFavorites()}: ${s.title}`} disabled={busy === s.storyId} onClick={() => void remove(s)}>
                    <HeartFilledIcon />
                  </button>
                }
              />
            ))}
          </div>
        )}
      </div>
    </Page>
  );
}
