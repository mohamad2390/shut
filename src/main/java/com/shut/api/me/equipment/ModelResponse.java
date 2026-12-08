package com.shut.api.me.equipment;

/** A catalog product. {@code created} is true when this request added it to the catalog. */
public record ModelResponse(Long id, String title, String typeIcon, String typeName, boolean created) {
}
