package com.shut.api.provider;

import com.shut.api.BadRequestException;
import com.shut.api.PageResponse;
import com.shut.api.venue.CalendarDayResponse;
import com.shut.browse.ProviderNotFoundException;
import com.shut.browse.ProviderSearchService;
import com.shut.calendar.CalendarService;
import com.shut.review.ReviewService;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** The reviews and the work calendar of a specialist, for their page on the web. */
@Service
public class ProviderExtrasApiService {

    public static final int MAX_CALENDAR_DAYS = 93;
    static final int DEFAULT_CALENDAR_DAYS = 31;

    private final ProviderSearchService search;
    private final ReviewService reviews;
    private final CalendarService dates;

    public ProviderExtrasApiService(ProviderSearchService search, ReviewService reviews, CalendarService dates) {
        this.search = search;
        this.reviews = reviews;
        this.dates = dates;
    }

    /**
     * What other members wrote about the specialist, newest first.
     *
     * @throws ProviderNotFoundException if the member is not a visible specialist
     */
    public PageResponse<ReviewResponse> reviews(Long userId, int page, int size) {
        visible(userId);
        return PageResponse.of(reviews.page(userId, page, size), review -> new ReviewResponse(review.reviewerName(),
                review.rating(), review.comment(), review.createdAt()));
    }

    /**
     * The days the specialist marked between {@code from} and {@code to}, inclusive; by default today and the 30 days
     * after.
     *
     * @throws ProviderNotFoundException if the member is not a visible specialist
     * @throws BadRequestException       if {@code to} is before {@code from} or the range is over 93 days
     */
    public List<CalendarDayResponse> calendar(Long userId, LocalDate from, LocalDate to) {
        visible(userId);
        LocalDate start = from == null ? dates.today() : from;
        LocalDate end = to == null ? start.plusDays(DEFAULT_CALENDAR_DAYS - 1) : to;
        if (end.isBefore(start)) {
            throw new BadRequestException("`to` must not be before `from`");
        }
        if (start.plusDays(MAX_CALENDAR_DAYS).isBefore(end)) {
            throw new BadRequestException("The range can be at most " + MAX_CALENDAR_DAYS + " days");
        }
        return dates.statuses(userId, start, end).entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> new CalendarDayResponse(entry.getKey(), entry.getValue())).toList();
    }

    private void visible(Long userId) {
        search.find(userId).orElseThrow(() -> new ProviderNotFoundException(userId));
    }
}
