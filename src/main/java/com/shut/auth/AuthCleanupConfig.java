package com.shut.auth;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Turns on {@code @Scheduled} jobs for the web side too, which runs without the bot. */
@Configuration
@EnableScheduling
class AuthCleanupConfig {
}
