package com.shut.user.service;

import com.shut.user.dto.UpdateUserRequest;
import com.shut.user.dto.UserOnboardingRequest;
import com.shut.user.entity.TelegramAccount;
import com.shut.user.entity.User;
import com.shut.user.exception.UserNotFoundException;
import com.shut.user.repository.TelegramAccountRepository;
import com.shut.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final TelegramAccountRepository telegramAccounts;
    private final RoleService roleService;

    public UserService(UserRepository userRepository, TelegramAccountRepository telegramAccounts,
                       RoleService roleService) {
        this.userRepository = userRepository;
        this.telegramAccounts = telegramAccounts;
        this.roleService = roleService;
    }

    /**
     * The profile of a Telegram account. A new account gets a new profile with the default roles; a known one is
     * refreshed with the public fields Telegram reports. Only the profile's first account (the one notifications go
     * to) overwrites the profile's name; the others only fill what is empty.
     */
    @Transactional
    public User onboard(UserOnboardingRequest request) {
        String username = blankToNull(request.telegramUsername());
        TelegramAccount account = telegramAccounts.findById(request.telegramId()).orElse(null);
        if (account != null) {
            User user = userRepository.findById(account.getUserId())
                    .orElseThrow(() -> new UserNotFoundException(account.getUserId()));
            account.setUsername(username);
            refresh(user, request, username);
            return user;
        }
        User user = new User(request.telegramId(), blankToNull(request.firstName()));
        user.setTelegramUsername(username);
        user.setLastName(blankToNull(request.lastName()));
        roleService.defaultRoles().forEach(user::addRole);
        user = userRepository.save(user);
        telegramAccounts.save(new TelegramAccount(request.telegramId(), user.getId(), username));
        return user;
    }

    private void refresh(User user, UserOnboardingRequest request, String username) {
        if (user.getTelegramId() == null) {
            user.setTelegramId(request.telegramId());
        }
        boolean first = request.telegramId().equals(user.getTelegramId());
        if (first || user.getTelegramUsername() == null) {
            user.setTelegramUsername(username);
        }
        if (first || user.getFirstName() == null) {
            user.setFirstName(blankToNull(request.firstName()));
        }
        if (first || user.getLastName() == null) {
            user.setLastName(blankToNull(request.lastName()));
        }
    }

    @Transactional(readOnly = true)
    public User findById(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new UserNotFoundException(id));
    }

    @Transactional
    public User update(Long id, UpdateUserRequest request) {
        User user = findById(id);
        if (request.firstName() != null) user.setFirstName(blankToNull(request.firstName()));
        if (request.lastName() != null) user.setLastName(blankToNull(request.lastName()));
        if (request.telegramUsername() != null) user.setTelegramUsername(blankToNull(request.telegramUsername()));
        if (request.phoneNumber() != null) user.setPhoneNumber(blankToNull(request.phoneNumber()));
        return user;
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
