package com.shut.api.studio;

import com.shut.common.web.ApiPaths;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** The studios a specialist is listed in, for the "member of" line on their page. */
@RestController
@RequestMapping(ApiPaths.Providers.BASE)
public class ProviderStudiosController {

    private final StudioApiService studios;

    public ProviderStudiosController(StudioApiService studios) {
        this.studios = studios;
    }

    @GetMapping(ApiPaths.Providers.STUDIOS)
    public List<StudioRefResponse> studios(@PathVariable Long id) {
        return studios.studiosOf(id);
    }
}
