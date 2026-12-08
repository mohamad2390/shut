package com.shut.telegram.phone;

import com.shut.auth.AccountLinkService;
import com.shut.auth.AccountMergeConflictException;
import com.shut.auth.InvalidOtpException;
import com.shut.auth.InvalidPhoneException;
import com.shut.auth.OtpService;
import com.shut.auth.PhoneNumbers;
import com.shut.auth.TooManyOtpRequestsException;
import com.shut.common.text.PersianDigits;
import com.shut.telegram.account.TelegramAccountResolver;
import com.shut.telegram.client.TelegramApiClient;
import com.shut.telegram.config.TelegramBotEnabled;
import com.shut.telegram.conversation.ConversationService;
import com.shut.telegram.conversation.ConversationState;
import com.shut.telegram.conversation.ConversationStep;
import com.shut.telegram.dispatch.UpdateHandler;
import com.shut.telegram.membership.MembershipGate;
import com.shut.telegram.menu.MyInfoScreen;
import com.shut.telegram.messaging.BotMessenger;
import com.shut.telegram.model.Contact;
import com.shut.telegram.model.Message;
import com.shut.telegram.model.SendReplyKeyboardRequest;
import com.shut.telegram.model.Update;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Ties a phone number to the member's profile, in two ways. A contact that belongs to the sender is accepted as is,
 * since Telegram vouches for the number. A typed number gets a code by SMS, and the code sent back proves it is theirs.
 * Either way, nobody can claim a number that is not theirs.
 */
@Component
@TelegramBotEnabled
@Order(Ordered.LOWEST_PRECEDENCE)
class PhoneInputHandler implements UpdateHandler {

    private static final String PHONE_KEY = "phone";

    private final ConversationService conversations;
    private final MembershipGate membershipGate;
    private final TelegramAccountResolver accounts;
    private final AccountLinkService links;
    private final OtpService otp;
    private final TelegramApiClient telegram;
    private final BotMessenger messenger;

    PhoneInputHandler(ConversationService conversations, MembershipGate membershipGate,
                      TelegramAccountResolver accounts, AccountLinkService links, OtpService otp,
                      TelegramApiClient telegram, BotMessenger messenger) {
        this.conversations = conversations;
        this.membershipGate = membershipGate;
        this.accounts = accounts;
        this.links = links;
        this.otp = otp;
        this.telegram = telegram;
        this.messenger = messenger;
    }

    @Override
    public boolean supports(Update update) {
        Message message = update.message();
        return message != null
                && message.from() != null
                && (message.contact() != null || (message.text() != null && !message.text().startsWith("/")))
                && conversations.find(message.from().id())
                .filter(state -> state.getStep() == ConversationStep.AWAITING_PHONE_CONTACT
                        || state.getStep() == ConversationStep.AWAITING_PHONE_CODE)
                .isPresent();
    }

    @Override
    public void handle(Update update) {
        Message message = update.message();
        long chatId = message.chat().id();
        long telegramId = message.from().id();
        if (!membershipGate.admit(telegramId, chatId)) {
            return;
        }
        if (message.contact() != null) {
            ownContact(message, message.contact());
            return;
        }
        String text = PersianDigits.toAscii(message.text()).trim();
        ConversationState state = conversations.find(telegramId).orElse(null);
        if (state != null && state.getStep() == ConversationStep.AWAITING_PHONE_CODE && text.matches("\\d{6}")) {
            checkCode(message, state.getData().get(PHONE_KEY), text);
            return;
        }
        sendCode(message, text);
    }

    /** The shared contact is trusted only when it is the sender's own. */
    private void ownContact(Message message, Contact contact) {
        long chatId = message.chat().id();
        if (contact.userId() == null || contact.userId() != message.from().id()) {
            telegram.sendWithReplyKeyboard(SendReplyKeyboardRequest.askForContact(
                    chatId, PhoneTexts.NOT_YOURS, PhoneTexts.BUTTON));
            return;
        }
        try {
            link(message, PhoneNumbers.normalize(contact.phoneNumber()));
        } catch (InvalidPhoneException e) {
            telegram.sendWithReplyKeyboard(SendReplyKeyboardRequest.askForContact(
                    chatId, PhoneTexts.NOT_IRANIAN, PhoneTexts.BUTTON));
        }
    }

    /** A typed number: texts it a code and waits for the code. */
    private void sendCode(Message message, String typed) {
        long chatId = message.chat().id();
        long telegramId = message.from().id();
        try {
            String phone = PhoneNumbers.normalize(typed);
            otp.request(phone);
            conversations.begin(telegramId, ConversationStep.AWAITING_PHONE_CODE, Map.of(PHONE_KEY, phone));
            telegram.sendWithReplyKeyboard(SendReplyKeyboardRequest.removeKeyboard(chatId, PhoneTexts.CODE_SENT));
        } catch (InvalidPhoneException e) {
            telegram.sendWithReplyKeyboard(SendReplyKeyboardRequest.askForContact(
                    chatId, PhoneTexts.NOT_IRANIAN, PhoneTexts.BUTTON));
        } catch (TooManyOtpRequestsException e) {
            messenger.sendText(chatId, PhoneTexts.TOO_MANY);
        }
    }

    private void checkCode(Message message, String phone, String code) {
        try {
            otp.verify(phone, code);
        } catch (InvalidOtpException e) {
            messenger.sendText(message.chat().id(), PhoneTexts.WRONG_CODE);
            return;
        }
        link(message, phone);
    }

    private void link(Message message, String phone) {
        long chatId = message.chat().id();
        String text;
        try {
            text = switch (links.linkPhone(accounts.resolve(message.from()).getId(), phone)) {
                case LINKED -> PhoneTexts.LINKED;
                case MERGED -> PhoneTexts.MERGED;
                case ALREADY_LINKED -> PhoneTexts.ALREADY;
                case DIFFERENT_PHONE -> PhoneTexts.DIFFERENT_PHONE;
                case BLOCKED -> PhoneTexts.BLOCKED;
            };
        } catch (AccountMergeConflictException e) {
            text = PhoneTexts.CONFLICT;
        }
        conversations.clear(message.from().id());
        telegram.sendWithReplyKeyboard(SendReplyKeyboardRequest.removeKeyboard(chatId, text));
        messenger.send(chatId, accounts.resolve(message.from()).isProvider()
                ? MyInfoScreen.forSpecialist() : MyInfoScreen.forCustomer());
    }
}
