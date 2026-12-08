package com.shut.api.discover;

import com.shut.api.PageResponse;
import com.shut.api.Paging;
import com.shut.common.web.ApiPaths;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Public, read-only portfolio wall. {@code category} is optional (for example PHOTOGRAPHY). */
@RestController
@RequestMapping(ApiPaths.ShowcaseFeed.BASE)
public class ShowcaseFeedController {

    private final ShowcaseFeedApiService feed;

    public ShowcaseFeedController(ShowcaseFeedApiService feed) {
        this.feed = feed;
    }

    @GetMapping
    public PageResponse<FeedItemResponse> photos(@RequestParam(required = false) String category,
                                                 @RequestParam(defaultValue = "0") int page,
                                                 @RequestParam(defaultValue = "0") int size) {
        return feed.photos(category, Paging.page(page), Paging.size(size));
    }
}
