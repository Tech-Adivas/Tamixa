import { lazy, Suspense, type ReactNode } from "react";
import type { KidRoute } from "../../kid/routes";
import { KidPaths } from "../../kid/paths";
import { Skeleton } from "../../kid/ui";

const WelcomeScreen = lazy(() => import("./WelcomeScreen"));

const wrap = (node: ReactNode) => <Suspense fallback={<Skeleton height={320} style={{ margin: 16 }} />}>{node}</Suspense>;

/** First-run language choice and welcome tour. */
export const routes: KidRoute[] = [{ path: KidPaths.welcome, element: wrap(<WelcomeScreen />), fullScreen: true }];
