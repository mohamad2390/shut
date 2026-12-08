package com.shut.auth;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The {@code /start} payload of a "sign in with Telegram" link: {@code login_<token>}. */
public final class LoginLinks {

    public static final String PAYLOAD_PREFIX = "login_";
    private static final Pattern PAYLOAD = Pattern.compile(PAYLOAD_PREFIX + "([A-Za-z0-9_-]{16,40})");

    private LoginLinks() {
    }

    /** The token in a text such as "/start login_abc…" or "/start@MyBot login_abc…"; empty for anything else. */
    public static Optional<String> tokenIn(String startText) {
        if (startText == null) {
            return Optional.empty();
        }
        String[] parts = startText.strip().split("\\s+");
        if (parts.length != 2) {
            return Optional.empty();
        }
        Matcher matcher = PAYLOAD.matcher(parts[1]);
        return matcher.matches() ? Optional.of(matcher.group(1)) : Optional.empty();
    }
}
