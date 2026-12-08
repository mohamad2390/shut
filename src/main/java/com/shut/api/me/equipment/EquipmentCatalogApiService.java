package com.shut.api.me.equipment;

import com.shut.api.BadRequestException;
import com.shut.api.NotFoundException;
import com.shut.api.me.ApiText;
import com.shut.equipment.EquipmentBrand;
import com.shut.equipment.EquipmentCatalog;
import com.shut.equipment.EquipmentModel;
import com.shut.equipment.EquipmentType;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * The equipment catalog (type, brand, model) for the web app, with the same add-if-missing rule as the bot: a member
 * who cannot find a product adds it with the same structure.
 */
@Service
public class EquipmentCatalogApiService {

    static final int MAX_NAME = 80;

    private final EquipmentCatalog catalog;

    public EquipmentCatalogApiService(EquipmentCatalog catalog) {
        this.catalog = catalog;
    }

    public List<TypeResponse> types() {
        return catalog.types().stream().map(type -> new TypeResponse(type.getId(), type.getIcon(), type.getName())).toList();
    }

    public List<NameResponse> brands(long typeId) {
        return catalog.brandsFor(typeId).stream().map(brand -> new NameResponse(brand.getId(), brand.getName())).toList();
    }

    public List<NameResponse> models(long typeId, long brandId) {
        return catalog.modelsFor(typeId, brandId).stream()
                .map(model -> new NameResponse(model.getId(), model.getName())).toList();
    }

    /**
     * @throws BadRequestException if a name is empty, too long or has no letters or digits
     * @throws NotFoundException   if a given id is not in the catalog
     */
    public ModelResponse find(Long userId, NewModelRequest request) {
        EquipmentType type = request.typeId() != null
                ? catalog.type(request.typeId()).orElseThrow(() -> new NotFoundException("Unknown type"))
                : resolve(() -> catalog.typeNamed(ApiText.required(request.typeName(), MAX_NAME, "The type"), userId).value());
        EquipmentBrand brand = request.brandId() != null
                ? catalog.brand(request.brandId()).orElseThrow(() -> new NotFoundException("Unknown brand"))
                : resolve(() -> catalog.brandNamed(ApiText.required(request.brandName(), MAX_NAME, "The brand"), userId).value());
        String name = ApiText.required(request.modelName(), MAX_NAME, "The model");
        var resolved = resolve(() -> catalog.modelNamed(type.getId(), brand.getId(), name, userId));
        EquipmentModel model = resolved.value();
        return new ModelResponse(model.getId(), model.displayName(), model.getType().getIcon(),
                model.getType().getName(), resolved.created());
    }

    private static <T> T resolve(java.util.function.Supplier<T> action) {
        try {
            return action.get();
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("A name needs letters or digits");
        }
    }
}
