package com.shut.api.auth;

/** The Telegram username to send a code to; with or without the {@code @}. */
public record TelegramUsernameRequest(String username) {
}
