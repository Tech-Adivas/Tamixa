import type { ReactNode } from "react";
import { useLocation } from "react-router-dom";

/** A new navigation to the same URL (Replay) starts the screen afresh, like mobile's new back-stack entry. */
export function FreshPerVisit({ children }: { children: (key: string) => ReactNode }) {
  return <>{children(useLocation().key)}</>;
}
