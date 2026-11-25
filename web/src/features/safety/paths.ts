/** Crisis help routes (web counterparts of mobile `Screen.CrisisHelp` and `Screen.CrisisNavigator`). */
import { KidPaths } from "../../kid/paths";

export const SafetyPaths = {
  help: KidPaths.crisisHelp,
  steps: "/crisis-help/steps",
} as const;
