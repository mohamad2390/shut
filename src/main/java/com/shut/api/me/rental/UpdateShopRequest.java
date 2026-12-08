package com.shut.api.me.rental;

/** Only the fields that are sent change. An empty description clears it; the other texts cannot be empty. */
public record UpdateShopRequest(String name, String phone, String city, String address, String description,
                                Boolean active) {
}
