import type { KidRoute } from "./routes";
import { routes as home } from "../features/home/routes";
import { routes as daily } from "../features/daily/routes";
import { routes as discovery } from "../features/discovery/routes";
import { routes as activities } from "../features/activities/routes";
import { routes as abacus } from "../features/abacus/routes";
import { routes as puzzles } from "../features/puzzles/routes";
import { routes as rhymes } from "../features/rhymes/routes";

/** Every kid-experience route, rendered by App.tsx inside KidShell behind login. */
export const kidRoutes: KidRoute[] = [...home, ...daily, ...discovery, ...activities, ...abacus, ...puzzles, ...rhymes];
