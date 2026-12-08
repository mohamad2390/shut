package com.shut.api.provider;

import com.shut.pricing.PriceItemRepository;
import com.shut.project.BidRepository;
import com.shut.showcase.ShowcaseItemRepository;
import com.shut.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Looks up the trust signals of many specialists with one query each, so a list page costs four queries, not forty. */
@Service
public class ProviderTrustService {

    private final UserRepository users;
    private final BidRepository bids;
    private final PriceItemRepository prices;
    private final ShowcaseItemRepository showcase;

    public ProviderTrustService(UserRepository users, BidRepository bids, PriceItemRepository prices,
                                ShowcaseItemRepository showcase) {
        this.users = users;
        this.bids = bids;
        this.prices = prices;
        this.showcase = showcase;
    }

    /** One entry per id; a member with nothing to show gets {@link ProviderTrust#NONE}-like values. */
    @Transactional(readOnly = true)
    public Map<Long, ProviderTrust> of(Collection<Long> userIds) {
        Map<Long, ProviderTrust> result = new HashMap<>();
        if (userIds.isEmpty()) {
            return result;
        }
        Set<Long> verified = new HashSet<>(users.idsWithPhone(userIds));
        Map<Long, Long> accepted = new HashMap<>();
        bids.acceptedCounts(userIds).forEach(row -> accepted.put(row.getUserId(), row.getTotal()));
        Map<Long, Long> lowest = new HashMap<>();
        prices.lowestOf(userIds).forEach(row -> lowest.put(row.getUserId(), row.getAmount()));
        Map<Long, Long> covers = new HashMap<>();
        showcase.coversOf(userIds).forEach(row -> covers.put(row.getUserId(), row.getItemId()));
        for (Long id : userIds) {
            result.put(id, new ProviderTrust(verified.contains(id), accepted.getOrDefault(id, 0L),
                    lowest.get(id), covers.get(id)));
        }
        return result;
    }
}
