package com.shut.telegram.menu;

import com.shut.telegram.business.BusinessMenu;
import com.shut.telegram.config.TelegramBotEnabled;
import com.shut.telegram.messaging.Screen;
import com.shut.user.repository.UserRepository;
import org.springframework.stereotype.Component;

/** The first screen to show a user: the menu of the mode they chose, or the /start choice if they have none. */
@Component
@TelegramBotEnabled
public class HomeMenu {

    private final MenuModes modes;
    private final UserRepository users;
    private final BusinessMenu business;

    HomeMenu(MenuModes modes, UserRepository users, BusinessMenu business) {
        this.modes = modes;
        this.users = users;
        this.business = business;
    }

    /** {@code intro} is the first line of a customer menu and of the /start screen. */
    public Screen screen(long telegramId, String intro) {
        MenuMode mode = modes.find(telegramId).orElse(null);
        if (mode == MenuMode.CUSTOMER) {
            return CustomerMenuScreen.build(intro);
        }
        if (mode == MenuMode.BUSINESS) {
            return users.findByTelegramId(telegramId).map(business::home)
                    .orElseGet(() -> StartScreen.build(intro));
        }
        return StartScreen.build(intro);
    }
}
