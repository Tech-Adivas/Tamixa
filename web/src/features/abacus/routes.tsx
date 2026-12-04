import { lazy, Suspense, type ComponentType, type ReactNode } from "react";
import type { KidRoute } from "../../kid/routes";
import { Page, Skeleton } from "../../kid/ui";
import { AbacusPaths } from "./paths";
import { FreshPerVisit } from "./components/FreshPerVisit";

const AbacusHomeScreen = lazy(() => import("./screens/AbacusHomeScreen"));
const AbacusPlayScreen = lazy(() => import("./screens/AbacusPlayScreen"));
const AbacusTutorialScreen = lazy(() => import("./screens/AbacusTutorialScreen"));
const menu = <K extends keyof typeof import("./screens/AbacusMenuScreens")>(name: K) =>
  lazy(() => import("./screens/AbacusMenuScreens").then((m) => ({ default: m[name] as ComponentType })));
const AbacusHowToPlayScreen = menu("AbacusHowToPlayScreen");
const AbacusLearnScreen = menu("AbacusLearnScreen");
const AbacusLevelsScreen = menu("AbacusLevelsScreen");
const AbacusModesScreen = menu("AbacusModesScreen");
const AbacusDailyScreen = menu("AbacusDailyScreen");
const AbacusProgressScreen = menu("AbacusProgressScreen");
const AbacusSettingsScreen = menu("AbacusSettingsScreen");

const fallback = (
  <Page>
    <Skeleton height={64} style={{ marginTop: 16 }} />
    <Skeleton height={180} style={{ marginTop: 14, borderRadius: 24 }} />
  </Page>
);

const screen = (node: ReactNode) => <Suspense fallback={fallback}>{node}</Suspense>;

/**
 * Routes of Abacus Speed Maths (mobile `Screen.Abacus*`). Like mobile, every Abacus screen is full screen (no bottom
 * bar): the game has its own back buttons and a home screen of its own.
 */
export const routes: KidRoute[] = [
  { path: AbacusPaths.home, element: screen(<AbacusHomeScreen />), fullScreen: true },
  { path: AbacusPaths.howTo, element: screen(<AbacusHowToPlayScreen />), fullScreen: true },
  { path: AbacusPaths.learn, element: screen(<AbacusLearnScreen />), fullScreen: true },
  { path: AbacusPaths.patterns.tutorial, element: screen(<FreshPerVisit>{(key) => <AbacusTutorialScreen key={key} />}</FreshPerVisit>), fullScreen: true },
  { path: AbacusPaths.levels, element: screen(<AbacusLevelsScreen />), fullScreen: true },
  { path: AbacusPaths.modes, element: screen(<AbacusModesScreen />), fullScreen: true },
  { path: AbacusPaths.daily, element: screen(<AbacusDailyScreen />), fullScreen: true },
  { path: AbacusPaths.progress, element: screen(<AbacusProgressScreen />), fullScreen: true },
  { path: AbacusPaths.settings, element: screen(<AbacusSettingsScreen />), fullScreen: true },
  { path: AbacusPaths.patterns.play, element: screen(<FreshPerVisit>{(key) => <AbacusPlayScreen key={key} />}</FreshPerVisit>), fullScreen: true },
];
