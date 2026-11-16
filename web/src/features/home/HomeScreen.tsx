/**
 * Kid Home (Pastel Sky / Ancient) — port of mobile `DashboardScreen` + `HeritageHomeSections`: greeting header,
 * streak / stars card, Today's Discovery carousel, Explore and Curiosity Corner tiles, Continue Your Story,
 * Skill Quest games and the Daily Challenge bar. Tiles resolve through `resolveHomeDestination` (same mapping as
 * mobile `TamixaNavHost.onHomeDestination`); other features are reached only through KidPaths.
 */
import { useNavigate } from "react-router-dom";
import { useAuth } from "../../contexts/AuthContext";
import { getRecentPlayback, type PlaybackPositionEnriched } from "../../lib/api";
import { Common } from "../../kid/i18n";
import { KidPaths } from "../../kid/paths";
import { useRewardBalance } from "../../kid/rewards";
import { img, useTheme } from "../../kid/theme";
import { Page, ProgressBar, SectionHeader } from "../../kid/ui";
import { Icons } from "../../kid/icons";
import { showToast } from "../../kid/toast";
import { useTodayKural } from "../daily/todayKural";
import { useDoYouKnowHome } from "../discovery/home";
import { fetchListeningStreak } from "./api";
import { DiscoveryCarousel } from "./DiscoveryCarousel";
import { FitLabel, Laurel, StoryCover, Tints } from "./common";
import {
  continueProgress,
  displayNameOrFallback,
  greetingKind,
  resolveHomeDestination,
  StoryLinks,
  weekStarsFilled,
  type HomeDestination,
} from "./homeLogic";
import { HomeStrings, S } from "./strings";
import { useAsync } from "./useAsync";
import "./home.css";

interface Tile {
  label: () => string;
  image: string;
  tint: string;
  destination: HomeDestination;
}

const DAILY_CHALLENGE_STARS = 20;

const curiosityTiles: Tile[] = [
  { label: HomeStrings.riddles, image: img("cat_riddles.png"), tint: Tints.yellow, destination: "riddles" },
  { label: HomeStrings.tongueTwisters, image: img("cat_tongue_twisters.png"), tint: Tints.lavender, destination: "tongueTwisters" },
  { label: HomeStrings.didYouKnow, image: img("cat_did_you_know.png"), tint: Tints.sky, destination: "didYouKnow" },
  { label: HomeStrings.brainTeasers, image: img("cat_brain_teasers.png"), tint: Tints.pink, destination: "brainTeasers" },
  { label: HomeStrings.proverbs, image: img("cat_proverbs.png"), tint: Tints.peach, destination: "proverbs" },
  { label: HomeStrings.thirukkural, image: img("cat_thirukkural.png"), tint: Tints.mint, destination: "thirukkural" },
];

const games: Tile[] = [
  { label: HomeStrings.tangram, image: img("game_tangram.png"), tint: Tints.sky, destination: "tangram" },
  { label: HomeStrings.abacusSpeedMaths, image: img("game_abacus.png"), tint: Tints.mint, destination: "abacus" },
];

export default function HomeScreen() {
  const navigate = useNavigate();
  const { user } = useAuth();
  const { isAncient, assets } = useTheme();
  const balance = useRewardBalance();
  const kural = useTodayKural();
  const doYouKnow = useDoYouKnowHome();
  const streak = useAsync(fetchListeningStreak, "listening-streak");
  // Continue Your Story: latest server playback (enriched with title / cover / progress). Failures → section hidden.
  const recent = useAsync(() => getRecentPlayback(1, true), "recent-playback-1");

  const open = (destination: HomeDestination) => {
    const target = resolveHomeDestination(destination, kural?.itemId ?? null);
    if (target.kind === "path") navigate(target.to);
    else showToast(Common.comingSoon());
  };

  const azTiles: Tile[] = [
    { label: S.categoryTales, image: assets.exploreTales, tint: Tints.pink, destination: "tales" },
    { label: S.categoryRhymes, image: assets.exploreRhymes, tint: Tints.lavender, destination: "rhymes" },
    { label: HomeStrings.series, image: assets.exploreSeries, tint: Tints.yellow, destination: "series" },
    { label: HomeStrings.pov, image: assets.explorePov, tint: Tints.mint, destination: "pov" },
    { label: S.categoryLearnWithTamixa, image: assets.exploreLearn, tint: Tints.sky, destination: "learnWithTamixa" },
    { label: HomeStrings.activities, image: assets.exploreActivities, tint: Tints.peach, destination: "activities" },
  ];

  const kind = greetingKind(new Date().getHours());
  const greeting = kind === "morning" ? S.goodMorning() : kind === "afternoon" ? S.goodAfternoon() : S.goodEvening();
  const childName = displayNameOrFallback(user, "");
  const streakDays = streak.data ?? 0;
  const latest: PlaybackPositionEnriched | undefined = recent.data?.[0];

  return (
    <Page>
      <HomeHeader
        ancient={isAncient}
        logo={assets.logo}
        hero={isAncient ? assets.homeHero : img("home_mascot_pointing.png")}
        avatar={assets.avatarDefault}
        greeting={greeting}
        childName={childName}
        onSearch={() => navigate(KidPaths.search)}
        onNotifications={() => open("notifications")}
        onAvatar={() => navigate(KidPaths.profile)}
      />

      {/* Stats */}
      <div className="hm-stats-wrap">
        <div className="k-card hm-stats">
          <Stat icon={img("icon_flame.png")} value={streak.loading && streak.data == null ? "–" : String(streakDays)} label={HomeStrings.dayStreak()} flex={1.1} />
          <span className="hm-stat-divider" aria-hidden />
          <Stat icon={img("icon_star.png")} value={balance?.stars != null ? String(balance.stars) : "–"} label={HomeStrings.stars()} flex={0.95} />
          <span className="hm-stat-divider" aria-hidden />
          <div className="hm-week" style={{ flex: 1.15 }}>
            <div className="hm-week-label">{HomeStrings.thisWeek()}</div>
            <div className="hm-week-dots" role="img" aria-label={`${HomeStrings.thisWeek()}: ${weekStarsFilled(streakDays)}/5`}>
              {Array.from({ length: 5 }, (_, i) => (
                <span key={i} className={`hm-week-dot ${i < weekStarsFilled(streakDays) ? "hm-week-dot--on" : ""}`} aria-hidden>
                  ★
                </span>
              ))}
            </div>
          </div>
        </div>
        <img className="hm-gift" src={assets.giftBox} alt="" />
      </div>
      {isAncient ? (
        <div className="hm-keep hm-keep--ancient">
          <Laurel />
          <span className="hm-plaque">{HomeStrings.keepLearning()}</span>
          <Laurel mirrored />
        </div>
      ) : (
        <div className="hm-keep">
          <span className="k-card hm-keep-pill">
            <img src={img("icon_star.png")} alt="" />
            {HomeStrings.keepLearning()}
          </span>
        </div>
      )}

      <DiscoveryCarousel
        kural={kural}
        onOpenKural={(id) => navigate(KidPaths.dailyItem(id))}
        doYouKnow={doYouKnow.slide}
        onExplore={() => open("dailyDiscovery")}
        onCreateStory={() => open("createStory")}
      />
      {doYouKnow.review ? <div className="hm-review">{doYouKnow.review}</div> : null}

      <SectionHeader title={HomeStrings.exploreSection()} icon={<Icons.Book />} />
      <TileGrid tiles={azTiles} tall onOpen={open} />

      <SectionHeader title={HomeStrings.curiosityCorner()} icon={<Icons.Star />} actionLabel={HomeStrings.seeAll()} onAction={() => open("allCategories")} />
      <TileGrid tiles={curiosityTiles} onOpen={open} />

      {latest ? (
        <>
          <SectionHeader title={HomeStrings.continueYourStory()} icon={<Icons.Book />} actionLabel={HomeStrings.viewAll()} onAction={() => open("listeningHistory")} />
          <ContinueCard item={latest} onOpen={() => navigate(StoryLinks.resume(latest.storyId, latest.storySource))} />
        </>
      ) : null}

      <SectionHeader title={HomeStrings.skillQuest()} icon={<Icons.Game />} actionLabel={HomeStrings.seeAll()} onAction={() => open("allGames")} />
      <div className="hm-games">
        {games.map((g) => (
          <button key={g.destination} type="button" className="hm-game" style={{ background: g.tint }} onClick={() => open(g.destination)}>
            <img src={g.image} alt="" />
            <span className="hm-game-foot">
              <FitLabel text={g.label()} />
              <span className="hm-game-play" aria-hidden>
                <Icons.Play size={15} />
              </span>
            </span>
          </button>
        ))}
      </div>

      <button type="button" className="hm-challenge" onClick={() => open("dailyChallenge")}>
        <img src={img("challenge_trophy.png")} alt="" />
        <span className="hm-challenge-text">
          <span className="hm-challenge-title">{HomeStrings.dailyChallenge()}</span>
          <span className="hm-challenge-hint">{HomeStrings.dailyChallengeHint()}</span>
        </span>
        <span className="hm-challenge-stars">
          <img src={img("icon_star.png")} alt="" />
          {HomeStrings.starsReward(DAILY_CHALLENGE_STARS)}
        </span>
        <span className="hm-challenge-cta" aria-hidden>
          {HomeStrings.startChallenge()}
          <Icons.Forward size={14} />
        </span>
      </button>
      <div style={{ height: 24 }} />
    </Page>
  );
}

function HomeHeader({
  ancient,
  logo,
  hero,
  avatar,
  greeting,
  childName,
  onSearch,
  onNotifications,
  onAvatar,
}: {
  ancient: boolean;
  logo: string;
  hero: string;
  avatar: string;
  greeting: string;
  childName: string;
  onSearch: () => void;
  onNotifications: () => void;
  onAvatar: () => void;
}) {
  return (
    <header className={`hm-header ${ancient ? "hm-header--ancient" : ""}`}>
      <img className={ancient ? "hm-hero" : "hm-mascot"} src={hero} alt="" />
      <div className="hm-header-top">
        <img className="hm-logo" src={logo} alt="Tamixa" />
        <button type="button" className="k-iconbtn" aria-label={S.search()} onClick={onSearch}>
          <Icons.Search />
        </button>
        <span className="hm-bell">
          <button type="button" className="k-iconbtn" aria-label={HomeStrings.notifications()} onClick={onNotifications}>
            <Icons.Bell />
          </button>
          <span className="hm-bell-dot" aria-hidden />
        </span>
      </div>
      <div className={ancient ? "hm-greeting hm-greeting--ancient" : "k-card hm-greeting"}>
        <button type="button" className="hm-avatar-btn" aria-label={HomeStrings.openProfile()} onClick={onAvatar}>
          <img src={avatar} alt="" />
        </button>
        {ancient ? <span className="hm-greeting-rule" aria-hidden /> : null}
        <div className="hm-greeting-text">
          <p className="hm-greeting-hello">{greeting},</p>
          {childName ? <p className="hm-greeting-name">{ancient ? `${childName}!` : `${childName}! 👋`}</p> : null}
          <p className="hm-greeting-ready">{HomeStrings.readyForAdventure()}</p>
        </div>
      </div>
    </header>
  );
}

function Stat({ icon, value, label, flex }: { icon: string; value: string; label: string; flex: number }) {
  return (
    <div className="hm-stat" style={{ flex }}>
      <img src={icon} alt="" />
      <span className="hm-stat-text">
        <span className="hm-stat-value">{value}</span>
        <span className="hm-stat-label">{label}</span>
      </span>
    </div>
  );
}

function TileGrid({ tiles, tall = false, onOpen }: { tiles: Tile[]; tall?: boolean; onOpen: (d: HomeDestination) => void }) {
  return (
    <div className="hm-tiles">
      {tiles.map((t) => (
        <button key={t.destination} type="button" className={`hm-tile ${tall ? "hm-tile--tall" : ""}`} style={{ background: t.tint }} onClick={() => onOpen(t.destination)}>
          <img src={t.image} alt="" />
          <FitLabel text={t.label()} />
        </button>
      ))}
    </div>
  );
}

function ContinueCard({ item, onOpen }: { item: PlaybackPositionEnriched; onOpen: () => void }) {
  const progress = continueProgress(item.progress, item.positionSeconds);
  const pct = Math.round(progress * 100);
  const title = item.title?.trim() || `#${item.storyId}`;
  return (
    <button type="button" className="k-card hm-continue" onClick={onOpen} aria-label={`${title}. ${HomeStrings.percentCompleted(pct)}`}>
      <StoryCover url={item.coverImageUrl} className="hm-cover--wide" />
      <span className="hm-continue-text">
        <span className="hm-continue-title">{title}</span>
        <span className="hm-continue-pct">{HomeStrings.percentCompleted(pct)}</span>
        <ProgressBar value={progress} />
      </span>
      <span className="hm-playbubble" aria-hidden>
        <Icons.Play size={30} />
      </span>
    </button>
  );
}
