package com.shut.api.me.rental;

import java.util.List;

/**
 * The member's rental shop. {@code listed}: customers can see it. {@code missing} names what is still needed:
 * PHONE, CITY, ADDRESS, ITEM (an available item). Photos can only be added in the bot.
 */
public record MyShopDetails(Long id, String name, String phone, String city, String address, String description,
                            boolean active, boolean listed, List<String> missing, List<Item> items, int maxItems) {

    /** An item: a catalog product with the shop's daily price. */
    public record Item(Long id, String title, String typeIcon, String typeName, String description, long dailyPrice,
                       boolean available, long photoCount) {
    }
}
