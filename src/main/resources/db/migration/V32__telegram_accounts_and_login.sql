-- One profile can be used from several Telegram accounts (for example the several admins of a studio).
CREATE TABLE telegram_accounts (
    telegram_id BIGINT PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    username VARCHAR(100),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_telegram_accounts_user ON telegram_accounts (user_id);
CREATE INDEX idx_telegram_accounts_username ON telegram_accounts (lower(username));

-- Every account the bot already knows becomes the first Telegram account of its profile.
INSERT INTO telegram_accounts (telegram_id, user_id, username)
SELECT telegram_id, id, telegram_username FROM users WHERE telegram_id IS NOT NULL;

-- One-time codes are now also kept for Telegram usernames ("tg:<username>"), which are longer than a phone number.
ALTER TABLE otp_codes ALTER COLUMN phone TYPE VARCHAR(64);

-- "Sign in with Telegram" on the web: the website starts a request, the bot hands out the code to whoever opens it.
CREATE TABLE telegram_login_requests (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    telegram_id BIGINT,
    telegram_username VARCHAR(100),
    first_name VARCHAR(100),
    last_name VARCHAR(100),
    code_hash VARCHAR(64),
    codes_issued INT NOT NULL DEFAULT 0,
    attempts INT NOT NULL DEFAULT 0,
    used BOOLEAN NOT NULL DEFAULT FALSE,
    expires_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_telegram_login_requests_created ON telegram_login_requests (created_at);
