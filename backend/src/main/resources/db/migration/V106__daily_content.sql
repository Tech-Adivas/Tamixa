-- Daily Discovery (Fun & Learn → Today): one fresh item per category per day, in Tamil and English.
-- Seven categories share one pipeline; each item's category-specific fields live in payload (JSONB).

-- Authentic Thirukkural text (seeded by V107). line1/line2 are the published couplet and are set only once the text
-- is verified; the two source versions are kept for audit and for admin review when the sources disagree.
CREATE TABLE IF NOT EXISTS thirukkural (
    number              INT          PRIMARY KEY,
    chapter_number      INT          NOT NULL,
    chapter_name_ta     VARCHAR(120) NOT NULL,
    chapter_name_en     VARCHAR(200) NOT NULL,
    section_number      INT          NOT NULL,
    section_name_ta     VARCHAR(60)  NOT NULL,
    section_name_en     VARCHAR(60)  NOT NULL,
    iyal_name_ta        VARCHAR(80)  NOT NULL,
    iyal_name_en        VARCHAR(120) NOT NULL,
    line1               TEXT,
    line2               TEXT,
    source_a_line1      TEXT         NOT NULL,
    source_a_line2      TEXT         NOT NULL,
    source_b_line1      TEXT         NOT NULL,
    source_b_line2      TEXT         NOT NULL,
    -- VERIFIED | NEEDS_REVIEW
    verification_status VARCHAR(20)  NOT NULL,
    verification_note   VARCHAR(300),
    verified_by         VARCHAR(200),
    verified_at         TIMESTAMPTZ,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_thirukkural_number CHECK (number BETWEEN 1 AND 1330),
    CONSTRAINT chk_thirukkural_chapter CHECK (chapter_number BETWEEN 1 AND 133 AND chapter_number = (number - 1) / 10 + 1),
    CONSTRAINT chk_thirukkural_section CHECK (section_number BETWEEN 1 AND 3),
    CONSTRAINT chk_thirukkural_status CHECK (verification_status IN ('VERIFIED', 'NEEDS_REVIEW')),
    CONSTRAINT chk_thirukkural_verified_text CHECK (verification_status <> 'VERIFIED' OR (line1 IS NOT NULL AND line2 IS NOT NULL))
);
CREATE INDEX IF NOT EXISTS idx_thirukkural_status ON thirukkural(verification_status, number);

-- One row per generated item. Only one PUBLISHED item per (date, category); replaced items stay as history.
CREATE TABLE IF NOT EXISTS daily_content_item (
    id                  BIGSERIAL    PRIMARY KEY,
    content_date        DATE         NOT NULL,
    -- RIDDLE | TONGUE_TWISTER | WORD_OF_THE_DAY | AFFIRMATION | BRAIN_TEASER | PROVERB | THIRUKKURAL
    category            VARCHAR(40)  NOT NULL,
    -- PUBLISHED | UNPUBLISHED (replaced or taken down; kept as history)
    status              VARCHAR(20)  NOT NULL,
    payload             JSONB        NOT NULL,
    -- Normalised key text used for duplicate detection (e.g. the riddle question, the word, the proverb).
    fingerprint         VARCHAR(600) NOT NULL,
    topic               VARCHAR(80),
    difficulty          VARCHAR(10),
    age_min             INT          NOT NULL DEFAULT 1,
    age_max             INT          NOT NULL DEFAULT 15,
    thirukkural_number  INT          REFERENCES thirukkural(number),
    -- Which pass through the 1,330 kurals this item belongs to (no kural repeats within a cycle).
    kural_cycle         INT,
    source_name         VARCHAR(200),
    source_url          VARCHAR(600),
    -- AUTOMATED_CHECKS_PASSED | SOURCE_TEXT_VERIFIED (kural couplet) | ADMIN_EDITED
    verification_status VARCHAR(40)  NOT NULL,
    -- NOT_REVIEWED | APPROVED | REJECTED (admin)
    review_status       VARCHAR(20)  NOT NULL DEFAULT 'NOT_REVIEWED',
    reviewed_by         VARCHAR(200),
    reviewed_at         TIMESTAMPTZ,
    generated_by        VARCHAR(80)  NOT NULL,
    generation_attempts INT          NOT NULL DEFAULT 1,
    validation_notes    TEXT,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    published_at        TIMESTAMPTZ,
    CONSTRAINT chk_daily_item_status CHECK (status IN ('PUBLISHED', 'UNPUBLISHED')),
    CONSTRAINT chk_daily_item_review CHECK (review_status IN ('NOT_REVIEWED', 'APPROVED', 'REJECTED')),
    CONSTRAINT chk_daily_item_age CHECK (age_min >= 0 AND age_max <= 18 AND age_min <= age_max)
);
CREATE UNIQUE INDEX IF NOT EXISTS uq_daily_item_published ON daily_content_item(content_date, category) WHERE status = 'PUBLISHED';
CREATE INDEX IF NOT EXISTS idx_daily_item_category_created ON daily_content_item(category, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_daily_item_date ON daily_content_item(content_date);
-- A kural is published at most once per cycle.
CREATE UNIQUE INDEX IF NOT EXISTS uq_daily_item_kural_cycle ON daily_content_item(thirukkural_number, kural_cycle)
    WHERE status = 'PUBLISHED' AND thirukkural_number IS NOT NULL;

-- Generation history: every attempt, including rejected ones and why.
CREATE TABLE IF NOT EXISTS daily_content_run (
    id           BIGSERIAL    PRIMARY KEY,
    content_date DATE         NOT NULL,
    category     VARCHAR(40)  NOT NULL,
    attempt      INT          NOT NULL,
    -- PUBLISHED | REJECTED | ERROR
    outcome      VARCHAR(20)  NOT NULL,
    reason       TEXT,
    item_id      BIGINT       REFERENCES daily_content_item(id) ON DELETE SET NULL,
    triggered_by VARCHAR(80)  NOT NULL,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_daily_run_date ON daily_content_run(content_date, category, created_at DESC);

-- What a family did with an item (per parent account, like game rewards; no child personal data).
CREATE TABLE IF NOT EXISTS daily_content_progress (
    id           BIGSERIAL    PRIMARY KEY,
    parent_id    BIGINT       NOT NULL REFERENCES parents(id) ON DELETE CASCADE,
    item_id      BIGINT       NOT NULL REFERENCES daily_content_item(id) ON DELETE CASCADE,
    content_date DATE         NOT NULL,
    category     VARCHAR(40)  NOT NULL,
    completed    BOOLEAN      NOT NULL DEFAULT FALSE,
    correct      BOOLEAN,
    attempts     INT          NOT NULL DEFAULT 0,
    hints_used   INT          NOT NULL DEFAULT 0,
    language     VARCHAR(10),
    age_band     VARCHAR(10),
    completed_at TIMESTAMPTZ,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_daily_progress UNIQUE (parent_id, item_id)
);
CREATE INDEX IF NOT EXISTS idx_daily_progress_parent_date ON daily_content_progress(parent_id, content_date);

CREATE TABLE IF NOT EXISTS daily_content_favorite (
    parent_id  BIGINT      NOT NULL REFERENCES parents(id) ON DELETE CASCADE,
    item_id    BIGINT      NOT NULL REFERENCES daily_content_item(id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (parent_id, item_id)
);

-- Narration of an item, generated once per (item, language, part) and reused by everyone.
CREATE TABLE IF NOT EXISTS daily_content_audio (
    item_id          BIGINT       NOT NULL REFERENCES daily_content_item(id) ON DELETE CASCADE,
    language         VARCHAR(10)  NOT NULL,
    part             VARCHAR(30)  NOT NULL,
    text_hash        VARCHAR(64)  NOT NULL,
    storage_path     VARCHAR(512) NOT NULL,
    duration_seconds INT          NOT NULL DEFAULT 0,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    PRIMARY KEY (item_id, language, part)
);
