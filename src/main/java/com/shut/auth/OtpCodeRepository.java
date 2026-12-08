package com.shut.auth;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.Optional;

public interface OtpCodeRepository extends JpaRepository<OtpCode, Long> {

    Optional<OtpCode> findFirstByPhoneOrderByIdDesc(String phone);

    Optional<OtpCode> findFirstByPhoneAndUsedFalseOrderByIdDesc(String phone);

    long countByPhoneAndCreatedAtAfter(String phone, OffsetDateTime since);

    /** Removes the codes sent before {@code cutoff}; they can no longer be used or count for the rate limit. */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from OtpCode c where c.createdAt < :cutoff")
    int deleteCreatedBefore(@Param("cutoff") OffsetDateTime cutoff);
}
