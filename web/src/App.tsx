import { useState, lazy, Suspense } from "react";
import {
  BrowserRouter,
  Routes,
  Route,
  Navigate,
  useLocation,
  useParams,
} from "react-router-dom";
import { AuthProvider, useAuth } from "./contexts/AuthContext";

/** The website home page (the Marutham "Enter a World" page) is open to everyone. */
function RootRoute() {
  return (
    <Suspense fallback={<AppLoading />}>
      <MaruthamHome />
    </Suspense>
  );
}
import { ErrorBoundary } from "./components/ErrorBoundary";
import { AppLoading } from "./components/AppLoading";
import { SiteFooter } from "./components/SiteFooter";
import { TamixaSplash } from "./components/TamixaSplash";
import Home from "./pages/Home";
import Login from "./pages/Login";
import Register from "./pages/Register";
import MagicLinkVerify from "./pages/MagicLinkVerify";
import Privacy from "./pages/Privacy";
import Terms from "./pages/Terms";
import NotFound from "./pages/NotFound";
// The public home page ("Enter a World", Marutham). The previous home page stays at /old-home.
const MaruthamHome = lazy(() => import("./pages/MaruthamHome"));
const Experience = lazy(() => import("./pages/Experience"));
const FamilyCircle = lazy(() => import("./pages/FamilyCircle"));
// Loaded with the app (not on demand), so no "Setting the stage…" screen flashes before its film opening.
import About from "./pages/About";
const RashomonStories = lazy(() => import("./pages/rashomon/RashomonStories"));
const Kadhaikalam = lazy(() => import("./pages/kadhaikalam/Kadhaikalam"));
const Solliyadi = lazy(() => import("./pages/kadhaikalam/Solliyadi"));
const KathaiKelu = lazy(() => import("./pages/kadhaikalam/KathaiKelu"));
const Favourites = lazy(() => import("./pages/kadhaikalam/Favourites"));
const KadhaiyoduVilaiyadu = lazy(
  () => import("./pages/kadhaikalam/KadhaiyoduVilaiyadu"),
);
const Ethirneechal = lazy(() => import("./pages/kadhaikalam/Ethirneechal"));
import { SiteNav } from "./components/SiteNav";
import { BackButton } from "./components/BackButton";
import { GlassReveal } from "./components/GlassReveal";
import { CursorDots } from "./components/CursorDots";

const Dashboard = lazy(() => import("./pages/Dashboard"));
const Stories = lazy(() => import("./pages/Stories"));
const Subscription = lazy(() => import("./pages/Subscription"));
const Voice = lazy(() => import("./pages/Voice"));
const Avatar = lazy(() => import("./pages/Avatar"));
const Settings = lazy(() => import("./pages/Settings"));
const LifeReadinessDashboard = lazy(
  () => import("./pages/LifeReadinessDashboard"),
);
import { ROUTES } from "./lib/appRoutes";
import { KidShell } from "./kid/KidShell";
import { KidPaths } from "./kid/paths";
import {
  ETHIR_PUTHIR_PATH,
  ETHIRNEECHAL_PATH,
  KADHAIYODU_VILAIYADU_PATH,
  SOLLIYADI_PATH,
  KATHAI_KELU_PATH,
  KADHAIKALAM_PATH,
  ethirPuthirStoryPath,
} from "./pages/rashomon/paths";
import { kidRoutes } from "./kid/allRoutes";
import "./index.css";

/** The Stories section's old address: /kadhaikalam/... → /stories/... (same section, same query). */
function OldStoriesAddress() {
  const { pathname, search, hash } = useLocation();
  return <Navigate to={KADHAIKALAM_PATH + pathname.slice("/kadhaikalam".length) + search + hash} replace />;
}

/**
 * The kids' library used to be at /stories (?tab=, ?resume=, ?hub=...); a link like that still opens it at its new
 * address. A plain /stories is the website's Stories page.
 */
function StoriesPage({ children }: { children: React.ReactNode }) {
  const { search, hash } = useLocation();
  if (/[?&](tab|resume|hub|source|story)=/.test(search))
    return <Navigate to={KidPaths.parent.stories + search + hash} replace />;
  return <>{children}</>;
}

function ProtectedRoute({ children }: { children: React.ReactNode }) {
  const { user, loading } = useAuth();
  const location = useLocation();
  if (loading) return <AppLoading />;
  if (!user)
    return <Navigate to="/login" state={{ from: location.pathname }} replace />;
  // Parent pages open inside the kids' app layout, so the same menu (Home, Categories, Fun & Learn, Profile)
  // is on every page, as in the mobile app. Stories sits under Home; the rest are listed under Profile.
  const activeTab = location.pathname.startsWith(KidPaths.parent.stories)
    ? KidPaths.home
    : KidPaths.profile;
  return (
    <KidShell activeTab={activeTab}>
      <div className="app-shell-main parent-page">
        <BackButton fallback={KidPaths.home} />
        <Suspense fallback={<AppLoading />}>{children}</Suspense>
      </div>
    </KidShell>
  );
}

/** Kid experience (app UI): login required, rendered in the themed KidShell instead of the parent sidebar layout. */
function KidRoute({
  children,
  fullScreen,
}: {
  children: React.ReactNode;
  fullScreen?: boolean;
}) {
  const { user, loading } = useAuth();
  const location = useLocation();
  if (loading) return <AppLoading />;
  if (!user)
    return <Navigate to="/login" state={{ from: location.pathname }} replace />;
  return (
    <KidShell fullScreen={fullScreen}>
      <Suspense fallback={<AppLoading />}>{children}</Suspense>
    </KidShell>
  );
}

/** Public pages other than the home page: the home page's top bar above the page. */
function WithSiteNav({
  children,
  overlay,
  back,
}: {
  children: React.ReactNode;
  overlay?: boolean;
  back?: boolean;
}) {
  return (
    <>
      <SiteNav overlay={overlay} />
      {back ? (
        <div className="page-back-row">
          <BackButton fallback="/" />
        </div>
      ) : null}
      {children}
    </>
  );
}

function PublicRoute({ children }: { children: React.ReactNode }) {
  const { user, loading } = useAuth();
  if (loading) return <AppLoading />;
  if (user) return <Navigate to={KidPaths.home} replace />;
  return <>{children}</>;
}

/** /rashomon/<story> → the story's page in Ethir Puthir. */
function OldStoryRedirect() {
  const { storyId = "" } = useParams();
  return <Navigate to={ethirPuthirStoryPath(storyId)} replace />;
}

function AppRoutes() {
  return (
    <Routes>
      <Route path="/" element={<RootRoute />} />
      <Route
        path="/experience"
        element={
          <Suspense fallback={<AppLoading />}>
            <Experience />
          </Suspense>
        }
      />
      <Route
        path="/family-circle"
        element={
          <Suspense fallback={<AppLoading />}>
            <FamilyCircle />
          </Suspense>
        }
      />
      <Route path="/about" element={<About />} />
      {/* Kadhaikalam and its Ethir Puthir section (the one-event-many-eyes stories). */}
      <Route
        path={KADHAIKALAM_PATH}
        element={
          <StoriesPage>
            <Suspense fallback={<AppLoading />}>
              <Kadhaikalam />
            </Suspense>
          </StoriesPage>
        }
      />
      <Route path="/kadhaikalam/*" element={<OldStoriesAddress />} />
      {/* My favourites (the ♥ in the top bar), for signed-in users. */}
      <Route
        path="/favourites"
        element={
          <Suspense fallback={<AppLoading />}>
            <Favourites />
          </Suspense>
        }
      />
      <Route
        path={KADHAIYODU_VILAIYADU_PATH}
        element={
          <Suspense fallback={<AppLoading />}>
            <KadhaiyoduVilaiyadu />
          </Suspense>
        }
      />
      <Route
        path={ETHIRNEECHAL_PATH}
        element={
          <Suspense fallback={<AppLoading />}>
            <Ethirneechal />
          </Suspense>
        }
      />
      <Route
        path={SOLLIYADI_PATH}
        element={
          <Suspense fallback={<AppLoading />}>
            <Solliyadi />
          </Suspense>
        }
      />
      <Route
        path={KATHAI_KELU_PATH}
        element={
          <Suspense fallback={<AppLoading />}>
            <KathaiKelu />
          </Suspense>
        }
      />
      {[ETHIR_PUTHIR_PATH, `${ETHIR_PUTHIR_PATH}/:storyId`].map((path) => (
        <Route
          key={path}
          path={path}
          element={
            <Suspense fallback={<AppLoading />}>
              <RashomonStories />
            </Suspense>
          }
        />
      ))}
      {/* The stories' earlier addresses. */}
      <Route
        path="/rashomon"
        element={<Navigate to={ETHIR_PUTHIR_PATH} replace />}
      />
      <Route path="/rashomon/:storyId" element={<OldStoryRedirect />} />
      {/* The previous home page, kept at its own address. */}
      <Route path="/old-home" element={<Home />} />
      <Route
        path="/privacy"
        element={
          <WithSiteNav back>
            <Privacy />
          </WithSiteNav>
        }
      />
      <Route
        path="/terms"
        element={
          <WithSiteNav back>
            <Terms />
          </WithSiteNav>
        }
      />
      <Route
        path="/auth/magic-link"
        element={
          <WithSiteNav overlay>
            <MagicLinkVerify />
          </WithSiteNav>
        }
      />
      {/* The old library home address now opens the home page. */}
      <Route path="/home" element={<Navigate to="/" replace />} />
      {kidRoutes.map((r) => (
        <Route
          key={r.path}
          path={r.path}
          element={<KidRoute fullScreen={r.fullScreen}>{r.element}</KidRoute>}
        />
      ))}
      <Route
        path="/login"
        element={
          <PublicRoute>
            <WithSiteNav overlay>
              <Login />
            </WithSiteNav>
          </PublicRoute>
        }
      />
      <Route
        path="/register"
        element={
          <PublicRoute>
            <WithSiteNav overlay>
              <Register />
            </WithSiteNav>
          </PublicRoute>
        }
      />
      <Route
        path="/dashboard"
        element={
          <ProtectedRoute>
            <Dashboard />
          </ProtectedRoute>
        }
      />
      <Route
        path={KidPaths.parent.stories}
        element={
          <ProtectedRoute>
            <Stories />
          </ProtectedRoute>
        }
      />
      <Route
        path="/subscription"
        element={
          <ProtectedRoute>
            <Subscription />
          </ProtectedRoute>
        }
      />
      <Route
        path="/voice"
        element={
          <ProtectedRoute>
            <Voice />
          </ProtectedRoute>
        }
      />
      <Route
        path="/avatar"
        element={
          <ProtectedRoute>
            <Avatar />
          </ProtectedRoute>
        }
      />
      <Route
        path="/settings"
        element={
          <ProtectedRoute>
            <Settings />
          </ProtectedRoute>
        }
      />
      <Route
        path={ROUTES.lifeReadiness}
        element={
          <ProtectedRoute>
            <LifeReadinessDashboard />
          </ProtectedRoute>
        }
      />
      {/* Any address the app does not know. */}
      <Route
        path="*"
        element={
          <WithSiteNav overlay>
            <NotFound />
          </WithSiteNav>
        }
      />
    </Routes>
  );
}

/** The splash plays once per browser session (the first page opened), not on every page load. */
const SPLASH_SEEN = "tamixa.splashSeen";
function splashSeen() {
  try {
    return sessionStorage.getItem(SPLASH_SEEN) === "1";
  } catch {
    return false;
  }
}

export default function App() {
  const [splashDone, setSplashDone] = useState(splashSeen);

  if (!splashDone) {
    return (
      <ErrorBoundary>
        <TamixaSplash
          onDone={() => {
            try {
              sessionStorage.setItem(SPLASH_SEEN, "1");
            } catch {
              // Private mode: the splash simply plays again next time.
            }
            setSplashDone(true);
          }}
        />
      </ErrorBoundary>
    );
  }

  return (
    <ErrorBoundary>
      <BrowserRouter>
        <AuthProvider>
          <GlassReveal />
          <CursorDots />
          <AppRoutes />
          <SiteFooter />
        </AuthProvider>
      </BrowserRouter>
    </ErrorBoundary>
  );
}
