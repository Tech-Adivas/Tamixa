/**
 * Addresses for Stories (once Kadhaikalam, கதைக்களம்; its old /kadhaikalam addresses redirect here) and its sections: Ethir Puthir (எதிர் புதிர்), where the
 * one-event-many-eyes stories live, Solliyadi (சொல்லியடி), the decision stories, and
 * Kadhaiyodu Vilaiyadu (கதையோடு விளையாடு), the hands-on Learn with Tamixa stories. The old /rashomon addresses redirect here (App.tsx).
 */
export const KADHAIKALAM_PATH = "/stories";
export const ETHIR_PUTHIR_PATH = `${KADHAIKALAM_PATH}/ethir-puthir`;
export const SOLLIYADI_PATH = `${KADHAIKALAM_PATH}/solliyadi`;
export const KADHAIYODU_VILAIYADU_PATH = `${KADHAIKALAM_PATH}/kadhaiyodu-vilaiyadu`;
/** Kathai Kelu (கதை கேளு): imaginative tales, told scene after scene. */
export const KATHAI_KELU_PATH = `${KADHAIKALAM_PATH}/kathai-kelu`;
/** Ethirneechal (எதிர்நீச்சல்): true stories of inspiring people who swam against the current. */
export const ETHIRNEECHAL_PATH = `${KADHAIKALAM_PATH}/ethirneechal`;

/** A story's every-side page. */
export function ethirPuthirStoryPath(storyId: string) {
  return `${ETHIR_PUTHIR_PATH}/${encodeURIComponent(storyId)}`;
}
