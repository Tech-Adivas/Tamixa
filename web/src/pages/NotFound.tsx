import { useEffect } from "react";
import { Link, useLocation } from "react-router-dom";
import { ArrowLeft, Home as HomeIcon, Library, LogIn } from "lucide-react";
import { useOptionalAuth } from "../contexts/AuthContext";
import { KidPaths } from "../kid/paths";
import "./notFound.css";

/** Shown for any address the app does not know, so nobody lands on a blank page. */
export default function NotFound() {
  const { pathname } = useLocation();
  const signedIn = Boolean(useOptionalAuth()?.user);

  useEffect(() => {
    const previous = document.title;
    document.title = "Page not found · Tamixa";
    return () => {
      document.title = previous;
    };
  }, []);

  return (
    <main className="nf" aria-labelledby="nf-title">
      <div className="nf-card">
        <p className="nf-code" aria-hidden>
          404
        </p>
        <h1 id="nf-title" className="nf-title">
          <span lang="ta">பக்கம் கிடைக்கவில்லை</span>
          Page not found
        </h1>
        <p className="nf-text">
          We couldn&apos;t find <code className="nf-path">{pathname}</code>. The link may be mistyped, or the page may have moved.
        </p>
        <div className="nf-actions">
          <Link to="/" className="nf-btn nf-btn--primary">
            <HomeIcon size={18} aria-hidden /> Go to the home page
          </Link>
          {signedIn ? (
            <Link to={KidPaths.home} className="nf-btn">
              <Library size={18} aria-hidden /> My library
            </Link>
          ) : (
            <Link to="/login" className="nf-btn">
              <LogIn size={18} aria-hidden /> Sign in
            </Link>
          )}
        </div>
        <button type="button" className="nf-back" onClick={() => window.history.back()}>
          <ArrowLeft size={16} aria-hidden /> Go back
        </button>
      </div>
    </main>
  );
}
