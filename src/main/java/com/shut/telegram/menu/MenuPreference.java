package com.shut.telegram.menu;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.OffsetDateTime;

/** The menu mode one Telegram user last chose. */
@Entity
@Table(name = "menu_preferences")
public class MenuPreference {

    @Id
    @Column(name = "telegram_id")
    private Long telegramId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MenuMode mode;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt = OffsetDateTime.now();

    protected MenuPreference() {
    }

    MenuPreference(Long telegramId, MenuMode mode) {
        this.telegramId = telegramId;
        this.mode = mode;
    }

    void choose(MenuMode mode) {
        this.mode = mode;
        this.updatedAt = OffsetDateTime.now();
    }

    public MenuMode getMode() {
        return mode;
    }
}
