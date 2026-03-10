CREATE TABLE IF NOT EXISTS giveaways (
    id          BIGSERIAL PRIMARY KEY,
    guild_id    VARCHAR(20)  NOT NULL,
    channel_id  VARCHAR(20)  NOT NULL,
    message_id  VARCHAR(32)  UNIQUE,
    name        VARCHAR(255) NOT NULL,
    winners     INTEGER      NOT NULL DEFAULT 1,
    ends_at     TIMESTAMPTZ  NOT NULL,
    ended       BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS giveaway_participants (
    id          BIGSERIAL PRIMARY KEY,
    giveaway_id BIGINT       NOT NULL REFERENCES giveaways(id) ON DELETE CASCADE,
    user_id     VARCHAR(20)  NOT NULL,
    entered_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    UNIQUE (giveaway_id, user_id)
);

CREATE INDEX IF NOT EXISTS idx_giveaways_guild     ON giveaways(guild_id);
CREATE INDEX IF NOT EXISTS idx_giveaways_message   ON giveaways(message_id);
CREATE INDEX IF NOT EXISTS idx_giveaways_ends_at   ON giveaways(ends_at) WHERE ended = FALSE;
CREATE INDEX IF NOT EXISTS idx_participants_giveaway    ON giveaway_participants(giveaway_id);