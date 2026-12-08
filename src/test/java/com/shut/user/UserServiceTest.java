package com.shut.user;

import com.shut.user.dto.UserOnboardingRequest;
import com.shut.user.entity.Role;
import com.shut.user.entity.RoleCodes;
import com.shut.user.entity.TelegramAccount;
import com.shut.user.entity.User;
import com.shut.user.repository.TelegramAccountRepository;
import com.shut.user.repository.UserRepository;
import com.shut.user.service.RoleService;
import com.shut.user.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserServiceTest {

    private final UserRepository users = mock(UserRepository.class);
    private final TelegramAccountRepository accounts = mock(TelegramAccountRepository.class);
    private final RoleService roles = mock(RoleService.class);
    private final UserService service = new UserService(users, accounts, roles);

    private static UserOnboardingRequest request() {
        return new UserOnboardingRequest(10L, "ali", "علی", "رضایی");
    }

    private static User withId(User user, long id) {
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }

    @Test
    void aNewAccountGetsAProfileWithTheDefaultRolesAndItsTelegramAccount() {
        when(accounts.findById(10L)).thenReturn(Optional.empty());
        when(users.save(any(User.class))).thenAnswer(call -> withId(call.getArgument(0), 1L));
        when(roles.defaultRoles()).thenReturn(List.of(new Role(RoleCodes.CUSTOMER, "کاربر عادی")));

        User user = service.onboard(request());

        assertThat(user.hasRole(RoleCodes.CUSTOMER)).isTrue();
        assertThat(user.isProvider()).isFalse();
        verify(accounts).save(any(TelegramAccount.class));
    }

    @Test
    void aKnownAccountKeepsItsRolesAndGetsNoneAgain() {
        User existing = withId(new User(10L, "علی"), 1L);
        existing.addRole(new Role(RoleCodes.PROVIDER, "متخصص"));
        when(accounts.findById(10L)).thenReturn(Optional.of(new TelegramAccount(10L, 1L, "ali")));
        when(users.findById(1L)).thenReturn(Optional.of(existing));

        User user = service.onboard(request());

        assertThat(user.isProvider()).isTrue();
        verify(roles, never()).defaultRoles();
        verify(accounts, never()).save(any());
    }

    @Test
    void aSecondTelegramAccountOnTheProfileDoesNotOverwriteItsName() {
        User existing = withId(new User(10L, "علی"), 1L);
        existing.setTelegramUsername("ali");
        TelegramAccount second = new TelegramAccount(20L, 1L, null);
        when(accounts.findById(20L)).thenReturn(Optional.of(second));
        when(users.findById(1L)).thenReturn(Optional.of(existing));

        service.onboard(new UserOnboardingRequest(20L, "reza_admin", "رضا", null));

        assertThat(existing.getFirstName()).isEqualTo("علی");
        assertThat(existing.getTelegramUsername()).isEqualTo("ali");
        assertThat(existing.getTelegramId()).isEqualTo(10L);
        assertThat(second.getUsername()).isEqualTo("reza_admin");
    }

    @Test
    void aWebOnlyProfileGetsItsFirstTelegramAccount() {
        User webOnly = withId(new User(null, null), 1L);
        when(accounts.findById(10L)).thenReturn(Optional.of(new TelegramAccount(10L, 1L, null)));
        when(users.findById(1L)).thenReturn(Optional.of(webOnly));

        service.onboard(request());

        assertThat(webOnly.getTelegramId()).isEqualTo(10L);
        assertThat(webOnly.getFirstName()).isEqualTo("علی");
    }
}
