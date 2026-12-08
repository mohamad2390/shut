package com.shut.auth;

import com.shut.user.entity.Role;
import com.shut.user.entity.RoleCodes;
import com.shut.user.entity.User;
import com.shut.user.exception.UserNotFoundException;
import com.shut.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountLinkServiceTest {

    private static final String PHONE = "09121234567";

    @Mock UserRepository users;
    @Mock AccountMerger merger;

    AccountLinkService service;

    @BeforeEach
    void setUp() {
        service = new AccountLinkService(users, merger);
    }

    private static User user(long id, Long telegramId) {
        User user = new User(telegramId, null);
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }

    @Test
    void aFreeNumberIsSimplyLinked() {
        User telegram = user(1L, 555L);
        when(users.findById(1L)).thenReturn(Optional.of(telegram));
        when(users.findByPhoneNumber(PHONE)).thenReturn(Optional.empty());

        assertThat(service.linkPhone(1L, PHONE)).isEqualTo(AccountLinkService.Result.LINKED);
        assertThat(telegram.getPhoneNumber()).isEqualTo(PHONE);
    }

    @Test
    void theSameNumberAgainChangesNothing() {
        User telegram = user(1L, 555L);
        telegram.setPhoneNumber(PHONE);
        when(users.findById(1L)).thenReturn(Optional.of(telegram));

        assertThat(service.linkPhone(1L, PHONE)).isEqualTo(AccountLinkService.Result.ALREADY_LINKED);
        verify(users, never()).delete(any());
    }

    @Test
    void theTelegramAccountJoinsTheProfileThatOwnsTheNumber() {
        User telegram = user(1L, 555L);
        telegram.setTelegramUsername("ali");
        telegram.addRole(new Role(RoleCodes.PROVIDER, "متخصص"));
        User web = user(2L, null);
        web.setPhoneNumber(PHONE);
        when(users.findById(1L)).thenReturn(Optional.of(telegram));
        when(users.findByPhoneNumber(PHONE)).thenReturn(Optional.of(web));

        assertThat(service.linkPhone(1L, PHONE)).isEqualTo(AccountLinkService.Result.MERGED);

        InOrder order = inOrder(merger, users);
        order.verify(merger).moveEverything(1L, 2L);
        order.verify(users).delete(telegram);
        order.verify(users).flush();
        assertThat(web.getTelegramId()).isEqualTo(555L);
        assertThat(web.getTelegramUsername()).isEqualTo("ali");
        assertThat(web.isProvider()).isTrue();
    }

    @Test
    void aSecondTelegramAccountOfTheSameProfileJoinsWithoutReplacingTheFirst() {
        User second = user(3L, 777L);
        User profile = user(2L, 555L);
        profile.setPhoneNumber(PHONE);
        when(users.findById(3L)).thenReturn(Optional.of(second));
        when(users.findByPhoneNumber(PHONE)).thenReturn(Optional.of(profile));

        assertThat(service.linkPhone(3L, PHONE)).isEqualTo(AccountLinkService.Result.MERGED);
        assertThat(profile.getTelegramId()).isEqualTo(555L);
    }

    @Test
    void anAccountWithAnotherNumberCannotJoinThisNumbersProfile() {
        User telegram = user(1L, 555L);
        telegram.setPhoneNumber("09350000000");
        User other = user(3L, 777L);
        other.setPhoneNumber(PHONE);
        when(users.findById(1L)).thenReturn(Optional.of(telegram));
        when(users.findByPhoneNumber(PHONE)).thenReturn(Optional.of(other));

        assertThat(service.linkPhone(1L, PHONE)).isEqualTo(AccountLinkService.Result.DIFFERENT_PHONE);
        verify(merger, never()).moveEverything(any(), any());
    }

    @Test
    void aBlockedProfileIsNeverJoinedToAnother() {
        User telegram = user(1L, 555L);
        telegram.setActive(false);
        User web = user(2L, null);
        web.setPhoneNumber(PHONE);
        when(users.findById(1L)).thenReturn(Optional.of(telegram));
        when(users.findByPhoneNumber(PHONE)).thenReturn(Optional.of(web));

        assertThat(service.linkPhone(1L, PHONE)).isEqualTo(AccountLinkService.Result.BLOCKED);
        verify(merger, never()).moveEverything(any(), any());
    }

    @Test
    void aCollisionStopsTheMergeAndKeepsBothProfiles() {
        User telegram = user(1L, 555L);
        User web = user(2L, null);
        web.setPhoneNumber(PHONE);
        when(users.findById(1L)).thenReturn(Optional.of(telegram));
        when(users.findByPhoneNumber(PHONE)).thenReturn(Optional.of(web));
        doThrow(new AccountMergeConflictException("x", new RuntimeException())).when(merger).moveEverything(1L, 2L);

        assertThatThrownBy(() -> service.linkPhone(1L, PHONE)).isInstanceOf(AccountMergeConflictException.class);
        verify(users, never()).delete(any());
    }

    @Test
    void anUnknownAccountFails() {
        when(users.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.linkPhone(9L, PHONE)).isInstanceOf(UserNotFoundException.class);
    }
}
