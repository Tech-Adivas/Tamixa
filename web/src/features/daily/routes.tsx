import { lazy, Suspense } from "react";
import type { KidRoute } from "../../kid/routes";
import { KidPaths } from "../../kid/paths";
import { Page, Skeleton } from "../../kid/ui";

const FunAndLearnScreen = lazy(() => import("./FunAndLearnScreen"));
const DailyItemScreen = lazy(() => import("./DailyItemScreen"));

const fallback = (
  <Page>
    <Skeleton height={64} style={{ marginTop: 16 }} />
    <Skeleton height={180} style={{ marginTop: 14, borderRadius: 24 }} />
  </Page>
);

/** Routes of the "daily" feature: Fun & Learn tab and the Daily Discovery item screen. */
export const routes: KidRoute[] = [
  {
    path: KidPaths.funAndLearn,
    element: (
      <Suspense fallback={fallback}>
        <FunAndLearnScreen />
      </Suspense>
    ),
  },
  {
    path: KidPaths.dailyItem(":id"),
    element: (
      <Suspense fallback={fallback}>
        <DailyItemScreen />
      </Suspense>
    ),
    fullScreen: true,
  },
];
