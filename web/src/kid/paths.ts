/**
 * Canonical kid-experience paths (web counterparts of mobile `Screen` routes). Features link to each other only
 * through these, never by importing another feature's components.
 */
export const KidPaths = {
  home: "/home",
  categories: "/categories",
  funAndLearn: "/fun",
  dailyItem: (id: number | string) => `/fun/item/${id}`,
  profile: "/profile",
  search: "/search",
  favorites: "/favorites",
  history: "/history",
  achievements: "/achievements",
  streak: "/streak",
  allGames: "/games",

  doYouKnow: (id: string) => `/do-you-know/${encodeURIComponent(id)}`,
  myDiscoveries: "/my-discoveries",

  activities: "/activities",
  activitiesCategory: (id: string) => `/activities/category/${encodeURIComponent(id)}`,
  activityDetails: (id: string) => `/activities/activity/${encodeURIComponent(id)}`,
  myCreations: "/activities/creations",

  abacus: "/abacus",
  tangram: "/tangram",
  memoryMatch: "/memory-match",
  wordDetective: "/word-detective",
  rhymes: "/rhymes",
  rhymeCatcher: "/rhyme-catcher",

  /** Existing parent pages (old AppLayout). */
  parent: {
    stories: "/stories",
    dashboard: "/dashboard",
    lifeReadiness: "/life-readiness",
    subscription: "/subscription",
    voice: "/voice",
    avatar: "/avatar",
    settings: "/settings",
  },
} as const;
