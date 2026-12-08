package com.shut.api.me.rental;

/** Only the fields that are sent change. An empty description clears it. */
public record UpdateItemRequest(Long dailyPrice, Boolean available, String description) {
}
