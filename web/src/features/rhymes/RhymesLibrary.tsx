/** Categories → Rhymes: searchable, filterable grid of published rhymes — port of mobile `RhymesLibraryScreen`. */
import { useMemo, useState } from "react";
import { useNavigate } from "react-router-dom";
import { KidPaths } from "../../kid/paths";
import { Chip, Page, PrimaryButton, ScreenHeader, Skeleton } from "../../kid/ui";
import { Icons } from "../../kid/icons";
import { useReducedMotion } from "../../kid/useReducedMotion";
import type { RhymeSummary } from "./api";
import { Play3DButton, RhymeArt, SearchField, SingingMascot } from "./art";
import { filterRhymes, useRhymeList } from "./library";
import { rhymePaths } from "./paths";
import { RhymeCatcherStrings, RhymeStrings } from "./strings";
import { CatcherHeroStyle, styleVars } from "./styles";

/** Entry card at the top of the Rhymes library: opens Rhymes Catcher. */
function CatcherBanner({ onOpen }: { onOpen: () => void }) {
  const reduced = useReducedMotion();
  return (
    <div className={`rh-hub ${reduced ? "" : "rh-hub--pulse"}`} style={{ ...styleVars(CatcherHeroStyle), padding: 14, borderRadius: 24 }}>
      <div className="rh-hero__top">
        <SingingMascot size={76} animate={!reduced} />
        <div style={{ flex: 1, minWidth: 0 }}>
          <h2 style={{ fontSize: 20, fontWeight: 800 }}>{RhymeCatcherStrings.title()}</h2>
          <p className="rh-hero__tag" style={{ fontSize: 14 }}>
            {RhymeCatcherStrings.tagline()}
          </p>
        </div>
      </div>
      <div style={{ marginTop: 10 }}>
        <Play3DButton onClick={onOpen} label={`${RhymeCatcherStrings.title()}. ${RhymeCatcherStrings.tagline()}`}>
          {RhymeCatcherStrings.heroOpen()}
        </Play3DButton>
      </div>
    </div>
  );
}

function RhymeCard({ rhyme, onPlay, onListen }: { rhyme: RhymeSummary; onPlay: () => void; onListen: () => void }) {
  return (
    <article className="rh-card">
      <button type="button" className="rh-card__main" onClick={onPlay} aria-label={`${rhyme.title}. ${RhymeCatcherStrings.title()}`}>
        <RhymeArt category={rhyme.category} coverUrl={rhyme.coverImageUrl} className="rh-card__art" />
        <div className="rh-card__body">
          <h3 className="rh-card__title">{rhyme.title}</h3>
          <p className="rh-card__first">{rhyme.firstLine}</p>
          <span className="rh-pill">
            {RhymeStrings.category(rhyme.category)} · {RhymeStrings.ages(rhyme.ageMin, rhyme.ageMax)}
          </span>
        </div>
      </button>
      {/* The card plays the sing-along game; this keeps plain listening one tap away. */}
      <button type="button" className="rh-listen" onClick={onListen} aria-label={`${RhymeCatcherStrings.justListen()} ${rhyme.title}`}>
        🎧 {RhymeCatcherStrings.justListen()}
      </button>
    </article>
  );
}

export default function RhymesLibrary() {
  const navigate = useNavigate();
  const { rhymes, failed, retry } = useRhymeList();
  const [query, setQuery] = useState("");
  const [category, setCategory] = useState<string | null>(null);

  const all = useMemo(() => rhymes ?? [], [rhymes]);
  const categories = useMemo(() => [...new Set(all.map((r) => r.category))], [all]);
  const shown = filterRhymes(all, { query, category });

  return (
    <Page className="rh-screen">
      <ScreenHeader title={RhymeStrings.title()} onBack={() => navigate(-1)} />
      <div className="rh-stack">
        <div>
          <p className="rh-intro">{RhymeStrings.intro()}</p>
          <p className="rh-note">{RhymeStrings.spokenNote()}</p>
        </div>
        <CatcherBanner onOpen={() => navigate(KidPaths.rhymeCatcher)} />
        <SearchField value={query} onChange={setQuery} label={RhymeStrings.searchHint()} />
        {categories.length > 1 ? (
          <div className="rh-chips" role="group" aria-label={RhymeStrings.searchHint()}>
            <Chip selected={category == null} onClick={() => setCategory(null)}>
              {RhymeStrings.all()}
            </Chip>
            {categories.map((c) => (
              <Chip key={c} selected={category === c} onClick={() => setCategory(c)}>
                {RhymeStrings.category(c)}
              </Chip>
            ))}
          </div>
        ) : null}

        {rhymes == null && !failed ? (
          <div className="rh-grid" aria-busy="true">
            {Array.from({ length: 6 }, (_, i) => (
              <Skeleton key={i} height={240} />
            ))}
          </div>
        ) : failed ? (
          <div className="k-card rh-message">
            <p style={{ margin: 0, fontWeight: 700 }}>{RhymeStrings.loadFailed()}</p>
            <PrimaryButton onClick={retry}>
              <Icons.Refresh size={20} /> {RhymeStrings.retry()}
            </PrimaryButton>
          </div>
        ) : shown.length === 0 ? (
          <div className="k-card" style={{ padding: 16 }}>
            <p className="k-muted" style={{ margin: 0 }}>
              {RhymeStrings.empty()}
            </p>
          </div>
        ) : (
          <div className="rh-grid">
            {shown.map((r) => (
              <RhymeCard key={r.id} rhyme={r} onPlay={() => navigate(rhymePaths.session(r.id))} onListen={() => navigate(rhymePaths.player(r.id))} />
            ))}
          </div>
        )}
      </div>
    </Page>
  );
}
