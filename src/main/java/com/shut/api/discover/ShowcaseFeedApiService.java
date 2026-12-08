package com.shut.api.discover;

import com.shut.api.PageResponse;
import com.shut.pricing.PriceItemRepository;
import com.shut.profile.repository.ProfessionalProfileRepository;
import com.shut.showcase.ShowcaseCategory;
import com.shut.showcase.ShowcaseItem;
import com.shut.showcase.ShowcaseItemRepository;
import com.shut.showcase.ShowcaseMediaType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The portfolio wall: everyone's photos, newest first, with the photographer's name and starting price. */
@Service
public class ShowcaseFeedApiService {

    private final ShowcaseItemRepository items;
    private final ProfessionalProfileRepository profiles;
    private final PriceItemRepository prices;

    public ShowcaseFeedApiService(ShowcaseItemRepository items, ProfessionalProfileRepository profiles,
                                  PriceItemRepository prices) {
        this.items = items;
        this.profiles = profiles;
        this.prices = prices;
    }

    /**
     * @param categoryKey a {@link ShowcaseCategory} name, or null/blank/unknown for every category
     * @param page        counts from 0
     */
    @Transactional(readOnly = true)
    public PageResponse<FeedItemResponse> photos(String categoryKey, int page, int size) {
        PageRequest request = PageRequest.of(Math.max(0, page), size,
                Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
        ShowcaseCategory category = categoryKey == null ? null : ShowcaseCategory.fromKey(categoryKey).orElse(null);
        Page<ShowcaseItem> found = category == null
                ? items.findByMediaType(ShowcaseMediaType.PHOTO, request)
                : items.findByMediaTypeAndCategory(ShowcaseMediaType.PHOTO, category, request);
        List<Long> owners = found.getContent().stream().map(ShowcaseItem::getUserId).distinct().toList();
        Map<Long, String> names = new HashMap<>();
        profiles.publicNamesOf(owners).forEach(row -> names.put(row.getUserId(), row.getDisplayName()));
        Map<Long, Long> lowest = new HashMap<>();
        prices.lowestOf(owners).forEach(row -> lowest.put(row.getUserId(), row.getAmount()));
        // Photos of members who are blocked or have no name are left out, so a page may hold fewer than asked.
        List<FeedItemResponse> shown = found.getContent().stream()
                .filter(item -> names.containsKey(item.getUserId()))
                .map(item -> new FeedItemResponse(item.getId(), item.getUserId(), names.get(item.getUserId()),
                        item.getCategory().name(), item.getCategory().label(), item.getCaption(),
                        lowest.get(item.getUserId())))
                .toList();
        return new PageResponse<>(shown, found.getNumber(), found.getSize(), found.getTotalElements(),
                found.getTotalPages());
    }
}
