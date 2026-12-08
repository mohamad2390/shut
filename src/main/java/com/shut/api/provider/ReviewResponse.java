package com.shut.api.provider;

import java.time.OffsetDateTime;

/** One review of a specialist. {@code comment} is null when only stars were given. */
public record ReviewResponse(String reviewerName, int rating, String comment, OffsetDateTime createdAt) {
}
