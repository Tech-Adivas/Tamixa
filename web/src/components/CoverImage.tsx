/**
 * A story cover that shows `fallback` instead of a broken-image icon when there is no picture
 * or the file cannot be loaded (for example, a cover not yet uploaded to storage).
 */
import { useState, type ReactNode } from "react";

export function CoverImage({ src, fallback, className }: { src: string | null | undefined; fallback: ReactNode; className?: string }) {
  const [failedSrc, setFailedSrc] = useState<string | null>(null);
  if (!src || failedSrc === src) return <>{fallback}</>;
  return <img src={src} alt="" loading="lazy" className={className} onError={() => setFailedSrc(src)} />;
}
