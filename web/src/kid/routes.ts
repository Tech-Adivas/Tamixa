import type { ReactNode } from "react";

/**
 * One kid-experience route. Each feature exports `routes: KidRoute[]` from `src/features/<name>/routes.tsx`;
 * `src/kid/allRoutes.ts` collects them and App.tsx renders them inside [KidShell] behind login.
 */
export interface KidRoute {
  /** react-router path, e.g. "/abacus/play/:level" (see KidPaths for the base paths). */
  path: string;
  element: ReactNode;
  /** Hide the bottom bar / side rail (games, full-screen players). */
  fullScreen?: boolean;
}
