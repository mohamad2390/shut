package com.shut.auth;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OtpServiceTest {

    private static final String PHONE = "09121234567";
    private static final Instant START = Instant.parse("2026-11-15T10:00:00Z");

    @Mock OtpCodeRepository codes;
    @Mock SmsSender sms;

    Clock clock = Clock.fixed(START, ZoneId.of("Asia/Tehran"));
    OtpService service;

    @BeforeEach
    void setUp() {
        service = new OtpService(codes, sms, clock);
    }

    private OffsetDateTime now() {
        return OffsetDateTime.now(clock);
    }

    /** Asks for a code and returns what was stored and the digits that were "sent". */
    private record Sent(OtpCode stored, String code) {
    }

    private Sent requestCode() {
        when(codes.findFirstByPhoneOrderByIdDesc(PHONE)).thenReturn(Optional.empty());
        when(codes.countByPhoneAndCreatedAtAfter(eq(PHONE), any())).thenReturn(0L);
        service.request(PHONE);
        ArgumentCaptor<OtpCode> stored = ArgumentCaptor.forClass(OtpCode.class);
        ArgumentCaptor<String> code = ArgumentCaptor.forClass(String.class);
        verify(codes).save(stored.capture());
        verify(sms).send(eq(PHONE), code.capture());
        return new Sent(stored.getValue(), code.getValue());
    }

    @Test
    void aCodeIsSixDigitsAndOnlyItsHashIsStored() {
        Sent sent = requestCode();

        assertThat(sent.code()).matches("\\d{6}");
        assertThat(sent.stored().getCodeHash()).hasSize(64);
        assertThat(sent.stored().getExpiresAt()).isEqualTo(now().plus(OtpService.LIFETIME));
    }

    @Test
    void asecondRequestWithinAMinuteIsRefused() {
        when(codes.findFirstByPhoneOrderByIdDesc(PHONE))
                .thenReturn(Optional.of(new OtpCode(PHONE, "h", now().plusMinutes(2), now().minusSeconds(30))));

        assertThatThrownBy(() -> service.request(PHONE)).isInstanceOf(TooManyOtpRequestsException.class);
        verify(sms, never()).send(any(), any());
    }

    @Test
    void fiveInAnHourIsTheLimit() {
        when(codes.findFirstByPhoneOrderByIdDesc(PHONE))
                .thenReturn(Optional.of(new OtpCode(PHONE, "h", now(), now().minusMinutes(5))));
        when(codes.countByPhoneAndCreatedAtAfter(eq(PHONE), any())).thenReturn(5L);

        assertThatThrownBy(() -> service.request(PHONE)).isInstanceOf(TooManyOtpRequestsException.class);
    }

    @Test
    void theRightCodeWorksOnceAndPersianDigitsAreAccepted() {
        Sent sent = requestCode();
        when(codes.findFirstByPhoneAndUsedFalseOrderByIdDesc(PHONE)).thenReturn(Optional.of(sent.stored()));
        String persian = sent.code().chars().mapToObj(c -> String.valueOf((char) ('۰' + (c - '0'))))
                .reduce("", String::concat);

        assertThatCode(() -> service.verify(PHONE, " " + persian + " ")).doesNotThrowAnyException();
        assertThat(sent.stored().isUsed()).isTrue();

        when(codes.findFirstByPhoneAndUsedFalseOrderByIdDesc(PHONE)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.verify(PHONE, sent.code())).isInstanceOf(InvalidOtpException.class);
    }

    @Test
    void aWrongCodeIsCountedAndFiveBurnTheCode() {
        Sent sent = requestCode();
        when(codes.findFirstByPhoneAndUsedFalseOrderByIdDesc(PHONE)).thenReturn(Optional.of(sent.stored()));
        String wrong = sent.code().equals("000000") ? "111111" : "000000";

        for (int i = 0; i < OtpService.MAX_WRONG_ATTEMPTS; i++) {
            assertThatThrownBy(() -> service.verify(PHONE, wrong)).isInstanceOf(InvalidOtpException.class);
        }
        assertThat(sent.stored().getAttempts()).isEqualTo(OtpService.MAX_WRONG_ATTEMPTS);

        assertThatThrownBy(() -> service.verify(PHONE, sent.code())).isInstanceOf(InvalidOtpException.class);
        assertThat(sent.stored().isUsed()).isFalse();
    }

    @Test
    void anExpiredCodeIsRefused() {
        Sent sent = requestCode();
        OtpCode expired = new OtpCode(PHONE, sent.stored().getCodeHash(), now().minusSeconds(1), now().minusMinutes(3));
        when(codes.findFirstByPhoneAndUsedFalseOrderByIdDesc(PHONE)).thenReturn(Optional.of(expired));

        assertThatThrownBy(() -> service.verify(PHONE, sent.code())).isInstanceOf(InvalidOtpException.class);
    }

    @Test
    void noCodeAtAllIsRefused() {
        when(codes.findFirstByPhoneAndUsedFalseOrderByIdDesc(PHONE)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.verify(PHONE, null)).isInstanceOf(InvalidOtpException.class);
    }

    @Test
    void aCodeCanBeDeliveredByAnyChannelUnderAnyKey() {
        when(codes.findFirstByPhoneOrderByIdDesc("tg:ali_photo")).thenReturn(Optional.empty());
        java.util.concurrent.atomic.AtomicReference<String> delivered = new java.util.concurrent.atomic.AtomicReference<>();

        service.request("tg:ali_photo", delivered::set);

        assertThat(delivered.get()).hasSize(6);
        verify(sms, never()).send(any(), any());
    }
}
