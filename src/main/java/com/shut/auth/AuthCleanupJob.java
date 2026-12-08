package com.shut.auth;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.OffsetDateTime;

/** Removes expired sign-ins and old one-time codes and Telegram sign-in requests so the tables do not grow for ever. */
@Component
public class AuthCleanupJob {

    /** A code is kept this long after it was sent, which is far longer than the rate-limit window needs. */
    static final Duration KEEP_CODES = Duration.ofDays(1);

    private static final Logger log = LoggerFactory.getLogger(AuthCleanupJob.class);

    private final OtpCodeRepository codes;
    private final WebSessionRepository sessions;
    private final TelegramLoginRequestRepository loginRequests;
    private final Clock clock;

    public AuthCleanupJob(OtpCodeRepository codes, WebSessionRepository sessions,
                          TelegramLoginRequestRepository loginRequests, Clock clock) {
        this.codes = codes;
        this.sessions = sessions;
        this.loginRequests = loginRequests;
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = "PT6H", initialDelayString = "PT2M")
    @Transactional
    public void run() {
        OffsetDateTime now = OffsetDateTime.now(clock);
        int removedSessions = sessions.deleteExpired(now);
        int removedCodes = codes.deleteCreatedBefore(now.minus(KEEP_CODES));
        removedCodes += loginRequests.deleteCreatedBefore(now.minus(KEEP_CODES));
        if (removedSessions > 0 || removedCodes > 0) {
            log.info("Removed {} expired sign-ins and {} old one-time codes", removedSessions, removedCodes);
        }
    }
}
