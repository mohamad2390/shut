package com.shut.auth;

import com.shut.user.dto.UserOnboardingRequest;
import com.shut.user.entity.TelegramAccount;
import com.shut.user.entity.User;
import com.shut.user.repository.TelegramAccountRepository;
import com.shut.user.repository.UserRepository;
import com.shut.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TelegramSignInServiceTest {

    @Mock OtpService otp;
    @Mock TelegramAccountRepository accounts;
    @Mock UserRepository users;
    @Mock UserService userService;
    @Mock TelegramLoginRequestRepository requests;
    @Mock ObjectProvider<TelegramCodeSender> senderProvider;
    @Mock TelegramCodeSender sender;

    Clock clock = Clock.fixed(Instant.parse("2026-11-28T10:00:00Z"), ZoneOffset.UTC);
    TelegramSignInService service;

    @BeforeEach
    void setUp() {
        service = new TelegramSignInService(otp, accounts, users, userService, requests, senderProvider, clock,
                "@ShutBot");
    }

    private static User user(long id) {
        User user = new User(555L, "علی");
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }

    // ---- by username ----

    @Test
    void theUsernameCodeGoesToTheTelegramIdOfTheAccountNotToTheUsername() {
        when(senderProvider.getIfAvailable()).thenReturn(sender);
        when(accounts.findFirstByUsernameIgnoreCaseOrderByUpdatedAtDesc("ali_photo"))
                .thenReturn(Optional.of(new TelegramAccount(555L, 1L, "ali_photo")));
        doAnswer(call -> {
            ((OtpService.Delivery) call.getArgument(1)).send("123456");
            return null;
        }).when(otp).request(eq("tg:ali_photo"), any(OtpService.Delivery.class));

        service.requestUsernameCode(" @Ali_Photo ");

        verify(sender).send(555L, "123456");
    }

    @Test
    void anUnknownOrMalformedUsernameLooksTheSameAsAKnownOne() {
        when(senderProvider.getIfAvailable()).thenReturn(sender);
        when(accounts.findFirstByUsernameIgnoreCaseOrderByUpdatedAtDesc("nobody_here"))
                .thenReturn(Optional.empty());

        service.requestUsernameCode("nobody_here");
        service.requestUsernameCode("a b");
        service.requestUsernameCode(null);

        verify(otp, never()).request(anyString(), any(OtpService.Delivery.class));
    }

    @Test
    void withoutTheBotNothingIsSent() {
        when(senderProvider.getIfAvailable()).thenReturn(null);

        service.requestUsernameCode("ali_photo");

        verify(otp, never()).request(anyString(), any(OtpService.Delivery.class));
    }

    @Test
    void theRightUsernameCodeSignsInTheProfileOfThatAccount() {
        when(accounts.findFirstByUsernameIgnoreCaseOrderByUpdatedAtDesc("ali_photo"))
                .thenReturn(Optional.of(new TelegramAccount(555L, 1L, "ali_photo")));
        User profile = user(1L);
        when(users.findById(1L)).thenReturn(Optional.of(profile));

        assertThat(service.verifyUsernameCode("@ali_photo", "123456")).isSameAs(profile);
        verify(otp).verify("tg:ali_photo", "123456");
    }

    @Test
    void aBadUsernameCannotSignIn() {
        assertThatThrownBy(() -> service.verifyUsernameCode("x", "123456")).isInstanceOf(InvalidOtpException.class);
        verify(otp, never()).verify(anyString(), anyString());
    }

    @Test
    void aBlockedProfileCannotSignIn() {
        when(accounts.findFirstByUsernameIgnoreCaseOrderByUpdatedAtDesc("ali_photo"))
                .thenReturn(Optional.of(new TelegramAccount(555L, 1L, "ali_photo")));
        User blocked = user(1L);
        blocked.setActive(false);
        when(users.findById(1L)).thenReturn(Optional.of(blocked));

        assertThatThrownBy(() -> service.verifyUsernameCode("ali_photo", "123456"))
                .isInstanceOf(UnauthorizedException.class);
    }

    // ---- the button ----

    private String start() {
        TelegramSignInService.Started started = service.start();
        assertThat(started.link()).isEqualTo("https://t.me/ShutBot?start=login_" + started.token());
        return started.token();
    }

    private TelegramLoginRequest storedRequest(String token) {
        ArgumentCaptor<TelegramLoginRequest> saved = ArgumentCaptor.forClass(TelegramLoginRequest.class);
        verify(requests).save(saved.capture());
        when(requests.findByTokenHash(Hashing.sha256(token))).thenReturn(Optional.of(saved.getValue()));
        return saved.getValue();
    }

    @Test
    void theCodeFromTheBotSignsInTheTelegramAccountThatPressedTheButton() {
        String token = start();
        storedRequest(token);
        User profile = user(1L);
        when(userService.onboard(any(UserOnboardingRequest.class))).thenReturn(profile);

        String code = service.issueCode(token, 555L, "ali_photo", "علی", null);

        assertThat(service.verifyRequest(token, code)).isSameAs(profile);
        ArgumentCaptor<UserOnboardingRequest> onboarded = ArgumentCaptor.forClass(UserOnboardingRequest.class);
        verify(userService).onboard(onboarded.capture());
        assertThat(onboarded.getValue().telegramId()).isEqualTo(555L);
        assertThat(onboarded.getValue().telegramUsername()).isEqualTo("ali_photo");
    }

    @Test
    void aRequestWorksOnlyOnce() {
        String token = start();
        storedRequest(token);
        when(userService.onboard(any(UserOnboardingRequest.class))).thenReturn(user(1L));
        String code = service.issueCode(token, 555L, null, "علی", null);
        service.verifyRequest(token, code);

        assertThatThrownBy(() -> service.verifyRequest(token, code)).isInstanceOf(InvalidOtpException.class);
        assertThatThrownBy(() -> service.issueCode(token, 555L, null, "علی", null))
                .isInstanceOf(InvalidOtpException.class);
    }

    @Test
    void aWrongCodeIsRefusedAndFiveWrongTriesBurnTheRequest() {
        String token = start();
        storedRequest(token);
        String code = service.issueCode(token, 555L, null, "علی", null);
        String wrong = code.equals("000000") ? "000001" : "000000";

        for (int i = 0; i < TelegramSignInService.MAX_WRONG_ATTEMPTS; i++) {
            assertThatThrownBy(() -> service.verifyRequest(token, wrong)).isInstanceOf(InvalidOtpException.class);
        }
        assertThatThrownBy(() -> service.verifyRequest(token, code)).isInstanceOf(InvalidOtpException.class);
        verify(userService, never()).onboard(any());
    }

    @Test
    void noCodeCanBeEnteredBeforeTheBotHandedOneOut() {
        String token = start();
        storedRequest(token);

        assertThatThrownBy(() -> service.verifyRequest(token, "123456")).isInstanceOf(InvalidOtpException.class);
    }

    @Test
    void anUnknownTokenIsRefused() {
        when(requests.findByTokenHash(anyString())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.issueCode("nope", 1L, null, "x", null))
                .isInstanceOf(InvalidOtpException.class);
    }

    @Test
    void aRequestStopsGivingCodesAfterAFewTries() {
        String token = start();
        storedRequest(token);
        for (int i = 0; i < TelegramSignInService.MAX_CODES_PER_REQUEST; i++) {
            service.issueCode(token, 555L, null, "علی", null);
        }

        assertThatThrownBy(() -> service.issueCode(token, 555L, null, "علی", null))
                .isInstanceOf(TooManyOtpRequestsException.class);
    }

    @Test
    void startingTooManyAtOnceIsRefused() {
        when(requests.countByCreatedAtAfter(any())).thenReturn((long) TelegramSignInService.MAX_REQUESTS_PER_MINUTE);

        assertThatThrownBy(() -> service.start()).isInstanceOf(TooManyOtpRequestsException.class);
    }
}
