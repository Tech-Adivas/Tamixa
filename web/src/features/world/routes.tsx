import { lazy, Suspense, type ReactNode } from "react";
import type { KidRoute } from "../../kid/routes";
import { KidPaths } from "../../kid/paths";
import { Skeleton } from "../../kid/ui";

const WorldGlobeScreen = lazy(() => import("./WorldGlobeScreen"));
const WorldQuizScreen = lazy(() => import("./WorldQuizScreen"));

const wrap = (node: ReactNode) => <Suspense fallback={<Skeleton height={420} style={{ margin: 16 }} />}>{node}</Suspense>;

/** General Knowledge → World: the globe, then a continent's question-and-answer cards. */
export const routes: KidRoute[] = [
  { path: KidPaths.world, element: wrap(<WorldGlobeScreen />) },
  { path: "/world/:continentId", element: wrap(<WorldQuizScreen />) },
];
