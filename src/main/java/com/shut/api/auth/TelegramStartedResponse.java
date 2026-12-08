package com.shut.api.auth;

/** A started "sign in with Telegram": {@code link} opens the bot (null if the bot username is not configured). */
public record TelegramStartedResponse(String token, String link, long expiresInSeconds) {
}
