package com.shut.telegram.weblogin;

import com.shut.auth.TelegramCodeSender;
import com.shut.telegram.config.TelegramBotEnabled;
import com.shut.telegram.messaging.BotMessenger;
import org.springframework.stereotype.Component;

/** Delivers a website sign-in code to a Telegram account as a message from the bot. */
@Component
@TelegramBotEnabled
class BotTelegramCodeSender implements TelegramCodeSender {

    private final BotMessenger messenger;

    BotTelegramCodeSender(BotMessenger messenger) {
        this.messenger = messenger;
    }

    @Override
    public void send(long telegramId, String code) {
        messenger.sendText(telegramId, WebLoginTexts.usernameCode(code));
    }
}
