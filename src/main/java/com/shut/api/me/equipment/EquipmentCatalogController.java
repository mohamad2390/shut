package com.shut.api.me.equipment;

import com.shut.api.me.MemberAccess;
import com.shut.common.web.ApiPaths;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** The equipment catalog for signed-in members: pick a type, a brand and a model, or add what is missing. */
@RestController
@RequestMapping(ApiPaths.Me.BASE)
public class EquipmentCatalogController {

    private static final String AUTH = "Authorization";

    private final MemberAccess access;
    private final EquipmentCatalogApiService catalog;

    public EquipmentCatalogController(MemberAccess access, EquipmentCatalogApiService catalog) {
        this.access = access;
        this.catalog = catalog;
    }

    @GetMapping(ApiPaths.Me.EQUIPMENT_TYPES)
    public List<TypeResponse> types(@RequestHeader(value = AUTH, required = false) String authorization) {
        access.userId(authorization);
        return catalog.types();
    }

    /** The most used brands of the type first, at most 24. */
    @GetMapping(ApiPaths.Me.EQUIPMENT_BRANDS)
    public List<NameResponse> brands(@RequestHeader(value = AUTH, required = false) String authorization,
                                     @PathVariable long typeId) {
        access.userId(authorization);
        return catalog.brands(typeId);
    }

    @GetMapping(ApiPaths.Me.EQUIPMENT_MODELS)
    public List<NameResponse> models(@RequestHeader(value = AUTH, required = false) String authorization,
                                     @PathVariable long typeId, @PathVariable long brandId) {
        access.userId(authorization);
        return catalog.models(typeId, brandId);
    }

    /** Finds the product, or adds it to the catalog when it does not exist yet. */
    @PostMapping(ApiPaths.Me.EQUIPMENT_NEW_MODEL)
    @ResponseStatus(HttpStatus.CREATED)
    public ModelResponse findOrAdd(@RequestHeader(value = AUTH, required = false) String authorization,
                                   @RequestBody NewModelRequest request) {
        return catalog.find(access.userId(authorization), request);
    }
}
