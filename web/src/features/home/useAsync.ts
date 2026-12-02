import { useCallback, useEffect, useRef, useState } from "react";
import { logger } from "../../lib/logger";

export interface AsyncState<T> {
  data: T | null;
  loading: boolean;
  error: boolean;
  reload: () => void;
}

/**
 * Loads `load()` when `key` changes (and on `reload()`), ignoring results that arrive after unmount / a newer load.
 * Failures are logged (no personal data) and surface as `error`.
 */
export function useAsync<T>(load: () => Promise<T>, key: string, scope = "home"): AsyncState<T> {
  const loadRef = useRef(load);
  loadRef.current = load;
  const [state, setState] = useState<{ data: T | null; loading: boolean; error: boolean }>({ data: null, loading: true, error: false });
  const [token, setToken] = useState(0);

  useEffect(() => {
    let active = true;
    setState((s) => ({ data: s.data, loading: true, error: false }));
    loadRef
      .current()
      .then((data) => {
        if (active) setState({ data, loading: false, error: false });
      })
      .catch((err: unknown) => {
        logger.warn(scope, "load failed", { key, err: err instanceof Error ? err.message : String(err) });
        if (active) setState((s) => ({ data: s.data, loading: false, error: true }));
      });
    return () => {
      active = false;
    };
  }, [key, token, scope]);

  const reload = useCallback(() => setToken((t) => t + 1), []);
  return { ...state, reload };
}

/** `true` from the first render for the given media query (e.g. desktop layout); updates on change. */
export function useMediaQuery(query: string): boolean {
  const [matches, setMatches] = useState(() => typeof window !== "undefined" && !!window.matchMedia?.(query).matches);
  useEffect(() => {
    const mq = window.matchMedia?.(query);
    if (!mq) return;
    const on = () => setMatches(mq.matches);
    on();
    mq.addEventListener("change", on);
    return () => mq.removeEventListener("change", on);
  }, [query]);
  return matches;
}
