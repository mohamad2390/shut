package com.shut.api.discover;

/** A comment a member wrote about a specialist, as shown on the home page. */
public record RecentReviewResponse(Long providerId, String providerName, String reviewerName, int rating,
                                   String comment) {
}
