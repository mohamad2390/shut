package com.shut.auth;

/** Sends a sign-in code to a Telegram account as a message from the bot. Exists only while the bot is on. */
public interface TelegramCodeSender {

    void send(long telegramId, String code);
}
