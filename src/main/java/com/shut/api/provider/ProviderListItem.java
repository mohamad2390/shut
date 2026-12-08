package com.shut.api.provider;

import java.util.List;

/**
 * One specialist in the list: name, city, rating, up to three skills and what builds trust: a confirmed phone, the
 * number of accepted bids, the starting price and the photo the card shows.
 */
public record ProviderListItem(Long userId, String displayName, String city, RatingResponse rating, List<String> skills,
                               boolean verified, long completedProjects, Long startingPrice, Long coverItemId) {
}
