/**
 * Round back button (the app's own style), for pages that have no header of their own: the parent pages
 * (Stories, Settings, Voice, Avatar, Subscription, Dashboard, Life Readiness) and Privacy and Terms.
 * Goes back one page; when the page was opened directly (nothing to go back to), it goes to `fallback`.
 */
import { useLocation, useNavigate } from "react-router-dom";
import { ChevronLeft } from "lucide-react";

export function BackButton({ fallback }: { fallback: string }) {
  const navigate = useNavigate();
  const location = useLocation();
  // React Router marks the first page of a visit with the key "default".
  const canGoBack = location.key !== "default";
  return (
    <button type="button" className="page-back" aria-label="Back" onClick={() => (canGoBack ? navigate(-1) : navigate(fallback))}>
      <ChevronLeft size={24} aria-hidden />
    </button>
  );
}
