/**
 * The site's one footer, under every public page (home, Experience, Stories and its sections, Family Circle,
 * About, sign-in, Privacy, Terms): the Tamixa line, the main pages, and the legal pages. Not in the kids' app (it
 * has its own menu) or inside a story player. Styles: siteFooter.css, in the site's dark green and gold.
 */
import { Link, useLocation } from "react-router-dom";
import "./siteFooter.css";

/** The public pages the footer sits under (exact addresses, or the start of one ending in "/"). */
const PUBLIC = [
  "/",
  "/experience",
  "/stories",
  "/stories/",
  "/family-circle",
  "/favourites",
  "/about",
  "/login",
  "/register",
  "/privacy",
  "/terms",
];

function isPublic(pathname: string) {
  return PUBLIC.some((p) =>
    p.endsWith("/") && p !== "/" ? pathname.startsWith(p) : pathname === p,
  );
}

export function SiteFooter() {
  const { pathname } = useLocation();
  if (!isPublic(pathname)) return null;
  return (
    <footer className="site-footer">
      <div className="site-footer-in">
        <div className="site-footer-brand">
          <Link to="/" className="site-footer-logo" aria-label="Tamixa home">
            <img src="/tamixa-app-icon.png" alt="" width={30} height={30} />
            <span>TAMIXA</span>
          </Link>
          <p>Tamil stories for children and families.</p>
        </div>
        <nav className="site-footer-links" aria-label="Footer">
          <Link to="/stories">Stories</Link>
          <Link to="/family-circle">Family Circle</Link>
          <Link to="/experience">Marutham</Link>
          <Link to="/about">About Us</Link>
        </nav>
        <nav
          className="site-footer-links site-footer-links--small"
          aria-label="Legal"
        >
          <Link to="/privacy">Privacy Policy</Link>
          <Link to="/terms">Terms of Service</Link>
          <Link to="/login">Sign In</Link>
        </nav>
      </div>
      <p className="site-footer-copy">© {new Date().getFullYear()} Tamixa</p>
    </footer>
  );
}
