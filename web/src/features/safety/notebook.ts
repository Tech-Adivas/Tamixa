import { createStoredStore } from "../../kid/storage";

/** The safety notebook stays in this browser only and is never sent to Tamixa (same promise as the mobile notebook). */
export const notebookStore = createStoredStore<string>("tamixa_safety_notebook", "");
