package com.shut.telegram.phone;

import com.shut.auth.AccountLinkService;
import com.shut.auth.InvalidOtpException;
import com.shut.auth.OtpService;
import com.shut.telegram.account.TelegramAccountResolver;
import com.shut.telegram.client.TelegramApiClient;
import com.shut.telegram.conversation.ConversationService;
import com.shut.telegram.conversation.ConversationState;
import com.shut.telegram.conversation.ConversationStep;
import com.shut.telegram.membership.MembershipGate;
import com.shut.telegram.messaging.BotMessenger;
import com.shut.telegram.model.Chat;
import com.shut.telegram.model.Contact;
import com.shut.telegram.model.Message;
import com.shut.telegram.model.SendReplyKeyboardRequest;
import com.shut.telegram.model.TelegramUser;
import com.shut.telegram.model.Update;
import com.shut.user.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PhoneInputHandlerTest {

    private static final long TELEGRAM_ID = 555L;
    private static final long CHAT_ID = 555L;

    @Mock ConversationService conversations;
    @Mock MembershipGate gate;
    @Mock TelegramAccountResolver accounts;
    @Mock AccountLinkService links;
    @Mock OtpService otp;
    @Mock TelegramApiClient telegram;
    @Mock BotMessenger messenger;

    PhoneInputHandler handler;

    @BeforeEach
    void setUp() {
        handler = new PhoneInputHandler(conversations, gate, accounts, links, otp, telegram, messenger);
    }

    private static TelegramUser sender() {
        return new TelegramUser(TELEGRAM_ID, false, "علی", null, null);
    }

    private static Update messageWith(String text, Contact contact) {
        Message message = new Message(1, sender(), new Chat(CHAT_ID, "private"), text, null, null, null, null, null,
                contact);
        return new Update(1, message, null, null);
    }

    private void waitingForContact() {
        ConversationState state = mock(ConversationState.class);
        when(state.getStep()).thenReturn(ConversationStep.AWAITING_PHONE_CONTACT);
        when(conversations.find(TELEGRAM_ID)).thenReturn(Optional.of(state));
    }

    private String sentText() {
        ArgumentCaptor<SendReplyKeyboardRequest> request = ArgumentCaptor.forClass(SendReplyKeyboardRequest.class);
        verify(telegram).sendWithReplyKeyboard(request.capture());
        return request.getValue().text();
    }

    @Test
    void handlesContactsAndTextOnlyWhileWaitingForOne() {
        waitingForContact();
        assertThat(handler.supports(messageWith(null, new Contact("989121234567", "علی", TELEGRAM_ID)))).isTrue();
        waitingForCode();
        assertThat(handler.supports(messageWith("123456", null))).isTrue();
        waitingForContact();
        assertThat(handler.supports(messageWith("سلام", null))).isTrue();
        assertThat(handler.supports(messageWith("/cancel", null))).isFalse();

        when(conversations.find(TELEGRAM_ID)).thenReturn(Optional.empty());
        assertThat(handler.supports(messageWith(null, new Contact("989121234567", "علی", TELEGRAM_ID)))).isFalse();
    }

    @Test
    void theMemberOwnNumberIsLinkedAndTheKeyboardRemoved() {
        User user = mock(User.class);
        when(user.getId()).thenReturn(1L);
        when(gate.admit(TELEGRAM_ID, CHAT_ID)).thenReturn(true);
        when(accounts.resolve(any())).thenReturn(user);
        when(links.linkPhone(1L, "09121234567")).thenReturn(AccountLinkService.Result.LINKED);

        handler.handle(messageWith(null, new Contact("+98 912 123 4567", "علی", TELEGRAM_ID)));

        assertThat(sentText()).isEqualTo(PhoneTexts.LINKED);
        verify(conversations).clear(TELEGRAM_ID);
        verify(messenger).send(eq(CHAT_ID), any());
    }

    @Test
    void someoneElsesContactIsRefusedAndNothingIsLinked() {
        when(gate.admit(TELEGRAM_ID, CHAT_ID)).thenReturn(true);

        handler.handle(messageWith(null, new Contact("989121234567", "رضا", 999L)));

        assertThat(sentText()).isEqualTo(PhoneTexts.NOT_YOURS);
        verify(links, never()).linkPhone(any(), any());
        verify(conversations, never()).clear(TELEGRAM_ID);
    }

    @Test
    void aForeignNumberIsRefused() {
        User user = mock(User.class);
        when(gate.admit(TELEGRAM_ID, CHAT_ID)).thenReturn(true);
        when(accounts.resolve(any())).thenReturn(user);

        handler.handle(messageWith(null, new Contact("14155550123", "علی", TELEGRAM_ID)));

        assertThat(sentText()).isEqualTo(PhoneTexts.NOT_IRANIAN);
        verify(links, never()).linkPhone(any(), any());
    }

    private void waitingForCode() {
        ConversationState state = mock(ConversationState.class);
        when(state.getStep()).thenReturn(ConversationStep.AWAITING_PHONE_CODE);
        when(state.getData()).thenReturn(java.util.Map.of("phone", "09121234567"));
        when(conversations.find(TELEGRAM_ID)).thenReturn(Optional.of(state));
    }

    @Test
    void aTypedNumberGetsACodeBySmsAndTheBotWaitsForIt() {
        when(gate.admit(TELEGRAM_ID, CHAT_ID)).thenReturn(true);
        waitingForContact();

        handler.handle(messageWith("۰۹۱۲۱۲۳۴۵۶۷", null));

        verify(otp).request("09121234567");
        verify(conversations).begin(TELEGRAM_ID, ConversationStep.AWAITING_PHONE_CODE,
                java.util.Map.of("phone", "09121234567"));
        assertThat(sentText()).isEqualTo(PhoneTexts.CODE_SENT);
        verify(links, never()).linkPhone(any(), any());
    }

    @Test
    void aTypedForeignNumberGetsNoCode() {
        when(gate.admit(TELEGRAM_ID, CHAT_ID)).thenReturn(true);
        waitingForContact();

        handler.handle(messageWith("+14155550123", null));

        assertThat(sentText()).isEqualTo(PhoneTexts.NOT_IRANIAN);
        verify(otp, never()).request(any());
    }

    @Test
    void theRightCodeLinksThePhone() {
        User user = mock(User.class);
        when(user.getId()).thenReturn(1L);
        when(gate.admit(TELEGRAM_ID, CHAT_ID)).thenReturn(true);
        when(accounts.resolve(any())).thenReturn(user);
        when(links.linkPhone(1L, "09121234567")).thenReturn(AccountLinkService.Result.MERGED);
        waitingForCode();

        handler.handle(messageWith("123456", null));

        verify(otp).verify("09121234567", "123456");
        assertThat(sentText()).isEqualTo(PhoneTexts.MERGED);
        verify(conversations).clear(TELEGRAM_ID);
    }

    @Test
    void aWrongCodeLinksNothingAndKeepsWaiting() {
        when(gate.admit(TELEGRAM_ID, CHAT_ID)).thenReturn(true);
        waitingForCode();
        org.mockito.Mockito.doThrow(new InvalidOtpException()).when(otp).verify("09121234567", "000000");

        handler.handle(messageWith("000000", null));

        verify(messenger).sendText(CHAT_ID, PhoneTexts.WRONG_CODE);
        verify(links, never()).linkPhone(any(), any());
        verify(conversations, never()).clear(TELEGRAM_ID);
    }

    @Test
    void aMergeThatCollidesIsExplainedAndNothingIsLost() {
        User user = mock(User.class);
        when(user.getId()).thenReturn(1L);
        when(gate.admit(TELEGRAM_ID, CHAT_ID)).thenReturn(true);
        when(accounts.resolve(any())).thenReturn(user);
        when(links.linkPhone(1L, "09121234567"))
                .thenThrow(new com.shut.auth.AccountMergeConflictException("x", new RuntimeException()));

        handler.handle(messageWith(null, new Contact("989121234567", "علی", TELEGRAM_ID)));

        assertThat(sentText()).isEqualTo(PhoneTexts.CONFLICT);
    }
}
