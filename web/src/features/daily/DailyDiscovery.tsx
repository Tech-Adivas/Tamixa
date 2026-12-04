/**
 * Fun & Learn → Today (Daily Discovery) — port of mobile `DailyDiscoveryContent`: date, progress and streak, the
 * Tamil / English and age switches, the Thirukkural of the day and one card per enabled category.
 */
import { useEffect } from "react";
import { useNavigate } from "react-router-dom";
import { Chip, ProgressBar, Skeleton } from "../../kid/ui";
import { useTheme } from "../../kid/theme";
import { KidPaths } from "../../kid/paths";
import { logger } from "../../lib/logger";
import { categoryPreview, DailyStyle, formatDailyDate, isCompleted, itemPlain, itemText } from "./content";
import { Panel, EmojiBadge, Play3DButton } from "./parts";
import { ButtonStyles, Glows, type CssVars } from "./styles";
import { loadDailyPackage, setDailyAgeBand, setDailyLanguage, useDailySettings, usePackageState } from "./store";
import { dailyStrings, type DailyStrings } from "./strings";
import { DAILY_AGE_BANDS, DailyCategories, type ContentLang, type DailyAgeBand, type DailyItem, type DailyPackage } from "./types";

export default function DailyDiscovery() {
  const { lang, band } = useDailySettings();
  const { pkg, failed, loading } = usePackageState();
  const navigate = useNavigate();
  const s = dailyStrings(lang);

  // Like mobile, the Today tab re-reads the package every time it is shown.
  useEffect(() => {
    void loadDailyPackage(true);
  }, []);

  const open = (item: DailyItem) => navigate(KidPaths.dailyItem(item.id));
  const kural = pkg?.items.find((i) => i.category === DailyCategories.THIRUKKURAL);
  const others = pkg?.items.filter((i) => i.category !== DailyCategories.THIRUKKURAL) ?? [];

  let body;
  if (failed && !pkg) {
    body = (
      <Panel glow="var(--k-brand)">
        <div className="d-pad-lg d-stack d-center">
          <p className="d-text" style={{ fontSize: 16, fontWeight: 600 }} role="alert">
            {s.loadFailed()}
          </p>
          <div style={{ width: 220, maxWidth: "100%" }}>
            <Play3DButton label={s.retry()} style={ButtonStyles.hero} icon={false} disabled={loading} onClick={() => void loadDailyPackage(true)} />
          </div>
        </div>
      </Panel>
    );
  } else if (!pkg) {
    body = (
      <div className="d-stack" aria-busy="true" aria-label={s.loading()}>
        <Skeleton height={180} style={{ borderRadius: 24 }} />
        <Skeleton height={110} style={{ borderRadius: 24 }} />
        <Skeleton height={110} style={{ borderRadius: 24 }} />
      </div>
    );
  } else if (pkg.items.length === 0) {
    body = (
      <Panel glow="var(--k-brand)">
        <p className="d-text d-pad-lg" style={{ fontSize: 16, textAlign: "center" }}>
          {s.preparing()}
        </p>
      </Panel>
    );
  } else {
    body = (
      <>
        {kural ? <KuralHero item={kural} s={s} lang={lang} onOpen={() => open(kural)} /> : null}
        <div className="d-kin-grid">
          {others.map((item) => (
            <CategoryCard key={item.id} item={item} s={s} lang={lang} onOpen={() => open(item)} />
          ))}
        </div>
      </>
    );
  }

  return (
    <div className="d-col" style={{ paddingTop: 8, paddingBottom: 16 }}>
      <Header pkg={pkg} s={s} lang={lang} />
      <Controls
        lang={lang}
        band={band}
        s={s}
        onLanguage={(l) => {
          setDailyLanguage(l);
          logger.info("daily", "track", { action: "language", category: "ALL_ITEMS", language: l });
        }}
        onBand={setDailyAgeBand}
      />
      {body}
    </div>
  );
}

function HeritageScroll({ size }: { size: number }) {
  const { assets } = useTheme();
  return assets.scrollIcon ? (
    <img src={assets.scrollIcon} alt="" width={size} height={size} style={{ flexShrink: 0, objectFit: "contain" }} />
  ) : (
    <span aria-hidden style={{ fontSize: size * 0.62, width: size, textAlign: "center" }}>
      📜
    </span>
  );
}

function Header({ pkg, s, lang }: { pkg: DailyPackage | null; s: DailyStrings; lang: ContentLang }) {
  const { isAncient } = useTheme();
  const fraction = pkg && pkg.total > 0 ? pkg.completed / pkg.total : 0;
  return (
    <Panel glow={Glows.kural} style={{ borderRadius: 26 }}>
      <div className="d-pad d-stack" style={{ gap: 8 }}>
        <div className="d-row" style={{ gap: 10 }}>
          {isAncient ? (
            <>
              <HeritageScroll size={64} />
              <span className="d-divider" aria-hidden />
            </>
          ) : (
            <span aria-hidden style={{ fontSize: 28 }}>
              ✨
            </span>
          )}
          <div className="d-grow">
            <h2 className="d-title d-title--big">{s.title()}</h2>
            {pkg ? <p className="d-text d-soft" style={{ fontSize: 14 }}>{formatDailyDate(pkg.date, lang)}</p> : null}
          </div>
        </div>
        {pkg && pkg.total > 0 ? (
          <>
            <div className="d-row" style={{ flexWrap: "wrap", gap: 8 }}>
              <span className="d-grow" style={{ fontSize: 14, fontWeight: 700 }}>
                {s.progress(pkg.completed, pkg.total)}
              </span>
              {pkg.streakDays > 0 ? <span className="k-chip" style={{ cursor: "default" }}>{s.streak(pkg.streakDays)}</span> : null}
            </div>
            {isAncient ? (
              <ProgressBar value={fraction} label={s.progress(pkg.completed, pkg.total)} />
            ) : (
              <div className="d-glowbar" role="progressbar" aria-valuemin={0} aria-valuemax={pkg.total} aria-valuenow={pkg.completed} aria-label={s.progress(pkg.completed, pkg.total)}>
                <span style={{ width: `${Math.round(fraction * 100)}%` }} />
              </div>
            )}
          </>
        ) : null}
      </div>
    </Panel>
  );
}

function Controls({ lang, band, s, onLanguage, onBand }: { lang: ContentLang; band: DailyAgeBand; s: DailyStrings; onLanguage: (l: ContentLang) => void; onBand: (b: DailyAgeBand) => void }) {
  return (
    <div className="d-stack" style={{ gap: 8 }}>
      <div className="d-strip" role="group" aria-label={s.languageLabel()}>
        <span className="d-strip-label">{s.languageLabel()}</span>
        <Chip selected={lang === "ta"} onClick={() => onLanguage("ta")}>
          <span lang="ta">தமிழ்</span>
        </Chip>
        <Chip selected={lang === "en"} onClick={() => onLanguage("en")}>
          <span lang="en">English</span>
        </Chip>
      </div>
      <div className="d-strip" role="group" aria-label={s.ageLabel()}>
        <span className="d-strip-label">{s.ageLabel()}</span>
        {DAILY_AGE_BANDS.map((b) => (
          <Chip key={b} selected={b === band} onClick={() => onBand(b)}>
            {s.age(b)}
          </Chip>
        ))}
      </div>
    </div>
  );
}

function StatusChip({ item, s }: { item: DailyItem; s: DailyStrings }) {
  const done = isCompleted(item);
  return (
    <span className={`d-small ${done ? "d-success" : "d-soft"}`} style={{ display: "block" }}>
      {done ? s.done() : s.notDone()}
    </span>
  );
}

/** The Thirukkural of the day, shown first with its verified couplet. */
function KuralHero({ item, s, lang, onOpen }: { item: DailyItem; s: DailyStrings; lang: ContentLang; onOpen: () => void }) {
  const { isAncient, assets } = useTheme();
  const k = item.kural;
  const accentInk = isAncient ? "var(--k-text-highlight)" : DailyStyle.ink(item.category);
  const english = lang === "en" ? itemPlain(item, "translationEn") : null;
  const meaning = itemText(item, "meaning", lang);
  return (
    <Panel glow={Glows.kural} hero>
      <div className="d-pad-lg d-stack">
        <div className="d-row">
          {isAncient ? (
            <>
              <HeritageScroll size={60} />
              <span className="d-divider" aria-hidden style={{ minHeight: 60 }} />
            </>
          ) : (
            <EmojiBadge emoji={DailyStyle.emoji(item.category)} glow={Glows.kural} />
          )}
          <div className="d-grow">
            <h2 className="d-title" style={{ fontSize: isAncient ? 20 : 18 }}>
              {s.category(item.category)}
            </h2>
            <div className="d-row" style={{ gap: 8 }}>
              <div className="d-grow">
                {k ? (
                  <span style={{ display: "block", color: accentInk, fontSize: isAncient ? 15 : 13, fontWeight: 700 }}>
                    {s.kuralNumber(k.number)} · {lang === "ta" ? k.chapterNameTa : k.chapterNameEn}
                  </span>
                ) : null}
                <StatusChip item={item} s={s} />
              </div>
              {isAncient && assets.kuralTemple ? <img src={assets.kuralTemple} alt="" width={76} height={56} style={{ objectFit: "contain", flexShrink: 0 }} /> : null}
            </div>
          </div>
        </div>
        {k ? (
          <>
            <div className="d-verse d-verse--kural">
              <p lang={english ? "en" : "ta"} style={{ fontSize: isAncient ? 21 : 19 }}>
                {english ?? `${k.line1}\n${k.line2}`}
              </p>
            </div>
            {english ? (
              <p lang="ta" className={`d-text ${isAncient ? "" : "d-soft"}`} style={{ textAlign: "center", fontSize: isAncient ? 18 : 15, fontWeight: isAncient ? 700 : 600, lineHeight: 1.45 }}>
                {`${k.line1}\n${k.line2}`}
              </p>
            ) : null}
          </>
        ) : null}
        {meaning ? (
          <p className="d-text d-soft d-clamp3" style={{ fontSize: 14, lineHeight: 1.45 }}>
            {meaning}
          </p>
        ) : null}
        {item.fromEarlierDay ? <span className="d-soft d-tiny">{s.fromEarlierDay()}</span> : null}
        <Play3DButton label={s.open()} style={ButtonStyles.kural} onClick={onOpen} ariaLabel={`${s.open()} · ${s.category(item.category)}`} />
      </div>
    </Panel>
  );
}

function CategoryCard({ item, s, lang, onOpen }: { item: DailyItem; s: DailyStrings; lang: ContentLang; onOpen: () => void }) {
  const { isAncient } = useTheme();
  const glow = DailyStyle.glow(item.category);
  const preview = categoryPreview(item, lang);
  return (
    <button type="button" className="d-panel" style={{ "--glow": glow } as CssVars} onClick={onOpen} aria-label={`${s.category(item.category)}${preview ? `: ${preview}` : ""}. ${isCompleted(item) ? s.done() : s.notDone()}`}>
      <div className="d-pad d-row">
        <EmojiBadge emoji={DailyStyle.emoji(item.category)} glow={glow} />
        <div className="d-grow d-stack" style={{ gap: 4 }}>
          <span className="d-title" style={{ fontSize: 17 }}>
            {s.category(item.category)}
          </span>
          {preview ? (
            <span className="d-soft d-clamp2" style={{ fontSize: 15, fontWeight: 600 }}>
              {preview}
            </span>
          ) : null}
          <span className="d-row" style={{ gap: 10, flexWrap: "wrap" }}>
            <StatusChip item={item} s={s} />
            {item.fromEarlierDay ? <span className="d-soft d-tiny">{s.fromEarlierDay()}</span> : null}
          </span>
        </div>
        <span aria-hidden style={{ fontSize: 32, fontWeight: 700, color: isAncient ? "var(--k-text)" : DailyStyle.ink(item.category) }}>
          ›
        </span>
      </div>
    </button>
  );
}

