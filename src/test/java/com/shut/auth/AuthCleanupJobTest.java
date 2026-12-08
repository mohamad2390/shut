package com.shut.auth;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class AuthCleanupJobTest {

    @Mock OtpCodeRepository codes;
    @Mock WebSessionRepository sessions;
    @Mock TelegramLoginRequestRepository loginRequests;

    @Test
    void removesExpiredSessionsAndCodesOlderThanADay() {
        Clock clock = Clock.fixed(Instant.parse("2026-11-27T10:00:00Z"), ZoneOffset.UTC);
        OffsetDateTime now = OffsetDateTime.now(clock);

        new AuthCleanupJob(codes, sessions, loginRequests, clock).run();

        verify(sessions).deleteExpired(now);
        verify(codes).deleteCreatedBefore(now.minus(AuthCleanupJob.KEEP_CODES));
        verify(loginRequests).deleteCreatedBefore(now.minus(AuthCleanupJob.KEEP_CODES));
    }
}
