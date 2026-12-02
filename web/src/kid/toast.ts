/** Global toast messages; `ToastHost` (kid/ui.tsx) renders them. */
type ToastListener = (msg: string | null) => void;
const toastListeners = new Set<ToastListener>();
let toastTimer: ReturnType<typeof setTimeout> | undefined;

/** Show a short message at the bottom (e.g. "Coming soon!"). */
export function showToast(message: string) {
  toastListeners.forEach((l) => l(message));
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => toastListeners.forEach((l) => l(null)), 2400);
}

/** Subscribe to toast changes (`null` hides the toast). Returns an unsubscribe function. */
export function subscribeToast(listener: ToastListener): () => void {
  toastListeners.add(listener);
  return () => {
    toastListeners.delete(listener);
  };
}
