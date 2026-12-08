package com.shut.auth;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.Optional;

public interface TelegramLoginRequestRepository extends JpaRepository<TelegramLoginRequest, Long> {

    Optional<TelegramLoginRequest> findByTokenHash(String tokenHash);

    long countByCreatedAtAfter(OffsetDateTime since);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from TelegramLoginRequest r where r.createdAt < :cutoff")
    int deleteCreatedBefore(@Param("cutoff") OffsetDateTime cutoff);
}
