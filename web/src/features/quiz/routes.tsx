import { lazy, Suspense, type ReactNode } from "react";
import type { KidRoute } from "../../kid/routes";
import { Skeleton } from "../../kid/ui";

const QuizScreen = lazy(() => import("./QuizScreen"));

const wrap = (node: ReactNode) => <Suspense fallback={<Skeleton height={240} style={{ margin: 16 }} />}>{node}</Suspense>;

/** Story quiz route (mobile `Screen.Quiz` — storyId and childId). */
export const routes: KidRoute[] = [{ path: "/quiz/:storyId/:childId" /* = KidPaths.quiz(storyId, childId) */, element: wrap(<QuizScreen />) }];
