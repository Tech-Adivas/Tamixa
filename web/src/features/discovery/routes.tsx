import { lazy, Suspense, type ReactNode } from "react";
import type { KidRoute } from "../../kid/routes";
import { KidPaths } from "../../kid/paths";
import { Skeleton } from "../../kid/ui";

const DoYouKnowScreen = lazy(() => import("./DoYouKnowScreen"));
const MyDiscoveriesScreen = lazy(() => import("./MyDiscoveriesScreen"));

const wrap = (node: ReactNode) => <Suspense fallback={<Skeleton height={240} style={{ margin: 16 }} />}>{node}</Suspense>;

/** Routes of the "Do You Know?" daily discovery feature. */
export const routes: KidRoute[] = [
  { path: "/do-you-know/:id" /* = KidPaths.doYouKnow(id) */, element: wrap(<DoYouKnowScreen />), fullScreen: true },
  { path: KidPaths.myDiscoveries, element: wrap(<MyDiscoveriesScreen />) },
];
