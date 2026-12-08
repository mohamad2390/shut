package com.shut.api.auth;

import com.shut.auth.InvalidOtpException;
import com.shut.auth.InvalidPhoneException;
import com.shut.auth.TooManyOtpRequestsException;
import com.shut.auth.UnauthorizedException;
import com.shut.user.exception.ApiExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.OffsetDateTime;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock AuthApiService auth;

    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(new AuthController(auth))
                .setControllerAdvice(new ApiExceptionHandler())
                .build();
    }

    private static String json(String body) {
        return body;
    }

    @Test
    void askingForACodeAnswers204() throws Exception {
        mvc.perform(post("/api/v1/auth/otp/request").contentType(MediaType.APPLICATION_JSON)
                        .content(json("{\"phone\":\"09121234567\"}")))
                .andExpect(status().isNoContent());
        verify(auth).requestCode("09121234567");
    }

    @Test
    void aBadPhoneIs400AndTooManyRequestsIs429() throws Exception {
        doThrow(new InvalidPhoneException()).when(auth).requestCode("123");
        doThrow(new TooManyOtpRequestsException("wait")).when(auth).requestCode("09121234567");

        mvc.perform(post("/api/v1/auth/otp/request").contentType(MediaType.APPLICATION_JSON)
                        .content(json("{\"phone\":\"123\"}")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("INVALID_PHONE"));
        mvc.perform(post("/api/v1/auth/otp/request").contentType(MediaType.APPLICATION_JSON)
                        .content(json("{\"phone\":\"09121234567\"}")))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.error").value("TOO_MANY_REQUESTS"));
    }

    @Test
    void theRightCodeReturnsATokenAndTheMember() throws Exception {
        when(auth.login("09121234567", "123456")).thenReturn(new LoginResponse("tok", OffsetDateTime.now().plusDays(30),
                new MeResponse(7L, null, "09121234567", false, false)));

        mvc.perform(post("/api/v1/auth/otp/verify").contentType(MediaType.APPLICATION_JSON)
                        .content(json("{\"phone\":\"09121234567\",\"code\":\"123456\"}")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("tok"))
                .andExpect(jsonPath("$.user.id").value(7))
                .andExpect(jsonPath("$.user.telegramLinked").value(false));
    }

    @Test
    void aWrongCodeIs400() throws Exception {
        when(auth.login("09121234567", "000000")).thenThrow(new InvalidOtpException());

        mvc.perform(post("/api/v1/auth/otp/verify").contentType(MediaType.APPLICATION_JSON)
                        .content(json("{\"phone\":\"09121234567\",\"code\":\"000000\"}")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("INVALID_CODE"));
    }

    @Test
    void meNeedsASignIn() throws Exception {
        when(auth.me(null)).thenThrow(new UnauthorizedException("Sign in first"));
        when(auth.me("Bearer tok")).thenReturn(new MeResponse(7L, "علی رضایی", "09121234567", true, true));

        mvc.perform(get("/api/v1/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHORIZED"));
        mvc.perform(get("/api/v1/me").header("Authorization", "Bearer tok"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.displayName").value("علی رضایی"))
                .andExpect(jsonPath("$.provider").value(true));
    }

    @Test
    void signingOutPassesTheHeaderAndAnswers204() throws Exception {
        mvc.perform(post("/api/v1/auth/logout").header("Authorization", "Bearer tok"))
                .andExpect(status().isNoContent());
        verify(auth).logout("Bearer tok");
    }

    @Test
    void theUsernameCodeIsRequestedAndVerified() throws Exception {
        mvc.perform(post("/api/v1/auth/telegram-username/request").contentType(MediaType.APPLICATION_JSON)
                        .content(json("{\"username\":\"ali_photo\"}")))
                .andExpect(status().isNoContent());
        verify(auth).requestUsernameCode("ali_photo");

        when(auth.loginWithUsername("ali_photo", "123456")).thenReturn(
                new LoginResponse("tok", OffsetDateTime.parse("2026-12-28T10:00:00Z"), null));
        mvc.perform(post("/api/v1/auth/telegram-username/verify").contentType(MediaType.APPLICATION_JSON)
                        .content(json("{\"username\":\"ali_photo\",\"code\":\"123456\"}")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("tok"));
    }

    @Test
    void theTelegramButtonStartsAndVerifies() throws Exception {
        when(auth.startTelegram()).thenReturn(new TelegramStartedResponse("tkn", "https://t.me/b?start=login_tkn", 600));
        mvc.perform(post("/api/v1/auth/telegram/start"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("tkn"))
                .andExpect(jsonPath("$.link").value("https://t.me/b?start=login_tkn"));

        doThrow(new InvalidOtpException()).when(auth).loginWithTelegram("tkn", "000000");
        mvc.perform(post("/api/v1/auth/telegram/verify").contentType(MediaType.APPLICATION_JSON)
                        .content(json("{\"token\":\"tkn\",\"code\":\"000000\"}")))
                .andExpect(status().isBadRequest());
    }
}
