-- Interactive stories: resume at the right scene and remember finished activities.
-- Additive only: existing rows keep working (nullable / defaulted columns); older apps simply never set them.
ALTER TABLE story_playback_position
    ADD COLUMN IF NOT EXISTS current_segment_id   VARCHAR(120),
    ADD COLUMN IF NOT EXISTS completed_activities JSONB NOT NULL DEFAULT '[]'::jsonb,
    ADD COLUMN IF NOT EXISTS completed_at         TIMESTAMPTZ;

-- Admin Activity Library: reusable activity setups (type + settings + Tamixa lines) that can be
-- copied into any story's interactive graph.
CREATE TABLE IF NOT EXISTS activity_templates (
    id            BIGSERIAL PRIMARY KEY,
    name          VARCHAR(200) NOT NULL,
    activity_type VARCHAR(60)  NOT NULL,
    language      VARCHAR(10),
    configuration JSONB        NOT NULL,
    created_by    VARCHAR(255),
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_activity_templates_type ON activity_templates(activity_type);

-- Rollback (manual):
--   DROP TABLE IF EXISTS activity_templates;
--   ALTER TABLE story_playback_position DROP COLUMN IF EXISTS completed_at,
--       DROP COLUMN IF EXISTS completed_activities, DROP COLUMN IF EXISTS current_segment_id;
