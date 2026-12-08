package com.shut.telegram.menu;

import com.shut.telegram.config.TelegramBotEnabled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/** Remembers whether each Telegram user is using the bot as a customer or as a business. */
@Service
@TelegramBotEnabled
public class MenuModes {

    private final MenuPreferenceRepository repository;

    public MenuModes(MenuPreferenceRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public Optional<MenuMode> find(long telegramId) {
        return repository.findById(telegramId).map(MenuPreference::getMode);
    }

    /** True once the user chose the business menu; customers and users who never chose see the customer pages. */
    @Transactional(readOnly = true)
    public boolean isBusiness(long telegramId) {
        return find(telegramId).filter(mode -> mode == MenuMode.BUSINESS).isPresent();
    }

    @Transactional
    public void choose(long telegramId, MenuMode mode) {
        MenuPreference preference = repository.findById(telegramId)
                .orElseGet(() -> new MenuPreference(telegramId, mode));
        preference.choose(mode);
        repository.save(preference);
    }
}
