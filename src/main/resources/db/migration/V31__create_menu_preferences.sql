-- Which bot menu a Telegram user last chose on /start: ordinary customer or business.
CREATE TABLE menu_preferences (
    telegram_id BIGINT PRIMARY KEY,
    mode VARCHAR(20) NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
