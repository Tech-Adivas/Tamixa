import { lazy, Suspense, type ComponentType, type ReactNode } from "react";
import type { KidRoute } from "../../kid/routes";
import { Page, Skeleton } from "../../kid/ui";
import { ActivityRoutePatterns as R } from "./paths";

/** Lazily loads one named screen export, so each group of screens is its own chunk. */
function screen<M>(load: () => Promise<M>, pick: (m: M) => ComponentType) {
  return lazy(() => load().then((m) => ({ default: pick(m) })));
}

const browse = () => import("./BrowseScreens");
const results = () => import("./ResultScreens");
const creations = () => import("./MyCreationsScreens");

const ActivitiesHomeScreen = screen(browse, (m) => m.ActivitiesHomeScreen);
const ActivityCategoryScreen = screen(browse, (m) => m.ActivityCategoryScreen);
const ActivityDetailsScreen = screen(browse, (m) => m.ActivityDetailsScreen);
const ActivityMaterialsScreen = screen(browse, (m) => m.ActivityMaterialsScreen);
const ActivityTutorialScreen = lazy(() => import("./TutorialScreen"));
const ActivityCompleteScreen = screen(results, (m) => m.ActivityCompleteScreen);
const ActivityPhotoScreen = screen(results, (m) => m.ActivityPhotoScreen);
const ActivityNoticingScreen = screen(results, (m) => m.ActivityNoticingScreen);
const MyCreationsScreen = screen(creations, (m) => m.MyCreationsScreen);
const CreationDetailsScreen = screen(creations, (m) => m.CreationDetailsScreen);
const ActivitySettingsScreen = screen(creations, (m) => m.ActivitySettingsScreen);

const fallback = (
  <Page>
    <Skeleton height={64} style={{ marginTop: 16 }} />
    <Skeleton height={200} style={{ marginTop: 14, borderRadius: 24 }} />
  </Page>
);

const wrap = (node: ReactNode) => <Suspense fallback={fallback}>{node}</Suspense>;

/**
 * Routes of the Explore → Activities craft feature. Patterns are in paths.ts (`ActivityRoutePatterns`); the entry
 * points other features link to are `KidPaths.activities`, `activitiesCategory`, `activityDetails` and `myCreations`.
 * The step player and the post-craft flow (made it / photo / noticing) are full screen, like mobile.
 */
export const routes: KidRoute[] = [
  { path: R.home /* = KidPaths.activities */, element: wrap(<ActivitiesHomeScreen />) },
  { path: R.category /* = KidPaths.activitiesCategory(":category") */, element: wrap(<ActivityCategoryScreen />) },
  { path: R.settings, element: wrap(<ActivitySettingsScreen />) },
  { path: R.details /* = KidPaths.activityDetails(":activityId") */, element: wrap(<ActivityDetailsScreen />) },
  { path: R.materials, element: wrap(<ActivityMaterialsScreen />) },
  { path: R.tutorial, element: wrap(<ActivityTutorialScreen />), fullScreen: true },
  { path: R.complete, element: wrap(<ActivityCompleteScreen />), fullScreen: true },
  { path: R.photo, element: wrap(<ActivityPhotoScreen />), fullScreen: true },
  { path: R.noticing, element: wrap(<ActivityNoticingScreen />), fullScreen: true },
  { path: R.myCreations /* = KidPaths.myCreations */, element: wrap(<MyCreationsScreen />) },
  { path: R.creation, element: wrap(<CreationDetailsScreen />) },
];
