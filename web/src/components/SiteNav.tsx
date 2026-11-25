/**
 * The home page's top bar for every other page (public pages and the signed-in app), so the whole
 * site shares one header. It carries the home page's look and follows the shared Light/Dark choice.
 */
import { HomeNav, type AppNavLink } from "../pages/home/HomeNav";
import { useAppearance } from "../kid/theme";
import "../pages/home/home.css";

/** `overlay` floats the bar over a full-height page (sign-in screens) instead of pushing it down. */
export function SiteNav({ overlay = false, appLinks }: { overlay?: boolean; appLinks?: AppNavLink[] }) {
  const appearance = useAppearance();
  return (
    <div className={`tx-home tx-home--bar${overlay ? " tx-home--overlay" : ""}`} data-appearance={appearance}>
      <HomeNav onHome={false} appLinks={appLinks} />
    </div>
  );
}
