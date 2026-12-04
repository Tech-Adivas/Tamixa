/** Crisis-help interface text, read from the generated mobile strings in the current kid-app language. */
import { getLanguage } from "../../kid/i18n";
import { CRISIS_STRINGS } from "./content";

type Key = keyof typeof CRISIS_STRINGS;
export const t = (key: Key): string => CRISIS_STRINGS[key][getLanguage()] ?? CRISIS_STRINGS[key].en;
