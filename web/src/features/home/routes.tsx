import { lazy, Suspense, type ComponentType, type LazyExoticComponent } from "react";
import type { KidRoute } from "../../kid/routes";
import { KidPaths } from "../../kid/paths";
import { Page, Skeleton } from "../../kid/ui";

const ProfileScreen = lazy(() => import("./ProfileScreen"));
const AllGamesScreen = lazy(() => import("./AllGamesScreen"));

const fallback = (
  <Page>
    <Skeleton height={64} style={{ marginTop: 16 }} />
    <Skeleton height={180} style={{ marginTop: 14, borderRadius: 24 }} />
  </Page>
);

const route = (path: string, Screen: LazyExoticComponent<ComponentType>): KidRoute => ({
  path,
  element: (
    <Suspense fallback={fallback}>
      <Screen />
    </Suspense>
  ),
});

/** Routes of the "home" feature: Profile and All games (Home is the public home page). */
export const routes: KidRoute[] = [
  route(KidPaths.profile, ProfileScreen),
  route(KidPaths.allGames, AllGamesScreen),
];
