import { lazy, Suspense, type ReactElement } from "react";
import type { KidRoute } from "../../kid/routes";
import { KidPaths } from "../../kid/paths";
import { Page, Skeleton } from "../../kid/ui";
import { rhymePaths } from "./paths";

const RhymesLibrary = lazy(() => import("./RhymesLibrary"));
const RhymePlayer = lazy(() => import("./RhymePlayer"));
const RhymesCatcherHome = lazy(() => import("./RhymesCatcherHome"));
const RhymeCatcherSession = lazy(() => import("./RhymeCatcherSession"));

const fallback = (
  <Page>
    <Skeleton height={64} style={{ marginTop: 16 }} />
    <Skeleton height={180} style={{ marginTop: 14, borderRadius: 24 }} />
  </Page>
);

const lazyEl = (el: ReactElement) => <Suspense fallback={fallback}>{el}</Suspense>;

/** Routes of the "rhymes" feature: library, player, Rhymes Catcher home and one Rhymes Catcher session. */
export const routes: KidRoute[] = [
  { path: KidPaths.rhymes, element: lazyEl(<RhymesLibrary />) },
  { path: rhymePaths.player(":id"), element: lazyEl(<RhymePlayer />), fullScreen: true },
  { path: KidPaths.rhymeCatcher, element: lazyEl(<RhymesCatcherHome />) },
  { path: rhymePaths.session(":id"), element: lazyEl(<RhymeCatcherSession />), fullScreen: true },
];
