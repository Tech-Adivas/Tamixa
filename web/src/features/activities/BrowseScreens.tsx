/**
 * Activities Home, Category, Details and Materials (mobile `ActivitiesBrowseScreens.kt`).
 */
import { useEffect, useState } from "react";
import { Navigate, useNavigate, useParams } from "react-router-dom";
import { ProgressBar } from "../../kid/ui";
import { Icons } from "../../kid/icons";
import { activitiesInCategory, allActivities, easyPicks, findActivity } from "./catalog";
import { AdultHelp, CATEGORY_ENTRIES, categoryEmoji, categoryFromKey, resolveL, type CraftActivity, type CraftMaterial } from "./model";
import { trackActivity } from "./narrator";
import { ActivityPaths } from "./paths";
import { ActivitiesSaves, useActivitiesSave } from "./store";
import { ActivitiesStrings as S } from "./strings";
import { ActivitiesScreen, ActivityArt, ActivityCard, BigButton, CreationTile, EmojiTile, InfoCard, PressableCard, SectionTitle, SoftButton } from "./ui";
import { tintGradient } from "./helpers";

/** Soft two-colour tints of the category tiles (hard-coded on mobile). */
const CATEGORY_TINTS: ReadonlyArray<readonly [string, string]> = [
  ["#ffe6f0", "#ffd6e6"],
  ["#e5f1ff", "#d3e6ff"],
  ["#fff4d6", "#ffe9b8"],
  ["#f0ebff", "#e3daff"],
  ["#e3f8ef", "#cdefe1"],
  ["#e3f8ef", "#d3e6ff"],
  ["#e5f1ff", "#e3daff"],
  ["#ffeee3", "#ffe0cc"],
];

// ---------- Activities Home ----------

/** Explore → Activities landing: continue creating, categories, easy picks, a peek at My Creations. */
export function ActivitiesHomeScreen() {
  const navigate = useNavigate();
  const save = useActivitiesSave();
  const running = ActivitiesSaves.inProgress(save);
  const runningActivity = running ? findActivity(running.activityId) : null;
  const picks = [...easyPicks(), ...allActivities().filter((a) => !a.easyPick)];
  return (
    <ActivitiesScreen
      narrow={false}
      title={S.homeHeadline()}
      subtitle={S.homeSubtitle()}
      actions={
        <button type="button" className="k-iconbtn" aria-label={S.parentSettings()} title={S.parentSettings()} onClick={() => navigate(ActivityPaths.settings)}>
          <Icons.Settings />
        </button>
      }
    >
      {running && runningActivity ? (
        <section>
          <SectionTitle title={S.continueCreating()} emoji="✋" />
          <ContinueCard activity={runningActivity} currentStep={running.currentStep} onClick={() => navigate(ActivityPaths.tutorial(runningActivity.id))} />
        </section>
      ) : null}
      <section>
        <SectionTitle title={S.exploreActivities()} emoji="🎨" />
        <div className="ka-grid2 ka-grid2--cats">
          {CATEGORY_ENTRIES.map((cat, i) => {
            const count = activitiesInCategory(cat.key).length;
            const tint = CATEGORY_TINTS[i % CATEGORY_TINTS.length];
            return (
              <PressableCard key={cat.key} onClick={() => navigate(ActivityPaths.category(cat.key))}>
                <div className="ka-cat">
                  <EmojiTile emoji={cat.emoji} background={`linear-gradient(180deg, ${tint[0]}, ${tint[1]})`} size={50} />
                  <div style={{ minWidth: 0 }}>
                    <div className="ka-cat-name">{S.category(cat.key)}</div>
                    <div className="ka-cat-count">{count > 0 ? S.activitiesCount(count) : S.comingSoon()}</div>
                  </div>
                </div>
              </PressableCard>
            );
          })}
        </div>
      </section>
      <section>
        <SectionTitle title={S.easyToMake()} emoji="🌟" />
        <div className="ka-row">
          {picks.map((a) => (
            <ActivityCard key={a.id} activity={a} onClick={() => navigate(ActivityPaths.details(a.id))} />
          ))}
        </div>
      </section>
      <section>
        <SectionTitle title={S.myCreations()} emoji="🖼" actionLabel={save.creations.length > 0 ? S.seeAll() : null} onAction={() => navigate(ActivityPaths.myCreations)} />
        {save.creations.length === 0 ? (
          <InfoCard>
            <p className="ka-soft" style={{ margin: 0, fontSize: 16 }}>
              {S.noCreationsYet()}
            </p>
          </InfoCard>
        ) : (
          <div className="ka-row ka-row--small">
            {save.creations.slice(0, 8).map((c) => {
              const a = findActivity(c.activityId);
              return a ? <CreationTile key={c.id} creation={c} activity={a} onClick={() => navigate(ActivityPaths.creation(c.id))} /> : null;
            })}
          </div>
        )}
      </section>
    </ActivitiesScreen>
  );
}

function ContinueCard({ activity, currentStep, onClick }: { activity: CraftActivity; currentStep: number; onClick: () => void }) {
  const total = activity.steps.length;
  const title = resolveL(activity.title);
  return (
    <PressableCard onClick={onClick} description={`${S.continueCta()} ${title}, ${S.stepOf(currentStep + 1, total)}`}>
      <div className="ka-continue">
        <ActivityArt activity={activity} emojiSize={48} style={{ width: 92, height: 92, borderRadius: 18, flexShrink: 0 }} />
        <div className="ka-continue-body">
          <div className="ka-ellipsis ka-text" style={{ fontSize: 17, fontWeight: 800 }}>
            {title}
          </div>
          <div className="ka-soft" style={{ fontSize: 14, fontWeight: 600 }}>
            {S.stepOf(currentStep + 1, total)}
          </div>
          <ProgressBar value={(currentStep + 1) / total} label={S.stepOf(currentStep + 1, total)} />
          {/* The whole card is the button; this is its visible call to action. */}
          <span className="k-btn" aria-hidden>
            {S.continueCta()} →
          </span>
        </div>
      </div>
    </PressableCard>
  );
}

// ---------- Category ----------

export function ActivityCategoryScreen() {
  const navigate = useNavigate();
  const category = categoryFromKey(useParams().category);
  if (!category) return <Navigate to={ActivityPaths.home} replace />;
  const activities = activitiesInCategory(category);
  return (
    <ActivitiesScreen narrow={false} title={`${categoryEmoji(category)} ${S.category(category)}`}>
      {activities.length === 0 ? (
        <InfoCard>
          <div style={{ fontSize: 48, lineHeight: 1 }} aria-hidden>
            {categoryEmoji(category)}
          </div>
          <p className="ka-title-xl ka-text" style={{ margin: 0, fontSize: 22 }}>
            {S.comingSoon()}
          </p>
        </InfoCard>
      ) : (
        <div className="ka-grid2 ka-grid2--wide">
          {activities.map((a) => (
            <ActivityCard key={a.id} activity={a} onClick={() => navigate(ActivityPaths.details(a.id))} />
          ))}
        </div>
      )}
    </ActivitiesScreen>
  );
}

// ---------- Details ----------

export function ActivityDetailsScreen() {
  const activity = findActivity(useParams().activityId);
  if (!activity) return <Navigate to={ActivityPaths.home} replace />;
  return <ActivityDetails key={activity.id} activity={activity} />;
}

function ActivityDetails({ activity }: { activity: CraftActivity }) {
  const navigate = useNavigate();
  useEffect(() => trackActivity("activity_opened", activity.id), [activity.id]);
  const title = resolveL(activity.title);
  return (
    <ActivitiesScreen title={title}>
      <div className="ka-stack">
        <div className="k-card" style={{ overflow: "hidden" }}>
          <ActivityArt activity={activity} hero emojiSize={110} style={{ height: 200 }} />
        </div>
        <h2 className="ka-title-xl ka-onbg">
          {activity.icon} {title}
        </h2>
        <p className="ka-onbg-soft" style={{ margin: 0, fontSize: 16 }}>
          {resolveL(activity.tagline)}
        </p>
        <div className="ka-facts">
          <FactTile emoji="🎂" label={S.age()} value={`${activity.ageBand.min}–${activity.ageBand.max}`} />
          <FactTile emoji="⏱" label={S.time()} value={S.minutes(activity.durationMin)} />
          <FactTile emoji="⭐" label={S.level()} value={S.difficulty(activity.difficulty)} />
        </div>
        <InfoCard>
          <h3>{S.skills()}</h3>
          <div className="ka-chips">
            {activity.skills.map((skill) => (
              <span key={skill.en} className="k-chip ka-skill-chip">
                {resolveL(skill)}
              </span>
            ))}
          </div>
        </InfoCard>
        {/* Safety panel shown before starting: tools used and whether a grown-up should help. */}
        <InfoCard>
          <h3>{S.safety()}</h3>
          {activity.safety.scissors ? <SafetyRow emoji="✂️" text={S.scissors()} /> : null}
          {activity.safety.glue ? <SafetyRow emoji="🧴" text={S.glue()} /> : null}
          <SafetyRow emoji={activity.safety.adultHelp === AdultHelp.None ? "👍" : "🧑‍🤝‍🧑"} text={S.adultHelp(activity.safety.adultHelp)} />
        </InfoCard>
        <BigButton text={S.letsMakeIt()} onClick={() => navigate(ActivityPaths.materials(activity.id))} />
      </div>
    </ActivitiesScreen>
  );
}

function FactTile({ emoji, label, value }: { emoji: string; label: string; value: string }) {
  return (
    <div className="k-card ka-fact">
      <span style={{ fontSize: 22, lineHeight: 1.2 }} aria-hidden>
        {emoji}
      </span>
      <span className="ka-soft" style={{ fontSize: 12 }}>
        {label}
      </span>
      <b>{value}</b>
    </div>
  );
}

function SafetyRow({ emoji, text }: { emoji: string; text: string }) {
  return (
    <div className="ka-row-line">
      <span aria-hidden>{emoji}</span>
      <span>{text}</span>
    </div>
  );
}

// ---------- Materials ----------

export function ActivityMaterialsScreen() {
  const activity = findActivity(useParams().activityId);
  if (!activity) return <Navigate to={ActivityPaths.home} replace />;
  return <ActivityMaterials key={activity.id} activity={activity} />;
}

function ActivityMaterials({ activity }: { activity: CraftActivity }) {
  const navigate = useNavigate();
  const [missing, setMissing] = useState<ReadonlySet<string>>(new Set());
  const toggle = (id: string) =>
    setMissing((prev) => {
      const next = new Set(prev);
      if (!next.delete(id)) next.add(id);
      return next;
    });
  return (
    <ActivitiesScreen title={S.getReady()} subtitle={resolveL(activity.title)}>
      <div className="ka-stack">
        <p className="ka-onbg-soft" style={{ margin: 0, fontSize: 16 }}>
          {S.getReadyHint()}
        </p>
        {activity.materials.map((m) => (
          <MaterialCard key={m.id} material={m} tint={activity.tint} isMissing={missing.has(m.id)} onToggle={() => toggle(m.id)} />
        ))}
        <BigButton
          text={S.iHaveEverything()}
          onClick={() => {
            trackActivity("materials_completed", activity.id);
            navigate(ActivityPaths.tutorial(activity.id));
          }}
        />
        <SoftButton text={S.chooseAnother()} onClick={() => navigate(ActivityPaths.home)} />
      </div>
    </ActivitiesScreen>
  );
}

function MaterialCard({ material, tint, isMissing, onToggle }: { material: CraftMaterial; tint: readonly [number, number]; isMissing: boolean; onToggle: () => void }) {
  const name = resolveL(material.item);
  const hasSubs = material.substitutes.length > 0;
  return (
    <PressableCard onClick={onToggle} expanded={hasSubs ? isMissing : undefined}>
      <div className="ka-material">
        <div className="ka-material-head">
          <EmojiTile emoji={material.pictureIcon} background={tintGradient(tint)} size={72} />
          <div style={{ flex: 1, minWidth: 0 }}>
            <div className="ka-material-name">{name}</div>
            {material.optional ? (
              <span className="k-chip ka-skill-chip" style={{ marginTop: 4, opacity: 0.8 }}>
                {S.optional()}
              </span>
            ) : null}
          </div>
          {hasSubs ? (
            <span style={{ fontSize: 20, color: "var(--k-brand)", fontWeight: 800 }} aria-hidden>
              {isMissing ? "▲" : "?"}
            </span>
          ) : null}
        </div>
        {isMissing && hasSubs ? (
          <div className="ka-material-subs">
            <div className="ka-text" style={{ fontSize: 15, fontWeight: 700 }}>
              {S.dontHave(name)}
            </div>
            <div className="ka-soft" style={{ fontSize: 14 }}>
              {S.youCanUse()}
            </div>
            {material.substitutes.map((s) => (
              <div key={s.en} className="ka-text" style={{ fontSize: 16 }}>
                • {resolveL(s)}
              </div>
            ))}
          </div>
        ) : null}
      </div>
    </PressableCard>
  );
}
