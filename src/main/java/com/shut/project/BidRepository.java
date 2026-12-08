package com.shut.project;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface BidRepository extends JpaRepository<Bid, Long> {

    /** How many bids of each of these members the customers accepted. */
    @Query("select b.bidderId as userId, count(b) as total from Bid b "
            + "where b.bidderId in :userIds and b.status = com.shut.project.BidStatus.ACCEPTED group by b.bidderId")
    List<AcceptedRow> acceptedCounts(@Param("userIds") Collection<Long> userIds);

    interface AcceptedRow {
        Long getUserId();

        long getTotal();
    }

    Optional<Bid> findByProjectIdAndBidderId(Long projectId, Long bidderId);

    Page<Bid> findByProjectId(Long projectId, Pageable pageable);

    List<Bid> findAllByProjectId(Long projectId);

    long countByProjectId(Long projectId);

    Page<Bid> findByBidderId(Long bidderId, Pageable pageable);
}
