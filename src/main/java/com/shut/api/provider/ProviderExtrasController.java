package com.shut.api.provider;

import com.shut.api.PageResponse;
import com.shut.api.Paging;
import com.shut.api.venue.CalendarDayResponse;
import com.shut.common.web.ApiPaths;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/** Public reviews and work calendar of a specialist. */
@RestController
@RequestMapping(ApiPaths.Providers.BASE)
public class ProviderExtrasController {

    private final ProviderExtrasApiService extras;

    public ProviderExtrasController(ProviderExtrasApiService extras) {
        this.extras = extras;
    }

    @GetMapping(ApiPaths.Providers.REVIEWS)
    public PageResponse<ReviewResponse> reviews(@PathVariable Long id, @RequestParam(defaultValue = "0") int page,
                                                @RequestParam(defaultValue = "0") int size) {
        return extras.reviews(id, Paging.page(page), Paging.size(size));
    }

    /** The marked days in a range of Gregorian dates ({@code yyyy-MM-dd}), at most 93 days; default: the next 31. */
    @GetMapping(ApiPaths.Providers.CALENDAR)
    public List<CalendarDayResponse> calendar(
            @PathVariable Long id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return extras.calendar(id, from, to);
    }
}
