package com.shut.api.me.rental;

/** A catalog product ({@code modelId}) with a daily price in tomans and an optional note. */
public record AddItemRequest(Long modelId, Long dailyPrice, String description) {
}
