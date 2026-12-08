package com.shut.api.me.venue;

/** Where the venue is, in degrees. Both null removes the pin. */
public record LocationRequest(Double latitude, Double longitude) {
}
