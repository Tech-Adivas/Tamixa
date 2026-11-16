export const TAMIL_FONT = '"Baloo Thambi 2", "Noto Sans Tamil", "Nirmala UI", "Latha", sans-serif';

let fontsReady: Promise<void> | null = null;

/** Resolves once the Tamil display font is loaded (or after 2.5s), so canvases draw with it. */
export function ensureTamilFont(): Promise<void> {
  if (fontsReady) return fontsReady;
  const loads =
    typeof document !== "undefined" && document.fonts
      ? Promise.all([
          document.fonts.load(`700 48px "Baloo Thambi 2"`, "அஆஇ"),
          document.fonts.load(`800 48px "Baloo Thambi 2"`, "அஆஇ"),
        ]).then(() => undefined)
      : Promise.resolve();
  fontsReady = Promise.race([loads, new Promise<void>((r) => setTimeout(r, 2500))]).catch(() => undefined);
  return fontsReady;
}
