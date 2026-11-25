import { createStoredStore } from "../../kid/storage";

/** Set once the first-run welcome (language + tour) has been finished or skipped on this browser, like mobile's first launch. */
export const welcomeDone = createStoredStore<boolean>("tamixa_welcome_done", false);
