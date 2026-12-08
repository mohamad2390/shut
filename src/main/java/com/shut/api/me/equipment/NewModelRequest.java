package com.shut.api.me.equipment;

/**
 * A product to find or add: the type and the brand are each an existing catalog id or a new name, plus the model name.
 * The same model name under another brand or type is another product.
 */
public record NewModelRequest(Long typeId, String typeName, Long brandId, String brandName, String modelName) {
}
