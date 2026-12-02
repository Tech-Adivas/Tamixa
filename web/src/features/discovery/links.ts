/** Where a discovery's related links go on the web (mobile `ExploreLink.route()` in DiscoveryNavGraph.kt). */
import { KidPaths } from "../../kid/paths";
import type { ExploreLink } from "./rules";

/** Existing web destination for each Explore link key (mobile `ExploreLink.route()`). */
export function explorePath(link: ExploreLink): string {
  switch (link) {
    case "tales":
    case "learn":
      return KidPaths.parent.stories;
    case "rhymes":
      return KidPaths.rhymes;
    case "activities":
      return KidPaths.activities;
    case "games":
      return KidPaths.allGames;
    case "today":
      return KidPaths.funAndLearn;
  }
}
