/**
 * My Creations gallery, one creation, and the grown-up Activities settings (mobile `MyCreationsScreens.kt`).
 */
import { useState } from "react";
import { Navigate, useNavigate, useParams } from "react-router-dom";
import { useLanguage } from "../../kid/i18n";
import { logger } from "../../lib/logger";
import { Chip } from "../../kid/ui";
import { showToast } from "../../kid/toast";
import { useReducedMotion } from "../../kid/useReducedMotion";
import { allActivities, findActivity } from "./catalog";
import { creationDateLabel } from "./helpers";
import { resolveL, UPLOAD_PERMISSIONS, type CraftActivity, type Creation } from "./model";
import { ActivityPaths } from "./paths";
import { deleteAllPhotos, deleteCreation } from "./photoFlow";
import { ActivitiesSaves, updateSave, useActivitiesSave } from "./store";
import { ActivitiesStrings as S } from "./strings";
import { BonusAndTip } from "./ResultScreens";
import { ActivitiesScreen, ActivityArt, BadgeDialog, BadgeMedal, BigButton, ConfirmDialog, CreationPhoto, CreationTile, InfoCard, ParentGateDialog, SoftButton } from "./ui";

const TAG = "activities-creations";
/** A creation saved this recently "pops" into the gallery. */
const FRESH_MS = 15_000;

// ---------- My Creations ----------

/** Every finished craft, newest first. The gallery is the star; badges sit in a small strip above it. */
export function MyCreationsScreen() {
  const navigate = useNavigate();
  const save = useActivitiesSave();
  const reducedMotion = useReducedMotion();
  const [now] = useState(() => Date.now());
  const badgeActivities = allActivities().filter((a) => save.badges.includes(a.badge.id));
  return (
    <ActivitiesScreen narrow={false} title={`🖼 ${S.myCreations()}`}>
      {save.creations.length === 0 ? (
        <div className="ka-stack ka-center" style={{ paddingTop: 32 }}>
          <div style={{ fontSize: 72, lineHeight: 1 }} aria-hidden>
            🎨
          </div>
          <p className="ka-title-xl ka-onbg" style={{ margin: 0, fontSize: 22 }}>
            {S.noCreationsYet()}
          </p>
          <BigButton text={S.makeSomething()} onClick={() => navigate(ActivityPaths.home)} />
        </div>
      ) : (
        <div className="ka-stack">
          {badgeActivities.length > 0 ? (
            <section aria-label={S.badges()}>
              <h2 className="ka-onbg" style={{ margin: "0 0 6px", fontSize: 16, fontWeight: 700 }}>
                🏅 {S.badges()}
              </h2>
              <div className="ka-badges">
                {badgeActivities.map((a) => (
                  <BadgeMedal key={a.badge.id} icon={a.badge.icon} size={44} label={resolveL(a.badge.title)} />
                ))}
              </div>
            </section>
          ) : null}
          <div className="ka-grid2">
            {save.creations.map((c) => {
              const activity = findActivity(c.activityId);
              if (!activity) return null;
              const fresh = !reducedMotion && now - c.completedAt < FRESH_MS;
              return <CreationTile key={c.id} creation={c} activity={activity} fresh={fresh} onClick={() => navigate(ActivityPaths.creation(c.id))} />;
            })}
          </div>
        </div>
      )}
    </ActivitiesScreen>
  );
}

// ---------- One creation ----------

export function CreationDetailsScreen() {
  const { creationId } = useParams();
  const save = useActivitiesSave();
  const creation = creationId ? ActivitiesSaves.creation(save, creationId) : null;
  const activity = creation ? findActivity(creation.activityId) : null;
  if (!creation || !activity) return <Navigate to={ActivityPaths.myCreations} replace />;
  return <CreationDetails key={creation.id} creation={creation} activity={activity} makerTipsEnabled={save.settings.makerTipsEnabled} />;
}

/** One creation: photo or art, date, badge, what was noticed, the bonus idea and (when on) the maker tip. */
function CreationDetails({ creation, activity, makerTipsEnabled }: { creation: Creation; activity: CraftActivity; makerTipsEnabled: boolean }) {
  const navigate = useNavigate();
  const lang = useLanguage();
  const [confirmDelete, setConfirmDelete] = useState(false);
  const [showBadge, setShowBadge] = useState(false);
  const title = resolveL(activity.title, lang);
  const bonus = creation.bonusIdeaShown != null ? (activity.bonusIdeas[creation.bonusIdeaShown] ?? null) : null;
  const tip = creation.makerTipShown != null && makerTipsEnabled ? (activity.makerTips[creation.makerTipShown] ?? null) : null;

  const onDelete = () => {
    setConfirmDelete(false);
    deleteCreation(creation.id).then(
      () => navigate(ActivityPaths.myCreations, { replace: true }),
      (err: unknown) => logger.warn(TAG, "delete creation failed", { err: String(err) }),
    );
  };

  return (
    <ActivitiesScreen title={`${activity.icon} ${title}`} subtitle={creationDateLabel(creation.completedAt)}>
      <div className="ka-stack">
        <div className="k-card ka-tile-media" style={{ overflow: "hidden" }}>
          <ActivityArt activity={activity} hero emojiSize={120} />
          <CreationPhoto photoRef={creation.photoUri} alt={S.photoOf(title)} />
        </div>
        <InfoCard>
          <div className="ka-row-line" style={{ flexWrap: "wrap" }}>
            <BadgeMedal icon={activity.badge.icon} size={56} />
            <span className="ka-text" style={{ flex: 1, minWidth: 120, fontSize: 20, fontWeight: 800 }}>
              {resolveL(activity.badge.title, lang)}
            </span>
            <SoftButton text={S.myBadge()} onClick={() => setShowBadge(true)} />
          </div>
        </InfoCard>
        {creation.observations.length > 0 && !creation.photoLooksUnrelated ? (
          <InfoCard>
            {creation.observations.map((o, i) => (
              <div key={o.feature} className="ka-text" style={{ fontSize: 17, fontWeight: 700 }}>
                <span aria-hidden>{i === 0 ? "🟢" : "🟠"}</span> {S.iCanSee(o.feature)}
              </div>
            ))}
          </InfoCard>
        ) : null}
        {bonus || tip ? (
          <InfoCard>
            <BonusAndTip bonus={bonus} tip={tip} />
          </InfoCard>
        ) : null}
        {creation.photoUri == null ? <BigButton text={S.addPhoto()} onClick={() => navigate(ActivityPaths.photo(activity.id, creation.id))} /> : null}
        <SoftButton text={S.makeItAgain()} onClick={() => navigate(ActivityPaths.details(activity.id))} />
        <SoftButton text={S.deleteCreation()} onClick={() => setConfirmDelete(true)} />
      </div>
      {showBadge ? <BadgeDialog activity={activity} onDismiss={() => setShowBadge(false)} /> : null}
      {confirmDelete ? <ConfirmDialog title={S.deleteCreation()} message={S.deleteCreationConfirm()} confirm={S.delete()} onConfirm={onDelete} onDismiss={() => setConfirmDelete(false)} /> : null}
    </ActivitiesScreen>
  );
}

// ---------- Grown-up settings ----------

/**
 * Grown-up controls for Activities: photo sharing (Never / Ask every time / Always), Maker Tips, where photos are kept,
 * and deleting photos. Opens behind the same grown-up check used before uploads.
 * TODO(consent): the gate is the multiplication question until the account-level parent PIN exists (same as mobile).
 */
export function ActivitySettingsScreen() {
  const navigate = useNavigate();
  const save = useActivitiesSave();
  const [unlocked, setUnlocked] = useState(false);
  const [confirmDeleteAll, setConfirmDeleteAll] = useState(false);
  const back = () => navigate(-1);

  const onDeleteAll = () => {
    setConfirmDeleteAll(false);
    deleteAllPhotos().then(
      () => showToast(S.photosDeleted()),
      (err: unknown) => logger.warn(TAG, "delete all photos failed", { err: String(err) }),
    );
  };

  const makerTips = save.settings.makerTipsEnabled;
  return (
    <ActivitiesScreen title={S.parentSettingsTitle()} onBack={back}>
      {unlocked ? (
        <div className="ka-stack">
          <InfoCard>
            <h2 className="ka-text" style={{ margin: 0, fontSize: 18, fontWeight: 800 }} id="ka-upload-title">
              {S.uploadPermissionTitle()}
            </h2>
            <p className="ka-soft" style={{ margin: "4px 0 8px", fontSize: 14 }}>
              {S.uploadPermissionSummary()}
            </p>
            <div className="ka-chips" role="group" aria-labelledby="ka-upload-title">
              {UPLOAD_PERMISSIONS.map((p) => (
                <Chip key={p} selected={save.settings.uploadPermission === p} onClick={() => updateSave((s) => ActivitiesSaves.setUploadPermission(s, p))}>
                  {S.uploadPermission(p)}
                </Chip>
              ))}
            </div>
          </InfoCard>
          <InfoCard>
            <div className="ka-row-line">
              <div style={{ flex: 1, minWidth: 0 }}>
                <div className="ka-text" style={{ fontSize: 18, fontWeight: 800 }} id="ka-tips-title">
                  {S.makerTipsTitle()}
                </div>
                <div className="ka-soft" style={{ fontSize: 14 }}>
                  {S.makerTipsSummary()}
                </div>
              </div>
              <span className="ka-switch-wrap">
                <button
                  type="button"
                  role="switch"
                  className="ka-switch"
                  aria-checked={makerTips}
                  aria-labelledby="ka-tips-title"
                  onClick={() => updateSave((s) => ActivitiesSaves.setMakerTipsEnabled(s, !makerTips))}
                />
              </span>
            </div>
          </InfoCard>
          <InfoCard>
            <h2 className="ka-text" style={{ margin: 0, fontSize: 18, fontWeight: 800 }}>
              {S.photoRetentionTitle()}
            </h2>
            <p className="ka-soft" style={{ margin: "4px 0 8px", fontSize: 14 }}>
              {S.photoRetentionBody()}
            </p>
            <SoftButton text={S.deleteAllPhotos()} onClick={() => setConfirmDeleteAll(true)} />
          </InfoCard>
        </div>
      ) : null}
      {!unlocked ? <ParentGateDialog message={S.parentSettings()} onApproved={() => setUnlocked(true)} onDeclined={back} /> : null}
      {confirmDeleteAll ? <ConfirmDialog title={S.deleteAllPhotos()} message={S.deleteAllPhotosConfirm()} confirm={S.delete()} onConfirm={onDeleteAll} onDismiss={() => setConfirmDeleteAll(false)} /> : null}
    </ActivitiesScreen>
  );
}
