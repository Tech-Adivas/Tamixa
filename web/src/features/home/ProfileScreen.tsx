/**
 * Profile tab ("Me") — port of mobile `ProfileScreen`: header card with editable name / nickname, Learning & progress,
 * Quick Actions, Settings & More, plus the Settings pieces the kid app needs on the web: app language (mobile
 * Settings → Language) and Appearance (mobile `ThemeModePicker`), parent links and logout.
 */
import { useState, type CSSProperties, type FormEvent } from "react";
import { useNavigate } from "react-router-dom";
import { useAuth } from "../../contexts/AuthContext";
import { getMe } from "../../lib/api";
import { logger } from "../../lib/logger";
import { LANGUAGE_NAMES, setLanguage, SUPPORTED_LANGUAGES, useLanguage } from "../../kid/i18n";
import { KidPaths } from "../../kid/paths";
import { setThemeMode, useTheme, type ThemeMode } from "../../kid/theme";
import { Modal, Page, PrimaryButton, ScreenHeader, Skeleton } from "../../kid/ui";
import { Icons } from "../../kid/icons";
import { fetchFirstChildId, updateProfileNames } from "./api";
import { CrownIcon, FlameIcon, GlobeIcon, LogoutIcon, MicIcon, PaletteIcon, ProfileMenuRow, ProfileSection } from "./common";
import { displayNameOrFallback } from "./homeLogic";
import { AppearanceStrings, S } from "./strings";
import { useAsync } from "./useAsync";
import "./home.css";

export default function ProfileScreen() {
  const navigate = useNavigate();
  const { user, loading, logout } = useAuth();
  const { assets, mode } = useTheme();
  const lang = useLanguage();
  const [confirmLogout, setConfirmLogout] = useState(false);
  // Mobile shows Learning & progress only when a child is linked; the web uses the family's first child.
  const child = useAsync(fetchFirstChildId, "first-child");
  const go = (to: string) => () => navigate(to);

  return (
    <Page>
      <ScreenHeader title={S.profile()} onBack={() => navigate(KidPaths.home)} />
      <div className="hm-profile">
        {loading ? <Skeleton height={220} style={{ borderRadius: 24 }} /> : user ? <ProfileHeaderCard avatar={assets.avatarDefault} /> : null}

        {child.data != null && child.data > 0 ? (
          <ProfileSection title={S.profileLearningProgressSection()} icon={<Icons.Book />}>
            <ProfileMenuRow icon={<FlameIcon />} label={S.readingStreakTitle()} onClick={go(KidPaths.streak)} />
          </ProfileSection>
        ) : null}

        <ProfileSection title={S.quickActions()} icon={<Icons.Sparkle />}>
          <ProfileMenuRow icon={<MicIcon />} art={assets.actionVoice} label={S.tabMyVoiceAndAvatar()} onClick={go(KidPaths.parent.voice)} />
          <ProfileMenuRow icon={<Icons.Heart />} art={assets.actionFavorites} label={S.favorites()} onClick={go(KidPaths.favorites)} />
          <ProfileMenuRow icon={<Icons.Clock />} art={assets.actionHistory} label={S.listeningHistory()} onClick={go(KidPaths.history)} />
          <ProfileMenuRow icon={<Icons.Trophy />} label={S.achievements()} onClick={go(KidPaths.achievements)} />
        </ProfileSection>

        <ProfileSection title={S.language()} icon={<GlobeIcon />}>
          <div className="hm-psection-body">
            <p className="hm-psection-hint">{S.languageSelectionSubtitle()}</p>
            <div className="hm-langs" role="radiogroup" aria-label={S.language()}>
              {SUPPORTED_LANGUAGES.map((code) => (
                <button
                  key={code}
                  type="button"
                  role="radio"
                  aria-checked={code === lang}
                  lang={code}
                  className={`hm-lang ${code === lang ? "hm-lang--on" : ""}`}
                  onClick={() => setLanguage(code)}
                >
                  {code === lang ? <Icons.Check size={18} /> : null}
                  {LANGUAGE_NAMES[code]}
                </button>
              ))}
            </div>
          </div>
        </ProfileSection>

        <ProfileSection title={AppearanceStrings.appearance()} icon={<PaletteIcon />}>
          <div className="hm-psection-body">
            <div className="hm-themes" role="radiogroup" aria-label={AppearanceStrings.appearance()}>
              <ThemeCard mode="modern" selected={mode === "modern"} />
              <ThemeCard mode="ancient" selected={mode === "ancient"} />
            </div>
          </div>
        </ProfileSection>

        <ProfileSection title={S.settingsAndMore()} icon={<Icons.Settings />}>
          <ProfileMenuRow icon={<CrownIcon />} label={S.premiumSubscription()} onClick={go(KidPaths.parent.subscription)} />
          <ProfileMenuRow icon={<Icons.Sparkle />} label={S.lifeReadinessMenuItem()} onClick={go(KidPaths.parent.lifeReadiness)} />
          <ProfileMenuRow icon={<Icons.Settings />} label={S.settings()} onClick={go(KidPaths.parent.settings)} />
        </ProfileSection>

        <ProfileSection title={S.forParentsSectionTitle()} icon={<Icons.Person />}>
          <ProfileMenuRow icon={<Icons.Grid />} label={S.parentDashboard()} onClick={go(KidPaths.parent.dashboard)} />
          <ProfileMenuRow icon={<Icons.Book />} label={S.stories()} onClick={go(KidPaths.parent.stories)} />
          <ProfileMenuRow icon={<Icons.Camera />} label={S.tabStoryTellingAvatar()} onClick={go(KidPaths.parent.avatar)} />
        </ProfileSection>

        <div className="hm-logout">
          <PrimaryButton variant="secondary" onClick={() => setConfirmLogout(true)}>
            <LogoutIcon size={20} />
            {S.logout()}
          </PrimaryButton>
        </div>
      </div>

      <Modal open={confirmLogout} onClose={() => setConfirmLogout(false)} label={S.logoutConfirmTitle()}>
        <h2 className="hm-modal-title">{S.logoutConfirmTitle()}</h2>
        <p className="hm-modal-text">{S.logoutConfirmMessage()}</p>
        <div className="hm-modal-actions">
          <PrimaryButton variant="secondary" onClick={() => setConfirmLogout(false)}>
            {S.cancel()}
          </PrimaryButton>
          <PrimaryButton
            onClick={() => {
              setConfirmLogout(false);
              logger.info("profile", "logout");
              logout();
              navigate("/login", { replace: true });
            }}
          >
            {S.logout()}
          </PrimaryButton>
        </div>
      </Modal>
    </Page>
  );
}

/** Avatar, name / @nickname and the inline edit form (mobile `ProfileHeaderCard`). */
function ProfileHeaderCard({ avatar }: { avatar: string }) {
  const { user, setUser } = useAuth();
  const hasNames = !!(user?.nickname?.trim() || user?.displayName?.trim());
  const [editing, setEditing] = useState(!hasNames);
  const [displayName, setDisplayName] = useState(user?.displayName ?? "");
  const [nickname, setNickname] = useState(user?.nickname ?? "");
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState(false);

  if (!user) return null;

  const startEdit = () => {
    setDisplayName(user.displayName ?? "");
    setNickname(user.nickname ?? "");
    setError(false);
    setEditing(true);
  };

  const save = async (e: FormEvent) => {
    e.preventDefault();
    setSaving(true);
    setError(false);
    try {
      await updateProfileNames(nickname.trim() || null, displayName.trim() || null);
      try {
        setUser(await getMe());
      } catch (err) {
        // Saved, but the refreshed user could not be loaded: show the values just saved.
        logger.warn("profile", "reload user after update failed", { err: err instanceof Error ? err.message : String(err) });
        setUser({ ...user, nickname: nickname.trim() || null, displayName: displayName.trim() || null });
      }
      setEditing(false);
    } catch (err) {
      logger.warn("profile", "update profile failed", { err: err instanceof Error ? err.message : String(err) });
      setError(true);
    } finally {
      setSaving(false);
    }
  };

  return (
    <section className="k-card hm-phead" aria-label={S.profile()}>
      <img className="hm-pavatar" src={avatar} alt="" />
      {editing ? (
        <form className="hm-pform" onSubmit={save}>
          <label>
            {S.name()}
            <input className="k-input" value={displayName} onChange={(e) => setDisplayName(e.target.value)} autoComplete="name" autoCapitalize="words" maxLength={80} />
          </label>
          <label>
            {S.nickname()}
            <input className="k-input" value={nickname} onChange={(e) => setNickname(e.target.value)} placeholder={S.nicknameHint()} autoComplete="nickname" autoCapitalize="words" maxLength={40} />
          </label>
          {error ? (
            <p className="hm-form-error" role="alert">
              {S.somethingWentWrong()}
            </p>
          ) : null}
          <div className="hm-pform-actions">
            <PrimaryButton variant="secondary" onClick={() => setEditing(false)} disabled={saving}>
              {S.cancel()}
            </PrimaryButton>
            <PrimaryButton type="submit" disabled={saving}>
              {S.save()}
            </PrimaryButton>
          </div>
        </form>
      ) : (
        <>
          <h2 className="hm-pname">{displayNameOrFallback(user, S.profile())}</h2>
          {user.nickname?.trim() ? <p className="hm-pnick">@{user.nickname}</p> : null}
          <button type="button" className="hm-pedit" onClick={startEdit}>
            {S.edit()}
          </button>
        </>
      )}
    </section>
  );
}

const THEME_PREVIEW: Record<ThemeMode, { background: string; card: string; pill: string; border: string; accent: string; title: () => string; hint: () => string }> = {
  modern: {
    background: "linear-gradient(180deg, #CFE8FF, #EAF4FF, #FFFFFF)",
    card: "rgba(255, 255, 255, 0.9)",
    pill: "#7C3AED",
    border: "#FFFFFF",
    accent: "#7C3AED",
    title: AppearanceStrings.modern,
    hint: AppearanceStrings.modernHint,
  },
  ancient: {
    background: "linear-gradient(180deg, #013A3D, #024548)",
    card: "#FDEDCE",
    pill: "#0C8015",
    border: "#D4A247",
    accent: "#0C8015",
    title: AppearanceStrings.ancient,
    hint: AppearanceStrings.ancientHint,
  },
};

/** Theme preview card (mobile `ThemeModePicker`): always drawn in that theme's own colours. */
function ThemeCard({ mode, selected }: { mode: ThemeMode; selected: boolean }) {
  const p = THEME_PREVIEW[mode];
  return (
    <button
      type="button"
      role="radio"
      aria-checked={selected}
      className={`hm-theme ${selected ? "hm-theme--on" : ""}`}
      style={{ "--hm-accent": p.accent } as CSSProperties}
      onClick={() => setThemeMode(mode)}
    >
      <span className="hm-theme-preview" style={{ background: p.background }} aria-hidden>
        <span className="hm-theme-card" style={{ background: p.card, borderColor: p.border }} />
        <span className="hm-theme-pill" style={{ background: p.pill }} />
        {selected ? (
          <span className="hm-theme-check">
            <Icons.Check size={14} />
          </span>
        ) : null}
      </span>
      <span className="hm-theme-title">{p.title()}</span>
      <span className="hm-theme-hint">{p.hint()}</span>
      {selected ? <span className="k-sr-only">{AppearanceStrings.selected()}</span> : null}
    </button>
  );
}
