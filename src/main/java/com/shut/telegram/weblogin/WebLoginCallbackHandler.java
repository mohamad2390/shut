package com.shut.telegram.weblogin;

import com.shut.auth.InvalidOtpException;
import com.shut.auth.TelegramSignInService;
import com.shut.auth.TooManyOtpRequestsException;
import com.shut.telegram.client.TelegramApiClient;
import com.shut.telegram.config.TelegramBotEnabled;
import com.shut.telegram.handler.CallbackContext;
import com.shut.telegram.handler.CallbackHandler;
import com.shut.telegram.membership.MembershipGate;
import com.shut.telegram.messaging.BotMessenger;
import com.shut.telegram.model.TelegramUser;
import org.springframework.stereotype.Component;

/** The "get code" button of a website sign-in: whoever presses it gets the code for that sign-in. */
@Component
@TelegramBotEnabled
class WebLoginCallbackHandler extends CallbackHandler {

    private final TelegramSignInService signIn;
    private final BotMessenger messenger;

    WebLoginCallbackHandler(TelegramApiClient telegram, MembershipGate membershipGate, TelegramSignInService signIn,
                            BotMessenger messenger) {
        super(telegram, membershipGate);
        this.signIn = signIn;
        this.messenger = messenger;
    }

    @Override
    protected String prefix() {
        return WebLoginPrompt.PREFIX;
    }

    @Override
    protected void onCallback(CallbackContext context) {
        TelegramUser user = context.user();
        try {
            String code = signIn.issueCode(context.arg(0), user.id(), user.username(), user.firstName(),
                    user.lastName());
            messenger.sendText(context.chatId(), WebLoginTexts.code(code));
        } catch (InvalidOtpException e) {
            messenger.sendText(context.chatId(), WebLoginTexts.EXPIRED);
        } catch (TooManyOtpRequestsException e) {
            messenger.sendText(context.chatId(), WebLoginTexts.TOO_MANY);
        }
    }
}
