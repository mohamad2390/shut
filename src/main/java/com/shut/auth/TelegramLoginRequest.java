package com.shut.auth;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.OffsetDateTime;

/**
 * A "sign in with Telegram" started on the website. Whoever opens the link in the bot becomes the Telegram account of
 * the request and gets a code there; the website must show that code back. Only hashes are stored.
 */
@Entity
@Table(name = "telegram_login_requests")
public class TelegramLoginRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "token_hash", nullable = false, updatable = false, length = 64)
    private String tokenHash;

    @Column(name = "telegram_id")
    private Long telegramId;

    @Column(name = "telegram_username", length = 100)
    private String telegramUsername;

    @Column(name = "first_name", length = 100)
    private String firstName;

    @Column(name = "last_name", length = 100)
    private String lastName;

    @Column(name = "code_hash", length = 64)
    private String codeHash;

    @Column(name = "codes_issued", nullable = false)
    private int codesIssued;

    @Column(nullable = false)
    private int attempts;

    @Column(nullable = false)
    private boolean used;

    @Column(name = "expires_at", nullable = false, updatable = false)
    private OffsetDateTime expiresAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    protected TelegramLoginRequest() {
    }

    public TelegramLoginRequest(String tokenHash, OffsetDateTime expiresAt, OffsetDateTime createdAt) {
        this.tokenHash = tokenHash;
        this.expiresAt = expiresAt;
        this.createdAt = createdAt;
    }

    public Long getTelegramId() { return telegramId; }
    public String getTelegramUsername() { return telegramUsername; }
    public String getFirstName() { return firstName; }
    public String getLastName() { return lastName; }
    public String getCodeHash() { return codeHash; }
    public int getCodesIssued() { return codesIssued; }
    public int getAttempts() { return attempts; }
    public boolean isUsed() { return used; }
    public OffsetDateTime getExpiresAt() { return expiresAt; }

    /** A new code for this Telegram account; the attempts start again and an older code stops working. */
    public void issue(long telegramId, String username, String firstName, String lastName, String codeHash) {
        this.telegramId = telegramId;
        this.telegramUsername = username;
        this.firstName = firstName;
        this.lastName = lastName;
        this.codeHash = codeHash;
        this.codesIssued++;
        this.attempts = 0;
    }

    public void recordAttempt() { attempts++; }
    public void markUsed() { used = true; }
}
