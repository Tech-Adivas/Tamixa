/**
 * The home page's top bar (MaruthamNav) for every other page (sign-in screens, Privacy, Terms, the old home
 * page, 404 and the app pages), so the whole site shares one bar. Placeholder buttons (search,
 * notifications) show a short "coming soon" note.
 */
import { useEffect, useState } from "react";
import { MaruthamNav } from "../pages/MaruthamNav";
import "../pages/maruthamHome.css";

/** `overlay` floats the bar over a full-height page (sign-in screens) instead of pushing it down. */
export function SiteNav({ overlay = false }: { overlay?: boolean }) {
  const [note, setNote] = useState<string | null>(null);
  useEffect(() => {
    if (!note) return;
    const t = window.setTimeout(() => setNote(null), 2600);
    return () => window.clearTimeout(t);
  }, [note]);
  const soon = (what: string) => () => setNote(`${what} is coming soon.`);

  return (
    <div className={`dh dh--bar${overlay ? " dh--overlay" : ""}`}>
      <MaruthamNav label="Site" onSoon={soon} />
      {note ? (
        <p className="dh-note" role="status">
          {note}
        </p>
      ) : null}
    </div>
  );
}
