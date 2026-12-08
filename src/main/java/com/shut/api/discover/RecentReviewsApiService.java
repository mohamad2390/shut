package com.shut.api.discover;

import com.shut.profile.repository.ProfessionalProfileRepository;
import com.shut.review.Review;
import com.shut.review.ReviewRepository;
import com.shut.user.entity.User;
import com.shut.user.repository.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The newest comments about specialists who are still on the site. */
@Service
public class RecentReviewsApiService {

    static final int MAX = 12;
    private static final String ANONYMOUS = "یک عضو";

    private final ReviewRepository reviews;
    private final ProfessionalProfileRepository profiles;
    private final UserRepository users;

    public RecentReviewsApiService(ReviewRepository reviews, ProfessionalProfileRepository profiles,
                                   UserRepository users) {
        this.reviews = reviews;
        this.profiles = profiles;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public List<RecentReviewResponse> recent(int limit) {
        int size = Math.max(1, Math.min(limit, MAX));
        List<Review> found = reviews.recentWithComment(PageRequest.of(0, size));
        List<Long> providerIds = found.stream().map(Review::getProviderId).distinct().toList();
        Map<Long, String> providers = new HashMap<>();
        profiles.publicNamesOf(providerIds).forEach(row -> providers.put(row.getUserId(), row.getDisplayName()));
        Map<Long, String> reviewers = new HashMap<>();
        for (User user : users.findAllById(found.stream().map(Review::getReviewerId).distinct().toList())) {
            reviewers.put(user.getId(), user.getFirstName() == null ? ANONYMOUS : user.getFirstName());
        }
        // A comment about a member who is blocked or unnamed is not shown.
        return found.stream()
                .filter(review -> providers.containsKey(review.getProviderId()))
                .map(review -> new RecentReviewResponse(review.getProviderId(), providers.get(review.getProviderId()),
                        reviewers.getOrDefault(review.getReviewerId(), ANONYMOUS), review.getRating(),
                        review.getComment()))
                .toList();
    }
}
