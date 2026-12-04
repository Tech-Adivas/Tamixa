/** Colour data shared by the puzzle games (confetti and hub card styles). */

/** Tangram piece colours, used by the falling confetti. */
export const CONFETTI_COLORS = ["#4FB3F6", "#FF9A3C", "#FF6FA8", "#3B4FB0", "#FFD23F", "#4FD1A5", "#FF7B6B"];

/** Colours of a Word Detective / hub game card (mobile `HubCardStyle`). */
export interface HubStyle {
  glow: string;
  button: readonly [string, string, string];
  buttonDepth: string;
  platform: string;
  progress: readonly [string, string];
}

export const DetectiveStyle: HubStyle = { glow: "#818CF8", button: ["#A5B4FC", "#6366F1", "#4338CA"], buttonDepth: "#312E81", platform: "#818CF8", progress: ["#C7D2FE", "#6366F1"] };
export const EnglishCardStyle: HubStyle = { glow: "#22D3EE", button: ["#6EF0E0", "#14C3D6", "#0B8FB0"], buttonDepth: "#075E78", platform: "#22D3EE", progress: ["#7DF9FF", "#14B8D6"] };
export const TamilCardStyle: HubStyle = { glow: "#FF9A5B", button: ["#FFB86B", "#FF7A45", "#D9468F"], buttonDepth: "#8E2A5E", platform: "#FF9A3C", progress: ["#FFC16B", "#FF5E7E"] };
export const CatcherHeroStyle: HubStyle = { glow: "#E879F9", button: ["#F0ABFC", "#D946EF", "#9333EA"], buttonDepth: "#6B21A8", platform: "#E879F9", progress: ["#F9A8D4", "#D946EF"] };
