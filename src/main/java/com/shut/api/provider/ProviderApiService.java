package com.shut.api.provider;

import com.shut.api.PageResponse;
import com.shut.browse.ProviderDetails;
import com.shut.browse.ProviderNotFoundException;
import com.shut.browse.ProviderRankingService;
import com.shut.browse.ProviderSearchService;
import com.shut.browse.RankedProvider;
import com.shut.equipment.EquipmentService;
import com.shut.profile.dto.ProfessionalProfileResponse;
import com.shut.review.ReviewService;
import org.springframework.stereotype.Service;

import org.springframework.data.domain.Page;

import java.util.List;
import java.util.Map;

/**
 * The specialists for the web app. It calls the same services the bot uses (ranking, search, reviews, equipment), so a
 * search or a rating gives the same answer in both.
 */
@Service
public class ProviderApiService {

    private final ProviderRankingService ranking;
    private final ProviderSearchService search;
    private final ReviewService reviews;
    private final EquipmentService equipment;
    private final ProviderTrustService trust;

    public ProviderApiService(ProviderRankingService ranking, ProviderSearchService search, ReviewService reviews,
                              EquipmentService equipment, ProviderTrustService trust) {
        this.ranking = ranking;
        this.search = search;
        this.reviews = reviews;
        this.equipment = equipment;
        this.trust = trust;
    }

    /** Specialists matching the query (all if blank), best rated first. */
    public PageResponse<ProviderListItem> list(String query, int page, int size) {
        Page<RankedProvider> ranked = ranking.page(query, page, size);
        Map<Long, ProviderTrust> signals = trust.of(ranked.getContent().stream().map(RankedProvider::userId).toList());
        return PageResponse.of(ranked, provider -> {
            ProviderTrust own = signals.getOrDefault(provider.userId(), ProviderTrust.NONE);
            return new ProviderListItem(provider.userId(), provider.displayName(), provider.city(),
                    new RatingResponse(provider.average(), provider.ratings()), provider.skills(),
                    own.verified(), own.completedProjects(), own.startingPrice(), own.coverItemId());
        });
    }

    /** @throws ProviderNotFoundException if the member does not exist, is inactive or has no display name */
    public ProviderDetailsResponse details(Long userId) {
        ProviderDetails details = search.find(userId).orElseThrow(() -> new ProviderNotFoundException(userId));
        ProfessionalProfileResponse profile = details.profile();
        ProviderTrust own = trust.of(List.of(userId)).getOrDefault(userId, ProviderTrust.NONE);
        List<EquipmentItemResponse> gear = equipment.list(userId).stream()
                .map(item -> new EquipmentItemResponse(item.getModel().getType().getName(),
                        item.getModel().getBrand().getName(), item.getModel().getName()))
                .toList();
        return new ProviderDetailsResponse(profile.userId(), profile.displayName(), profile.headline(), profile.bio(),
                profile.yearsExperience(), profile.baseCity(), profile.baseCountry(), profile.websiteUrl(),
                profile.instagramUsername(), details.telegramUsername(), profile.equipmentDescription(), gear,
                profile.skills(), profile.serviceCities(), profile.collaborators(),
                RatingResponse.of(reviews.summary(userId)), own.verified(), own.completedProjects(),
                own.startingPrice());
    }
}
