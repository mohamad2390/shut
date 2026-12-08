package com.shut.user.repository;

import com.shut.user.entity.TelegramAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TelegramAccountRepository extends JpaRepository<TelegramAccount, Long> {

    /** The account that most recently reported this username; a released username may still be on an old row. */
    Optional<TelegramAccount> findFirstByUsernameIgnoreCaseOrderByUpdatedAtDesc(String username);
}
