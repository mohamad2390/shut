package com.shut.telegram.weblogin;

import com.shut.telegram.config.TelegramBotEnabled;
import com.shut.telegram.messaging.BotMessenger;
import com.shut.telegram.messaging.KeyboardBuilder;
import com.shut.telegram.messaging.Screen;
import com.shut.telegram.model.InlineKeyboardButton;
import org.springframework.stereotype.Component;

/** Opens a website sign-in link inside the bot: one button that hands out the code. */
@Component
@TelegramBotEnabled
public class WebLoginPrompt {

    static final String PREFIX = "wl";

    private final BotMessenger messenger;

    WebLoginPrompt(BotMessenger messenger) {
        this.messenger = messenger;
    }

    public void offer(long chatId, String token) {
        messenger.send(chatId, new Screen(WebLoginTexts.OFFER, new KeyboardBuilder()
                .row(InlineKeyboardButton.callback(WebLoginTexts.BUTTON, PREFIX + ":" + token))
                .build()));
    }
}
