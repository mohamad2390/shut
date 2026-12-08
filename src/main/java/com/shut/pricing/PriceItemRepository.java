package com.shut.pricing;

import org.springframework.data.jpa.repository.JpaRepository;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PriceItemRepository extends JpaRepository<PriceItem, Long> {

    /** The lowest price on each of these members' menus. */
    @Query("select p.userId as userId, min(p.amount) as amount from PriceItem p "
            + "where p.userId in :userIds group by p.userId")
    List<LowestRow> lowestOf(@Param("userIds") Collection<Long> userIds);

    interface LowestRow {
        Long getUserId();

        long getAmount();
    }

    long countByUserId(Long userId);

    List<PriceItem> findByUserIdOrderByCreatedAtAscIdAsc(Long userId);

    Optional<PriceItem> findByIdAndUserId(Long id, Long userId);
}
