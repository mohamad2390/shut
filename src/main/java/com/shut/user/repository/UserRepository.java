package com.shut.user.repository;

import com.shut.user.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    /** Of these members, the ids of those whose phone number is confirmed (it is only stored after a code or a contact). */
    @Query("select u.id from User u where u.id in :ids and u.phoneNumber is not null")
    java.util.List<Long> idsWithPhone(@Param("ids") java.util.Collection<Long> ids);

    /** The profile that the Telegram account signs in to; any of a profile's accounts finds it. */
    @Query("select u from User u where u.id = (select a.userId from TelegramAccount a where a.telegramId = :telegramId)")
    Optional<User> findByTelegramId(@Param("telegramId") Long telegramId);

    Optional<User> findByPhoneNumber(String phoneNumber);

    Optional<User> findByTelegramUsernameIgnoreCase(String telegramUsername);

    /**
     * Accounts whose name, Telegram username or phone contains the text, newest first.
     *
     * @param pattern lower case, already wrapped in {@code %}
     */
    @Query("""
            select u from User u
            where lower(concat(coalesce(u.firstName, ''), ' ', coalesce(u.lastName, ''))) like :pattern
               or lower(coalesce(u.telegramUsername, '')) like :pattern
               or coalesce(u.phoneNumber, '') like :pattern
            order by u.id desc
            """)
    Page<User> search(@Param("pattern") String pattern, Pageable pageable);
}
