import { lazy, Suspense, type ReactNode } from "react";
import type { KidRoute } from "../../kid/routes";
import { Skeleton } from "../../kid/ui";
import { SafetyPaths } from "./paths";

const CrisisHelpScreen = lazy(() => import("./CrisisHelpScreen"));
const CrisisNavigatorScreen = lazy(() => import("./CrisisNavigatorScreen"));

const wrap = (node: ReactNode) => <Suspense fallback={<Skeleton height={240} style={{ margin: 16 }} />}>{node}</Suspense>;

/** Crisis help & safety routes. */
export const routes: KidRoute[] = [
  { path: SafetyPaths.help, element: wrap(<CrisisHelpScreen />) },
  { path: SafetyPaths.steps, element: wrap(<CrisisNavigatorScreen />) },
];
