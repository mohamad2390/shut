package com.shut.auth;

import com.shut.user.entity.User;
import com.shut.user.exception.UserNotFoundException;
import com.shut.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Ties a phone number to the profile a Telegram account uses. If the number already belongs to another profile (for
 * instance one made on the web), the Telegram account joins that profile: its data moves over and the empty profile it
 * had is deleted. Several Telegram accounts can end up on one profile, which is how the admins of a studio share one.
 *
 * <p>The caller must have proved that the person owns the number (a code by SMS, or the contact Telegram vouches for).
 */
@Service
public class AccountLinkService {

    public enum Result {
        /** The number now belongs to the profile. */
        LINKED,
        /** The number belonged to another profile; the Telegram account now uses that one. */
        MERGED,
        /** The profile already had this number. */
        ALREADY_LINKED,
        /** The Telegram account's profile has another number, so it cannot join this number's profile. */
        DIFFERENT_PHONE,
        /** One of the two profiles is blocked. */
        BLOCKED
    }

    private final UserRepository users;
    private final AccountMerger merger;

    public AccountLinkService(UserRepository users, AccountMerger merger) {
        this.users = users;
        this.merger = merger;
    }

    /**
     * @param userId the profile the Telegram account uses now
     * @param phone  normalized, see {@link PhoneNumbers}
     * @throws AccountMergeConflictException if both profiles hold data that collides; nothing is changed then
     */
    @Transactional
    public Result linkPhone(Long userId, String phone) {
        User user = users.findById(userId).orElseThrow(() -> new UserNotFoundException(userId));
        if (phone.equals(user.getPhoneNumber())) {
            return Result.ALREADY_LINKED;
        }
        Optional<User> owner = users.findByPhoneNumber(phone);
        if (owner.isEmpty()) {
            user.setPhoneNumber(phone);
            return Result.LINKED;
        }
        User target = owner.get();
        if (user.getPhoneNumber() != null) {
            return Result.DIFFERENT_PHONE;
        }
        if (!user.isActive() || !target.isActive()) {
            return Result.BLOCKED;
        }
        join(user, target);
        return Result.MERGED;
    }

    /** Moves {@code from} into {@code target} and deletes {@code from}. */
    private void join(User from, User target) {
        from.getRoles().forEach(target::addRole);
        if (target.getFirstName() == null) {
            target.setFirstName(from.getFirstName());
        }
        if (target.getLastName() == null) {
            target.setLastName(from.getLastName());
        }
        Long firstTelegramId = from.getTelegramId();
        String username = from.getTelegramUsername();
        users.flush();
        merger.moveEverything(from.getId(), target.getId());
        users.delete(from);
        // The delete must reach the database first: a Telegram id is unique across profiles.
        users.flush();
        if (target.getTelegramId() == null && firstTelegramId != null) {
            target.setTelegramId(firstTelegramId);
            target.setTelegramUsername(username);
        }
    }
}
