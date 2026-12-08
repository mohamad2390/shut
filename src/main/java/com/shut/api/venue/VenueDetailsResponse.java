package com.shut.api.venue;

import java.util.List;

/**
 * A venue's page. {@code ownerTelegramUsername} and {@code phone} are null when the owner gave none; so are
 * {@code latitude} and {@code longitude} when the owner has not pinned the venue on the map.
 */
public record VenueDetailsResponse(
        Long id,
        String name,
        LabelResponse type,
        String city,
        String address,
        String description,
        String amenities,
        String phone,
        String ownerTelegramUsername,
        List<VenuePriceResponse> prices,
        List<VenuePhotoResponse> photos,
        Double latitude,
        Double longitude
) {
}
