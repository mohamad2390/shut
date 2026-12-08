package com.shut.telegram.dispatch;

import com.shut.telegram.client.TelegramApiClient;
import com.shut.telegram.client.TelegramApiException;
import com.shut.telegram.config.TelegramBotEnabled;
import com.shut.telegram.handler.BotMessages;
import com.shut.telegram.model.Chat;
import com.shut.telegram.model.SendMessageRequest;
import com.shut.telegram.model.TelegramUser;
import com.shut.telegram.model.Update;
import com.shut.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Keeps blocked accounts out of the bot, the same way the web refuses them. An administrator blocks an account in the
 * admin panel; from then on every message, button press and widget tap from it is answered with a short notice and
 * goes no further. A sender who has no account yet is not blocked.
 */
@Component
@TelegramBotEnabled
public class BlockedUsers {

    private static final Logger log = LoggerFactory.getLogger(BlockedUsers.class);

    private final UserRepository users;
    private final TelegramApiClient telegram;

    public BlockedUsers(UserRepository users, TelegramApiClient telegram) {
        this.users = users;
        this.telegram = telegram;
    }

    /** Returns true if the update comes from a blocked account and has been answered; the caller then stops. */
    public boolean refuse(Update update) {
        TelegramUser sender = sender(update);
        if (sender == null || !isBlocked(sender.id())) {
            return false;
        }
        try {
            if (update.callbackQuery() != null) {
                telegram.answerCallbackQuery(update.callbackQuery().id());
            }
            Chat chat = chat(update);
            if (chat != null && chat.isPrivate()) {
                telegram.sendMessage(SendMessageRequest.text(chat.id(), BotMessages.BLOCKED));
            }
        } catch (TelegramApiException e) {
            log.warn("Could not tell a blocked account about it: {}", e.getMessage());
        }
        return true;
    }

    private boolean isBlocked(long telegramId) {
        return users.findByTelegramId(telegramId).map(user -> !user.isActive()).orElse(false);
    }

    private static TelegramUser sender(Update update) {
        if (update.message() != null) {
            return update.message().from();
        }
        if (update.callbackQuery() != null) {
            return update.callbackQuery().from();
        }
        return update.widgetQuery() == null ? null : update.widgetQuery().from();
    }

    private static Chat chat(Update update) {
        if (update.message() != null) {
            return update.message().chat();
        }
        if (update.callbackQuery() != null && update.callbackQuery().message() != null) {
            return update.callbackQuery().message().chat();
        }
        return update.widgetQuery() == null ? null : update.widgetQuery().chat();
    }
}
