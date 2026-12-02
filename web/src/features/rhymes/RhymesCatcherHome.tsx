/**
 * Rhymes Catcher home — port of mobile `RhymesCatcherHomeScreen`. Every published rhyme from the Rhymes library
 * (GET /rhymes, the single source of truth) is playable; progress is the device record merged with the server's
 * best stars for "rhyme-<id>" so progress from another device still shows.
 */
import { useEffect, useMemo, useState } from "react";
import { useNavigate } from "react-router-dom";
import { Common, useLanguage } from "../../kid/i18n";
import { getLevelResults, refreshRewardSummary, TamixaGames, type GameLevelResult } from "../../kid/rewards";
import { useStore } from "../../kid/storage";
import { Chip, Page, Skeleton } from "../../kid/ui";
import { Icons } from "../../kid/icons";
import { useReducedMotion } from "../../kid/useReducedMotion";
import type { RhymeSummary } from "./api";
import { BalanceChip, GlowBar, HubStars, Play3DButton, RhymeArt, SearchField, SingingMascot } from "./art";
import { cardProgress, catcherProgressStore, recordFor, serverResultsByRhyme, type CardProgress } from "./catcher/progress";
import { filterRhymes, RHYME_LENGTHS, useRhymeList, type RhymeLength } from "./library";
import { MessagePanel } from "./parts";
import { rhymePaths } from "./paths";
import { RhymeCatcherStrings, RhymeStrings } from "./strings";
import { CatcherCardStyles, CatcherHeroStyle, styleVars } from "./styles";

const lengthLabel = (l: RhymeLength) =>
  l === "Short" ? RhymeCatcherStrings.lengthShort() : l === "Medium" ? RhymeCatcherStrings.lengthMedium() : RhymeCatcherStrings.lengthLong();

function FilterRow<T extends string>({ options, selected, label, onSelect, groupLabel }: { options: T[]; selected: T | null; label: (o: T) => string; onSelect: (o: T | null) => void; groupLabel: string }) {
  return (
    <div className="rh-chips" role="group" aria-label={groupLabel}>
      <Chip selected={selected == null} onClick={() => onSelect(null)}>
        {RhymeCatcherStrings.all()}
      </Chip>
      {options.map((o) => (
        <Chip key={o} selected={selected === o} onClick={() => onSelect(o)}>
          {label(o)}
        </Chip>
      ))}
    </div>
  );
}

function HeroCard({ caught, total }: { caught: number; total: number }) {
  const reduced = useReducedMotion();
  return (
    <section className={`rh-hub rh-hero ${reduced ? "" : "rh-hub--pulse"}`} style={styleVars(CatcherHeroStyle)}>
      <div className="rh-hero__top">
        <SingingMascot size={104} animate={!reduced} />
        <div style={{ flex: 1, minWidth: 0 }}>
          <h2>{RhymeCatcherStrings.title()}</h2>
          <p className="rh-hero__tag">{RhymeCatcherStrings.tagline()}</p>
          <p className="rh-hero__desc">{RhymeCatcherStrings.description()}</p>
        </div>
      </div>
      <div style={{ marginTop: 14 }}>
        <BalanceChip />
      </div>
      {total > 0 ? (
        <div style={{ marginTop: 10, display: "flex", flexDirection: "column", gap: 6 }}>
          <span className="rh-small">{RhymeCatcherStrings.rhymesCaught(caught, total)}</span>
          <GlowBar value={caught / total} label={RhymeCatcherStrings.rhymesCaught(caught, total)} />
        </div>
      ) : null}
    </section>
  );
}

function SelectionCard({ rhyme, progress, onPlay }: { rhyme: RhymeSummary; progress: CardProgress; onPlay: () => void }) {
  const style = CatcherCardStyles[rhyme.id % CatcherCardStyles.length];
  const detail = [
    rhyme.durationSeconds != null ? `⏱ ${RhymeCatcherStrings.duration(rhyme.durationSeconds)}` : RhymeCatcherStrings.lines(rhyme.lineCount),
    rhyme.timingStatus === "READY" ? RhymeCatcherStrings.synced() : RhymeCatcherStrings.guided(),
  ].join(" · ");
  return (
    <article className="rh-panel rh-sel" style={styleVars(style)}>
      <div className="rh-sel__art">
        <RhymeArt category={rhyme.category} coverUrl={rhyme.coverImageUrl} iconSize={38} />
        <span className="rh-badge" style={{ background: progress.done ? "rgba(22, 163, 74, 0.9)" : style.depth }}>
          {progress.done ? `✓ ${RhymeCatcherStrings.caught()}` : RhymeCatcherStrings.newBadge()}
        </span>
      </div>
      <h3>{rhyme.title}</h3>
      <p className="rh-meta">
        {RhymeStrings.category(rhyme.category)} · {rhyme.language.toUpperCase()} · {RhymeCatcherStrings.ages(rhyme.ageMin, rhyme.ageMax)}
      </p>
      <p className="rh-sel__sub">{detail}</p>
      <div className="rh-sel__stats">
        <HubStars earned={progress.stars} size={15} />
        {progress.bestScore != null ? <span>{RhymeCatcherStrings.bestScore(progress.bestScore)}</span> : null}
      </div>
      <Play3DButton style={style} onClick={onPlay} label={`${RhymeCatcherStrings.play()} ${rhyme.title}`}>
        {RhymeCatcherStrings.play()}
      </Play3DButton>
    </article>
  );
}

export default function RhymesCatcherHome() {
  useLanguage();
  const navigate = useNavigate();
  const reduced = useReducedMotion();
  const { rhymes, failed, retry } = useRhymeList();
  const progress = useStore(catcherProgressStore);
  const [serverResults, setServerResults] = useState<GameLevelResult[]>([]);
  const [query, setQuery] = useState("");
  const [category, setCategory] = useState<string | null>(null);
  const [language, setLanguage] = useState<string | null>(null);
  const [length, setLength] = useState<RhymeLength | null>(null);

  useEffect(() => {
    let cancelled = false;
    void refreshRewardSummary();
    // getLevelResults logs and returns [] on failure.
    void getLevelResults(TamixaGames.RHYME_CATCHER).then((r) => {
      if (!cancelled) setServerResults(r);
    });
    return () => {
      cancelled = true;
    };
  }, []);

  const all = useMemo(() => rhymes ?? [], [rhymes]);
  const categories = useMemo(() => [...new Set(all.map((r) => r.category))], [all]);
  const languages = useMemo(() => [...new Set(all.map((r) => r.language))], [all]);
  const byRhyme = useMemo(() => serverResultsByRhyme(serverResults), [serverResults]);
  const shown = filterRhymes(all, { query, category, language, length });
  const progressOf = (r: RhymeSummary) => cardProgress(recordFor(progress, r.id), byRhyme.get(r.id));
  // Only rhymes still in the library count (unpublished ones drop out automatically).
  const caught = all.filter((r) => progressOf(r).done).length;

  return (
    <Page className="rh-screen">
      <div className="rh-topbar">
        <button type="button" className="k-iconbtn" aria-label={RhymeCatcherStrings.back()} onClick={() => navigate(-1)}>
          <Icons.Back />
        </button>
        <h1>{RhymeCatcherStrings.title()}</h1>
      </div>
      <div className="rh-stack">
        <h2 className="rh-header">
          <span aria-hidden className={reduced ? "" : "rh-mascot--bob"} style={{ display: "inline-block" }}>
            ✨
          </span>
          {RhymeCatcherStrings.header()}
        </h2>
        <HeroCard caught={caught} total={all.length} />
        <SearchField value={query} onChange={setQuery} label={RhymeCatcherStrings.search()} />
        {all.length > 0 ? (
          <>
            {categories.length > 1 ? <FilterRow options={categories} selected={category} label={RhymeStrings.category} onSelect={setCategory} groupLabel={RhymeCatcherStrings.search()} /> : null}
            {languages.length > 1 ? <FilterRow options={languages} selected={language} label={(l) => l.toUpperCase()} onSelect={setLanguage} groupLabel={RhymeCatcherStrings.search()} /> : null}
            <FilterRow options={RHYME_LENGTHS} selected={length} label={lengthLabel} onSelect={setLength} groupLabel={RhymeCatcherStrings.search()} />
          </>
        ) : null}

        {rhymes == null && !failed ? (
          <div className="rh-grid" aria-busy="true" aria-label={Common.loading()}>
            {Array.from({ length: 6 }, (_, i) => (
              <Skeleton key={i} height={300} style={{ borderRadius: 24 }} />
            ))}
          </div>
        ) : failed ? (
          <MessagePanel emoji="🎵" text={RhymeCatcherStrings.loadFailed()} action={RhymeCatcherStrings.retry()} onAction={retry} />
        ) : all.length === 0 ? (
          <MessagePanel emoji="🎵" text={RhymeCatcherStrings.emptyAll()} action={RhymeCatcherStrings.retry()} onAction={retry} />
        ) : shown.length === 0 ? (
          <MessagePanel emoji="🎵" text={RhymeCatcherStrings.emptySearch()} />
        ) : (
          <div className="rh-grid">
            {shown.map((r) => (
              <SelectionCard key={r.id} rhyme={r} progress={progressOf(r)} onPlay={() => navigate(rhymePaths.session(r.id))} />
            ))}
          </div>
        )}
      </div>
    </Page>
  );
}

