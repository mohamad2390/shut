package com.shut.api.me.rental;

import com.shut.api.BadRequestException;
import com.shut.api.ConflictException;
import com.shut.api.NotFoundException;
import com.shut.api.me.ApiText;
import com.shut.pricing.PricingService;
import com.shut.rental.RentalItem;
import com.shut.rental.RentalService;
import com.shut.rental.RentalShop;
import com.shut.user.service.UserService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * A rental shop owner's own shop for the web app, under the bot's rules: details and items picked from the equipment
 * catalog. Photos are only possible in the Telegram bot, so an item that has photos is also removed there.
 */
@Service
public class MyRentalApiService {

    static final int MAX_DESCRIPTION = 500;

    private final RentalService rental;
    private final UserService users;

    public MyRentalApiService(RentalService rental, UserService users) {
        this.rental = rental;
        this.users = users;
    }

    /** @throws NotFoundException if the member has no shop yet */
    public MyShopDetails get(Long ownerId) {
        return details(owned(ownerId));
    }

    /** @throws ConflictException if the member already has a shop */
    public MyShopDetails create(Long ownerId, CreateShopRequest request) {
        String name = ApiText.required(request.name(), 120, "The name");
        RentalShop shop = rental.create(users.findById(ownerId), name)
                .orElseThrow(() -> new ConflictException("SHOP_EXISTS", "You already have a shop"));
        return details(shop);
    }

    /** @throws BadRequestException if a value is not valid; then nothing is changed */
    public MyShopDetails update(Long ownerId, UpdateShopRequest request) {
        owned(ownerId);
        String name = request.name() == null ? null : ApiText.required(request.name(), 120, "The name");
        String phone = request.phone() == null ? null : ApiText.mobile(request.phone());
        String city = request.city() == null ? null : ApiText.required(request.city(), 100, "The city");
        String address = request.address() == null ? null : ApiText.required(request.address(), 300, "The address");
        String description = ApiText.optional(request.description(), 2000, "The description");
        RentalShop shop = rental.update(ownerId, found -> {
            if (name != null) found.setName(name);
            if (phone != null) found.setPhone(phone);
            if (city != null) found.setCity(city);
            if (address != null) found.setAddress(address);
            if (request.description() != null) found.setDescription(description);
            if (request.active() != null) found.setActive(request.active());
        }).orElseThrow(() -> new NotFoundException("You have no shop yet"));
        return details(shop);
    }

    /**
     * @throws BadRequestException if the price is not valid or the product is not in the catalog
     * @throws ConflictException   if the product is already listed or the shop is full
     */
    public MyShopDetails addItem(Long ownerId, AddItemRequest request) {
        RentalShop shop = owned(ownerId);
        long price = price(request.dailyPrice());
        String description = ApiText.optional(request.description(), MAX_DESCRIPTION, "The description");
        if (request.modelId() == null) {
            throw new BadRequestException("Choose a product from the catalog");
        }
        switch (rental.checkCanAddItem(ownerId, request.modelId())) {
            case NO_PRODUCT -> throw new BadRequestException("That product is not in the catalog");
            case ALREADY_LISTED -> throw new ConflictException("ITEM_ALREADY_LISTED", "This product is already in your shop");
            case LIMIT_REACHED -> throw new ConflictException("ITEM_LIMIT_REACHED",
                    "A shop can have at most " + RentalService.MAX_ITEMS + " items");
            case NO_SHOP -> throw new NotFoundException("You have no shop yet");
            case OK -> { }
        }
        rental.addItem(ownerId, request.modelId(), description, price)
                .orElseThrow(() -> new ConflictException("ITEM_NOT_ADDED", "The item could not be added"));
        return details(shop);
    }

    /** @throws NotFoundException if the item is not in the member's shop */
    public MyShopDetails updateItem(Long ownerId, Long itemId, UpdateItemRequest request) {
        RentalShop shop = owned(ownerId);
        Long price = request.dailyPrice() == null ? null : price(request.dailyPrice());
        String description = ApiText.optional(request.description(), MAX_DESCRIPTION, "The description");
        rental.updateItem(ownerId, itemId, item -> {
            if (price != null) item.setDailyPrice(price);
            if (request.available() != null) item.setAvailable(request.available());
            if (request.description() != null) item.setDescription(description);
        }).orElseThrow(() -> new NotFoundException("Item not found: " + itemId));
        return details(shop);
    }

    /**
     * @throws NotFoundException if the item is not in the member's shop
     * @throws ConflictException if it has photos; those are removed in the bot
     */
    public MyShopDetails removeItem(Long ownerId, Long itemId) {
        RentalShop shop = owned(ownerId);
        RentalItem item = rental.ownedItem(ownerId, itemId)
                .orElseThrow(() -> new NotFoundException("Item not found: " + itemId));
        if (rental.photoCount(item.getId()) > 0) {
            throw new ConflictException("ITEM_HAS_PHOTOS", "Remove this item in the Telegram bot, it has photos");
        }
        rental.removeItem(ownerId, itemId);
        return details(shop);
    }

    private static long price(Long amount) {
        if (amount == null || amount <= 0 || amount > PricingService.MAX_AMOUNT) {
            throw new BadRequestException("The price is not valid");
        }
        return amount;
    }

    private RentalShop owned(Long ownerId) {
        return rental.ownedBy(ownerId).orElseThrow(() -> new NotFoundException("You have no shop yet"));
    }

    private MyShopDetails details(RentalShop shop) {
        List<RentalItem> items = rental.items(shop.getId());
        List<String> missing = new ArrayList<>();
        if (shop.getPhone() == null) missing.add("PHONE");
        if (shop.getCity() == null) missing.add("CITY");
        if (shop.getAddress() == null) missing.add("ADDRESS");
        if (items.stream().noneMatch(RentalItem::isAvailable)) missing.add("ITEM");
        return new MyShopDetails(shop.getId(), shop.getName(), shop.getPhone(), shop.getCity(), shop.getAddress(),
                shop.getDescription(), shop.isActive(), rental.isListed(shop), missing,
                items.stream().map(item -> new MyShopDetails.Item(item.getId(), item.getTitle(),
                        item.getModel().getType().getIcon(), item.getModel().getType().getName(),
                        item.getDescription(), item.getDailyPrice(), item.isAvailable(),
                        rental.photoCount(item.getId()))).toList(),
                RentalService.MAX_ITEMS);
    }
}
