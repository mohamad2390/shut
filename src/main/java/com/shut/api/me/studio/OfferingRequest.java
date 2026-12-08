package com.shut.api.me.studio;

import java.util.List;

/** A package: a title, the catalog services it includes (ids) and an optional price (null = «با تماس»). */
public record OfferingRequest(String title, List<Long> serviceIds, Long price) {
}
