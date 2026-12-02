/**
 * Path check for the admin API proxy (app/api/[...path]/route.ts). Next.js decodes each catch-all segment, so an
 * encoded traversal such as `v1%2F..%2F..%2Factuator` arrives as one segment containing "/" and "..", and the URL
 * parser later strips tabs/newlines (`.%09.` → `..`). So this is an allowlist, not a denylist: every segment must be a
 * plain name made of URL-safe characters and must not be "." or "..".
 */
const SAFE_SEGMENT = /^[A-Za-z0-9._~-]+$/;

export function isSafeProxyPath(segments: string[]): boolean {
  return segments.length > 0 && segments.every((s) => SAFE_SEGMENT.test(s) && s !== "." && s !== "..");
}

/**
 * The backend URL for a proxied request, or null when it would not stay under `/api/v1/` on the backend origin.
 * Segments are re-encoded, and the final URL is resolved and checked (defence in depth on top of [isSafeProxyPath]).
 */
export function buildProxyUrl(base: string, segments: string[], search: string): string | null {
  if (!isSafeProxyPath(segments)) return null;
  const raw = `${base}/api/${segments.map(encodeURIComponent).join("/")}${search}`;
  try {
    const resolved = new URL(raw);
    const baseUrl = new URL(base);
    const basePath = baseUrl.pathname.replace(/\/+$/, "");
    if (resolved.origin !== baseUrl.origin) return null;
    if (!resolved.pathname.startsWith(`${basePath}/api/v1/`)) return null;
    return resolved.toString();
  } catch {
    return null;
  }
}
