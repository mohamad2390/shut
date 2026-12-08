package com.shut.api.discover;

/** One photo on the portfolio wall, with who took it and what they ask for. */
public record FeedItemResponse(Long id, Long providerId, String providerName, String category, String categoryLabel,
                               String caption, Long startingPrice) {
}
