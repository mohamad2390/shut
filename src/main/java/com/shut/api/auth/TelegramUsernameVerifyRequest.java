package com.shut.api.auth;

public record TelegramUsernameVerifyRequest(String username, String code) {
}
