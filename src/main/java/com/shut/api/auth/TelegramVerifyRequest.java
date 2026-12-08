package com.shut.api.auth;

public record TelegramVerifyRequest(String token, String code) {
}
