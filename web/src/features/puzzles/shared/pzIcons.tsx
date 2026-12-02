/** Extra puzzle icons (inline SVG, same style as kid Icons). */
import type { ReactNode } from "react";

// ---------- extra icons (inline SVG, same style as kid Icons) ----------
const svg = (children: ReactNode, size = 24) => (
  <svg viewBox="0 0 24 24" width={size} height={size} fill="none" stroke="currentColor" strokeWidth={2.2} strokeLinecap="round" strokeLinejoin="round" aria-hidden>
    {children}
  </svg>
);

export const PzIcons = {
  RotateRight: () => svg(<><path d="M20 12a8 8 0 1 1-2.6-5.9" /><path d="M20 4v5h-5" /></>),
  Flip: () => svg(<><path d="M12 3v18" strokeDasharray="2 3" /><path d="M9 7 3 17h6z" /><path d="M15 7l6 10h-6z" fill="currentColor" /></>),
  Replay: () => svg(<><path d="M4 12a8 8 0 1 0 2.6-5.9" /><path d="M4 4v5h5" /><path d="M10.5 9.5v5l4-2.5z" fill="currentColor" /></>),
  GridView: () => svg(<><rect x="4" y="4" width="7" height="7" rx="1.5" /><rect x="13" y="4" width="7" height="7" rx="1.5" /><rect x="4" y="13" width="7" height="7" rx="1.5" /><rect x="13" y="13" width="7" height="7" rx="1.5" /></>),
  VolumeOff: () => svg(<><path d="M4 9v6h4l5 4V5L8 9z" /><path d="M17 9l5 6M22 9l-5 6" /></>),
  TouchApp: () => svg(<><path d="M9 11V5.5a1.5 1.5 0 0 1 3 0V11" /><path d="M12 10.5a1.5 1.5 0 0 1 3 0V12a1.5 1.5 0 0 1 3 0v3a6 6 0 0 1-6 6h-.5a6 6 0 0 1-5-2.7L4 14.5a1.5 1.5 0 0 1 2.4-1.8L9 15" /></>),
  Timer: () => svg(<><circle cx="12" cy="13" r="8" /><path d="M12 9v4l2.5 1.5M9 2h6" /></>),
  Cards: () => svg(<><rect x="3" y="6" width="12" height="15" rx="2" /><path d="M8 3h11a2 2 0 0 1 2 2v13" /></>),
};
