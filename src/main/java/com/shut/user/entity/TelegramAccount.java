package com.shut.user.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.OffsetDateTime;
import java.util.Objects;

/** One Telegram account that signs in to a profile. A profile can have several, a Telegram account has one profile. */
@Entity
@Table(name = "telegram_accounts")
public class TelegramAccount {

    @Id
    @Column(name = "telegram_id")
    private Long telegramId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(length = 100)
    private String username;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt = OffsetDateTime.now();

    protected TelegramAccount() {
    }

    public TelegramAccount(Long telegramId, Long userId, String username) {
        this.telegramId = telegramId;
        this.userId = userId;
        this.username = username;
    }

    public Long getTelegramId() {
        return telegramId;
    }

    public Long getUserId() {
        return userId;
    }

    public String getUsername() {
        return username;
    }

    /** Keeps the username Telegram reports now; the time only moves when it really changed. */
    public void setUsername(String username) {
        if (!Objects.equals(this.username, username)) {
            this.username = username;
            this.updatedAt = OffsetDateTime.now();
        }
    }
}
