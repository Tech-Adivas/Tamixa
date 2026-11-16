/**
 * Search — port of mobile `SearchScreen`: searches curated + generated stories (`GET /stories/search`) once at least
 * two characters are typed (debounced, or immediately on Enter), with a favourite heart on each result.
 */
import { useEffect, useRef, useState, type FormEvent } from "react";
import { useNavigate } from "react-router-dom";
import { addFavorite, getFavorites, removeFavorite, searchStories, type SearchStoryItem } from "../../lib/api";
import { logger } from "../../lib/logger";
import { Common, getLanguage } from "../../kid/i18n";
import { EmptyState, ErrorState, Page, ScreenHeader, Skeleton } from "../../kid/ui";
import { Icons } from "../../kid/icons";
import { showToast } from "../../kid/toast";
import { HeartFilledIcon, StoryRow } from "./common";
import { StoryLinks } from "./homeLogic";
import { S } from "./strings";
import "./home.css";

const MIN_QUERY_CHARS = 2;
const DEBOUNCE_MS = 400;

type SearchState =
  | { kind: "idle" }
  | { kind: "loading" }
  | { kind: "error" }
  | { kind: "done"; results: SearchStoryItem[] };

export default function SearchScreen() {
  const navigate = useNavigate();
  const [query, setQuery] = useState("");
  const [state, setState] = useState<SearchState>({ kind: "idle" });
  const [favorites, setFavorites] = useState<Set<number>>(new Set());
  const [retryToken, setRetryToken] = useState(0);
  const requestId = useRef(0);
  const trimmed = query.trim();

  // Favourite hearts: a failure only hides the filled state, search still works.
  useEffect(() => {
    let active = true;
    getFavorites()
      .then((list) => active && setFavorites(new Set(list.map((f) => f.storyId))))
      .catch((err: unknown) => logger.warn("search", "favorites unavailable", { err: err instanceof Error ? err.message : String(err) }));
    return () => {
      active = false;
    };
  }, []);

  const run = (q: string) => {
    const id = ++requestId.current;
    setState({ kind: "loading" });
    searchStories(q, getLanguage())
      .then((res) => {
        if (id === requestId.current) setState({ kind: "done", results: Array.isArray(res?.content) ? res.content : [] });
      })
      .catch((err: unknown) => {
        // Never log the query itself (children may type names).
        logger.warn("search", "search failed", { err: err instanceof Error ? err.message : String(err) });
        if (id === requestId.current) setState({ kind: "error" });
      });
  };

  useEffect(() => {
    if (trimmed.length < MIN_QUERY_CHARS) {
      requestId.current++;
      setState({ kind: "idle" });
      return;
    }
    const t = setTimeout(() => run(trimmed), DEBOUNCE_MS);
    return () => clearTimeout(t);
  }, [trimmed, retryToken]);

  const onSubmit = (e: FormEvent) => {
    e.preventDefault();
    (document.activeElement as HTMLElement | null)?.blur?.();
    if (trimmed.length >= MIN_QUERY_CHARS) run(trimmed);
  };

  const toggleFavorite = async (item: SearchStoryItem) => {
    const was = favorites.has(item.storyId);
    const next = new Set(favorites);
    if (was) next.delete(item.storyId);
    else next.add(item.storyId);
    setFavorites(next);
    try {
      if (was) await removeFavorite(item.storyId);
      else await addFavorite(item.storyId, item.storySource);
    } catch (err) {
      logger.warn("search", "favorite toggle failed", { storyId: item.storyId, err: err instanceof Error ? err.message : String(err) });
      setFavorites((cur) => {
        const undo = new Set(cur);
        if (was) undo.add(item.storyId);
        else undo.delete(item.storyId);
        return undo;
      });
      showToast(S.somethingWentWrong());
    }
  };

  return (
    <Page>
      <div className="hm-narrow">
        <ScreenHeader title={S.search()} />
        <form className="hm-searchbar" role="search" onSubmit={onSubmit}>
          <Icons.Search size={22} />
          <input
            className="k-input"
            type="search"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder={S.searchStories()}
            aria-label={S.searchStories()}
            enterKeyHint="search"
            autoFocus
          />
        </form>

        <div aria-live="polite">
          {state.kind === "idle" ? (
            <EmptyState
              emoji="✨"
              text={
                <>
                  {S.discoverStories()}
                  <span className="hm-state-hint" style={{ display: "block" }}>
                    {trimmed.length > 0 ? S.searchMinCharactersHint() : S.searchWhatYouCanFindHint()}
                  </span>
                </>
              }
            />
          ) : state.kind === "loading" ? (
            <div className="hm-list" aria-busy="true">
              <p className="hm-count">{S.searchingStories()}</p>
              {[0, 1, 2].map((i) => (
                <Skeleton key={i} height={80} style={{ borderRadius: 24 }} />
              ))}
            </div>
          ) : state.kind === "error" ? (
            <ErrorState onRetry={() => setRetryToken((t) => t + 1)} />
          ) : state.results.length === 0 ? (
            <EmptyState
              emoji="🔍"
              text={
                <>
                  {S.noSearchResults()}
                  <span className="hm-state-hint" style={{ display: "block" }}>
                    {S.noSearchResultsHint()}
                  </span>
                </>
              }
            />
          ) : (
            <div className="hm-list">
              <p className="hm-count">
                {state.results.length} {state.results.length === 1 ? S.storyFound() : S.storiesFound()}
              </p>
              {state.results.map((item) => {
                const title = item.title?.trim() || item.theme;
                const fav = favorites.has(item.storyId);
                return (
                  <StoryRow
                    key={`${item.storyId}-${item.storySource}`}
                    title={title}
                    meta={item.title?.trim() ? item.theme : undefined}
                    cover={item.coverImageUrl}
                    openLabel={Common.play()}
                    onOpen={() => navigate(StoryLinks.resume(item.storyId, item.storySource))}
                    trailing={
                      <button
                        type="button"
                        className={`hm-rowbtn ${fav ? "" : "hm-rowbtn--off"}`}
                        aria-pressed={fav}
                        aria-label={fav ? S.removeFromFavorites() : S.favorites()}
                        onClick={() => void toggleFavorite(item)}
                      >
                        <HeartFilledIcon />
                      </button>
                    }
                  />
                );
              })}
            </div>
          )}
        </div>
      </div>
    </Page>
  );
}
