/**
 * Paths inside the Activities feature (web counterparts of mobile `Screen.Activity*`). The entry points other
 * features link to are in `KidPaths`; everything else lives under `/activities/...`.
 */
import { KidPaths } from "../../kid/paths";

const e = encodeURIComponent;

export const ActivityPaths = {
  home: KidPaths.activities,
  category: KidPaths.activitiesCategory,
  details: KidPaths.activityDetails,
  myCreations: KidPaths.myCreations,
  settings: "/activities/settings",
  materials: (activityId: string) => `${KidPaths.activityDetails(activityId)}/materials`,
  tutorial: (activityId: string) => `${KidPaths.activityDetails(activityId)}/tutorial`,
  complete: (activityId: string, creationId: string) => `${KidPaths.activityDetails(activityId)}/complete/${e(creationId)}`,
  photo: (activityId: string, creationId: string) => `${KidPaths.activityDetails(activityId)}/photo/${e(creationId)}`,
  noticing: (activityId: string, creationId: string) => `${KidPaths.activityDetails(activityId)}/noticing/${e(creationId)}`,
  creation: (creationId: string) => `${KidPaths.myCreations}/${e(creationId)}`,
} as const;

/** Route patterns for routes.tsx (same shapes as the builders above). */
export const ActivityRoutePatterns = {
  home: KidPaths.activities,
  category: "/activities/category/:category",
  settings: "/activities/settings",
  details: "/activities/activity/:activityId",
  materials: "/activities/activity/:activityId/materials",
  tutorial: "/activities/activity/:activityId/tutorial",
  complete: "/activities/activity/:activityId/complete/:creationId",
  photo: "/activities/activity/:activityId/photo/:creationId",
  noticing: "/activities/activity/:activityId/noticing/:creationId",
  myCreations: KidPaths.myCreations,
  creation: "/activities/creations/:creationId",
} as const;
