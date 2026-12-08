package com.shut.api.discover;

import com.shut.common.web.ApiPaths;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Public, read-only: the newest comments about specialists. */
@RestController
@RequestMapping(ApiPaths.Reviews.BASE)
public class RecentReviewsController {

    private final RecentReviewsApiService reviews;

    public RecentReviewsController(RecentReviewsApiService reviews) {
        this.reviews = reviews;
    }

    @GetMapping(ApiPaths.Reviews.RECENT)
    public List<RecentReviewResponse> recent(@RequestParam(defaultValue = "6") int limit) {
        return reviews.recent(limit);
    }
}
