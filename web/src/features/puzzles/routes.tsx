import { lazy, Suspense, type ReactNode } from "react";
import type { KidRoute } from "../../kid/routes";
import { KidPaths } from "../../kid/paths";
import { Page, Skeleton } from "../../kid/ui";
import { WD_GAME_ROUTE } from "./wordDetective/paths";

const MemoryLevelSelectScreen = lazy(() => import("./memory/MemoryLevelSelectScreen"));
const MemoryGameScreen = lazy(() => import("./memory/MemoryGameScreen"));
const TangramLevelSelectScreen = lazy(() => import("./tangram/TangramLevelSelectScreen"));
const TangramGameScreen = lazy(() => import("./tangram/TangramGameScreen"));
const WordDetectiveHomeScreen = lazy(() => import("./wordDetective/WordDetectiveHomeScreen"));
const WordDetectiveGameScreen = lazy(() => import("./wordDetective/WordDetectiveGameScreen"));

const fallback = (
  <Page>
    <Skeleton height={64} style={{ marginTop: 16 }} />
    <Skeleton height={320} style={{ marginTop: 14, borderRadius: 24 }} />
  </Page>
);

const lazyScreen = (screen: ReactNode) => <Suspense fallback={fallback}>{screen}</Suspense>;

/** Routes of the "puzzles" feature: Memory Match, Tangram and Word Detective (level lists and games, all full screen). */
export const routes: KidRoute[] = [
  { path: KidPaths.memoryMatch, element: lazyScreen(<MemoryLevelSelectScreen />), fullScreen: true },
  { path: `${KidPaths.memoryMatch}/play/:level`, element: lazyScreen(<MemoryGameScreen />), fullScreen: true },
  { path: KidPaths.tangram, element: lazyScreen(<TangramLevelSelectScreen />), fullScreen: true },
  { path: `${KidPaths.tangram}/play/:level`, element: lazyScreen(<TangramGameScreen />), fullScreen: true },
  { path: KidPaths.wordDetective, element: lazyScreen(<WordDetectiveHomeScreen />), fullScreen: true },
  { path: WD_GAME_ROUTE, element: lazyScreen(<WordDetectiveGameScreen />), fullScreen: true },
];
