package com.shut.showcase;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ShowcaseItemRepository extends JpaRepository<ShowcaseItem, Long> {

    /** Photos of everyone, newest first; the sort comes with the pageable. */
    Page<ShowcaseItem> findByMediaType(ShowcaseMediaType mediaType, Pageable pageable);

    Page<ShowcaseItem> findByMediaTypeAndCategory(ShowcaseMediaType mediaType, ShowcaseCategory category,
                                                   Pageable pageable);

    /** The oldest photo of each of these members, which is what their card shows. */
    @Query("select i.userId as userId, min(i.id) as itemId from ShowcaseItem i "
            + "where i.userId in :userIds and i.mediaType = com.shut.showcase.ShowcaseMediaType.PHOTO "
            + "group by i.userId")
    List<CoverRow> coversOf(@Param("userIds") Collection<Long> userIds);

    interface CoverRow {
        Long getUserId();

        Long getItemId();
    }

    long countByUserIdAndCategory(Long userId, ShowcaseCategory category);

    boolean existsByUserIdAndFileUniqueId(Long userId, String fileUniqueId);

    Page<ShowcaseItem> findByUserIdAndCategory(Long userId, ShowcaseCategory category, Pageable pageable);

    Optional<ShowcaseItem> findByIdAndUserId(Long id, Long userId);

    @Query("select i.category as category, count(i) as total from ShowcaseItem i "
            + "where i.userId = :userId group by i.category")
    List<CategoryCount> countByCategory(@Param("userId") Long userId);
}
