package com.shut.api.me.rental;

import com.shut.api.me.MemberAccess;
import com.shut.common.web.ApiPaths;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The signed-in member's own rental shop. Photos are only possible in the bot. */
@RestController
@RequestMapping(ApiPaths.Me.BASE)
public class MyRentalController {

    private static final String AUTH = "Authorization";

    private final MemberAccess access;
    private final MyRentalApiService rental;

    public MyRentalController(MemberAccess access, MyRentalApiService rental) {
        this.access = access;
        this.rental = rental;
    }

    @GetMapping(ApiPaths.Me.RENTAL)
    public MyShopDetails get(@RequestHeader(value = AUTH, required = false) String authorization) {
        return rental.get(access.userId(authorization));
    }

    @PostMapping(ApiPaths.Me.RENTAL)
    @ResponseStatus(HttpStatus.CREATED)
    public MyShopDetails create(@RequestHeader(value = AUTH, required = false) String authorization,
                                @RequestBody CreateShopRequest request) {
        return rental.create(access.userId(authorization), request);
    }

    @PutMapping(ApiPaths.Me.RENTAL)
    public MyShopDetails update(@RequestHeader(value = AUTH, required = false) String authorization,
                                @RequestBody UpdateShopRequest request) {
        return rental.update(access.userId(authorization), request);
    }

    @PostMapping(ApiPaths.Me.RENTAL_ITEMS)
    @ResponseStatus(HttpStatus.CREATED)
    public MyShopDetails addItem(@RequestHeader(value = AUTH, required = false) String authorization,
                                 @RequestBody AddItemRequest request) {
        return rental.addItem(access.userId(authorization), request);
    }

    @PutMapping(ApiPaths.Me.RENTAL_ITEM)
    public MyShopDetails updateItem(@RequestHeader(value = AUTH, required = false) String authorization,
                                    @PathVariable Long id, @RequestBody UpdateItemRequest request) {
        return rental.updateItem(access.userId(authorization), id, request);
    }

    @DeleteMapping(ApiPaths.Me.RENTAL_ITEM)
    public MyShopDetails removeItem(@RequestHeader(value = AUTH, required = false) String authorization,
                                    @PathVariable Long id) {
        return rental.removeItem(access.userId(authorization), id);
    }
}
