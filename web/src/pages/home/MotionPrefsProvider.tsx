import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from "react";

type MotionPrefs = {
  /** System "reduce motion" preference. */
  reduced: boolean;
  /** Decorative motion paused (by the user, or by default when reduced). */
  paused: boolean;
  togglePaused: () => void;
};

const MotionPrefsContext = createContext<MotionPrefs>({ reduced: false, paused: false, togglePaused: () => {} });

const STORAGE_KEY = "tamixa.home.motionPaused";
const QUERY = "(prefers-reduced-motion: reduce)";

function readReduced(): boolean {
  return typeof window !== "undefined" && window.matchMedia?.(QUERY).matches === true;
}

function readStoredPause(): boolean | null {
  try {
    const v = window.localStorage.getItem(STORAGE_KEY);
    return v === null ? null : v === "1";
  } catch {
    return null;
  }
}

export function MotionPrefsProvider({ children }: { children: ReactNode }) {
  const [reduced, setReduced] = useState(readReduced);
  const [userPaused, setUserPaused] = useState<boolean | null>(readStoredPause);

  useEffect(() => {
    const mq = window.matchMedia?.(QUERY);
    if (!mq) return;
    const onChange = () => setReduced(mq.matches);
    mq.addEventListener?.("change", onChange);
    return () => mq.removeEventListener?.("change", onChange);
  }, []);

  const paused = userPaused ?? reduced;

  const togglePaused = useCallback(() => {
    setUserPaused(() => {
      const next = !paused;
      try {
        window.localStorage.setItem(STORAGE_KEY, next ? "1" : "0");
      } catch {
        /* ignore */
      }
      return next;
    });
  }, [paused]);

  const value = useMemo(() => ({ reduced, paused, togglePaused }), [reduced, paused, togglePaused]);
  return <MotionPrefsContext.Provider value={value}>{children}</MotionPrefsContext.Provider>;
}

// eslint-disable-next-line react-refresh/only-export-components
export function useMotionPrefs() {
  return useContext(MotionPrefsContext);
}
