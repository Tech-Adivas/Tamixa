import { useState, lazy, Suspense } from "react";
import { BrowserRouter, Routes, Route, Navigate, useLocation } from "react-router-dom";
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
import { TamixaSplash } from "./components/TamixaSplash";
import Home from "./pages/Home";
import Login from "./pages/Login";
import Register from "./pages/Register";
import MagicLinkVerify from "./pages/MagicLinkVerify";
import Privacy from "./pages/Privacy";
import Terms from "./pages/Terms";
import { welcomeDone } from "./features/welcome/state";
import NotFound from "./pages/NotFound";
// The public home page ("Enter a World", Marutham). The previous home page stays at /old-home.
const MaruthamHome = lazy(() => import("./pages/MaruthamHome"));
const Experience = lazy(() => import("./pages/Experience"));
import { SiteNav } from "./components/SiteNav";
import { BackButton } from "./components/BackButton";
import { GlassReveal } from "./components/GlassReveal";
import { CursorDots } from "./components/CursorDots";
import { SparkleTrail } from "./components/SparkleTrail";
import { StarCursor } from "./components/StarCursor";

const Dashboard = lazy(() => import("./pages/Dashboard"));
const Stories = lazy(() => import("./pages/Stories"));
const Subscription = lazy(() => import("./pages/Subscription"));
const Voice = lazy(() => import("./pages/Voice"));
const Avatar = lazy(() => import("./pages/Avatar"));
const Settings = lazy(() => import("./pages/Settings"));
const LifeReadinessDashboard = lazy(() => import("./pages/LifeReadinessDashboard"));
import { ROUTES } from "./lib/appRoutes";
import { KidShell } from "./kid/KidShell";
import { KidPaths } from "./kid/paths";
import { kidRoutes } from "./kid/allRoutes";
import "./index.css";

function ProtectedRoute({ children }: { children: React.ReactNode }) {
  const { user, loading } = useAuth();
  const location = useLocation();
  if (loading) return <AppLoading />;
  if (!user) return <Navigate to="/login" state={{ from: location.pathname }} replace />;
  // Parent pages open inside the kids' app layout, so the same menu (Home, Categories, Fun & Learn, Profile)
  // is on every page, as in the mobile app. Stories sits under Home; the rest are listed under Profile.
  const activeTab = location.pathname.startsWith(KidPaths.parent.stories) ? KidPaths.home : KidPaths.profile;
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
function KidRoute({ children, fullScreen }: { children: React.ReactNode; fullScreen?: boolean }) {
  const { user, loading } = useAuth();
  const location = useLocation();
  if (loading) return <AppLoading />;
  if (!user) return <Navigate to="/login" state={{ from: location.pathname }} replace />;
  // First visit on this browser: the language choice and welcome tour come first (as on the mobile app's first launch).
  if (!welcomeDone.get() && location.pathname !== KidPaths.welcome) return <Navigate to={KidPaths.welcome} replace />;
  return (
    <KidShell fullScreen={fullScreen}>
      <Suspense fallback={<AppLoading />}>{children}</Suspense>
    </KidShell>
  );
}

/** Public pages other than the home page: the home page's top bar above the page. */
function WithSiteNav({ children, overlay, back }: { children: React.ReactNode; overlay?: boolean; back?: boolean }) {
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
      {kidRoutes.map((r) => (
        <Route key={r.path} path={r.path} element={<KidRoute fullScreen={r.fullScreen}>{r.element}</KidRoute>} />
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
        path="/stories"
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

export default function App() {
  const [splashDone, setSplashDone] = useState(false);

  if (!splashDone) {
    return (
      <ErrorBoundary>
        <TamixaSplash onDone={() => setSplashDone(true)} />
      </ErrorBoundary>
    );
  }

  return (
    <ErrorBoundary>
      <BrowserRouter future={{ v7_startTransition: true, v7_relativeSplatPath: true }}>
        <AuthProvider>
          <GlassReveal />
          <CursorDots />
          <SparkleTrail />
          <StarCursor />
          <AppRoutes />
        </AuthProvider>
      </BrowserRouter>
    </ErrorBoundary>
  );
}
