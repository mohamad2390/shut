package com.shut.auth;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class LoginLinksTest {

    @Test
    void findsTheTokenInStartTexts() {
        assertThat(LoginLinks.tokenIn("/start login_abcdefghijklmnopqrstuv")).contains("abcdefghijklmnopqrstuv");
        assertThat(LoginLinks.tokenIn("/start@ShutBot login_AbC-_dEfGhIjKlMnOpQrSt")).contains("AbC-_dEfGhIjKlMnOpQrSt");
    }

    @Test
    void ignoresEverythingElse() {
        assertThat(LoginLinks.tokenIn("/start")).isEmpty();
        assertThat(LoginLinks.tokenIn("/start p42")).isEmpty();
        assertThat(LoginLinks.tokenIn("/start login_short")).isEmpty();
        assertThat(LoginLinks.tokenIn(null)).isEmpty();
    }
}
