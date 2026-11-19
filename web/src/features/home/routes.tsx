import { lazy, Suspense, type ComponentType, type LazyExoticComponent } from "react";
import type { KidRoute } from "../../kid/routes";
import { KidPaths } from "../../kid/paths";
import { Page, Skeleton } from "../../kid/ui";

const HomeScreen = lazy(() => import("../heritage/HeritageHome"));
const CategoriesScreen = lazy(() => import("./CategoriesScreen"));
const ProfileScreen = lazy(() => import("./ProfileScreen"));
const SearchScreen = lazy(() => import("./SearchScreen"));
const FavoritesScreen = lazy(() => import("./FavoritesScreen"));
const HistoryScreen = lazy(() => import("./HistoryScreen"));
const AchievementsScreen = lazy(() => import("./AchievementsScreen"));
const StreakScreen = lazy(() => import("./StreakScreen"));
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

/** Routes of the "home" feature: the Home / Categories / Profile tabs and the small hub screens they open. */
export const routes: KidRoute[] = [
  route(KidPaths.home, HomeScreen),
  route(KidPaths.categories, CategoriesScreen),
  route(KidPaths.profile, ProfileScreen),
  route(KidPaths.search, SearchScreen),
  route(KidPaths.favorites, FavoritesScreen),
  route(KidPaths.history, HistoryScreen),
  route(KidPaths.achievements, AchievementsScreen),
  route(KidPaths.streak, StreakScreen),
  route(KidPaths.allGames, AllGamesScreen),
];
