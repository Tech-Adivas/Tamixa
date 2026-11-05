-- Proverb of the Day uses only genuine Tamil proverbs from a fixed, sourced list (seeded by V109); the model never
-- writes the proverb, it only screens it for children and explains it.
CREATE TABLE IF NOT EXISTS tamil_proverb (
    id            BIGSERIAL    PRIMARY KEY,
    -- The proverb exactly as in the source.
    text          VARCHAR(300) NOT NULL,
    -- Glosses from the source, e.g. "அஃகம் = தானியம்".
    note          VARCHAR(300),
    -- CANDIDATE (not screened yet) | APPROVED (well known and suitable for children) | EXCLUDED (never shown)
    status        VARCHAR(20)  NOT NULL,
    status_reason VARCHAR(400),
    screened_by   VARCHAR(200),
    screened_at   TIMESTAMPTZ,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_tamil_proverb_text UNIQUE (text),
    CONSTRAINT chk_tamil_proverb_status CHECK (status IN ('CANDIDATE', 'APPROVED', 'EXCLUDED'))
);
CREATE INDEX IF NOT EXISTS idx_tamil_proverb_status ON tamil_proverb(status);

ALTER TABLE daily_content_item ADD COLUMN IF NOT EXISTS proverb_id BIGINT REFERENCES tamil_proverb(id);
-- A proverb is published at most once (no repeats).
CREATE UNIQUE INDEX IF NOT EXISTS uq_daily_item_proverb ON daily_content_item(proverb_id)
    WHERE status = 'PUBLISHED' AND proverb_id IS NOT NULL;
