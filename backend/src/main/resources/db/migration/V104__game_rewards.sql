-- One shared Tamixa reward economy for every game (Memory Match, Tangram, Rhymes Catcher, Word Detective, …).
-- Games report level completions; the server decides and records stars / coins (GameRewardService).
-- Rewards belong to the signed-in family account (games are played without choosing a child profile).

-- Best result per level per game; decides first-time completion and star improvements (no farming by replaying).
CREATE TABLE IF NOT EXISTS game_level_progress (
    id                 BIGSERIAL PRIMARY KEY,
    parent_id          BIGINT       NOT NULL REFERENCES parents(id) ON DELETE CASCADE,
    game               VARCHAR(40)  NOT NULL,
    level_key          VARCHAR(120) NOT NULL,
    best_stars         INT          NOT NULL DEFAULT 0,
    completions        INT          NOT NULL DEFAULT 0,
    first_completed_at TIMESTAMPTZ,
    last_completed_at  TIMESTAMPTZ,
    CONSTRAINT uq_game_level_progress UNIQUE (parent_id, game, level_key),
    CONSTRAINT chk_game_level_progress_stars CHECK (best_stars BETWEEN 0 AND 3)
);
CREATE INDEX IF NOT EXISTS idx_game_level_progress_parent_game ON game_level_progress(parent_id, game);

-- Append-only reward ledger; balances are sums of these rows. request_id makes every completion idempotent
-- (app retries after a network error never pay twice).
CREATE TABLE IF NOT EXISTS game_reward_transaction (
    id          BIGSERIAL PRIMARY KEY,
    parent_id   BIGINT       NOT NULL REFERENCES parents(id) ON DELETE CASCADE,
    game        VARCHAR(40)  NOT NULL,
    level_key   VARCHAR(120) NOT NULL,
    request_id  VARCHAR(80)  NOT NULL,
    stars       INT          NOT NULL DEFAULT 0,
    coins       INT          NOT NULL DEFAULT 0,
    -- FIRST_COMPLETION | IMPROVED | REPLAY
    reason      VARCHAR(30)  NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_game_reward_request UNIQUE (parent_id, request_id),
    CONSTRAINT chk_game_reward_non_negative CHECK (stars >= 0 AND coins >= 0)
);
CREATE INDEX IF NOT EXISTS idx_game_reward_transaction_parent ON game_reward_transaction(parent_id);

-- Game achievements of the account (story achievements stay per child in child_achievement).
CREATE TABLE IF NOT EXISTS game_achievement (
    id               BIGSERIAL PRIMARY KEY,
    parent_id        BIGINT      NOT NULL REFERENCES parents(id) ON DELETE CASCADE,
    achievement_type VARCHAR(50) NOT NULL,
    earned_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_game_achievement UNIQUE (parent_id, achievement_type)
);
