package com.shut.api.provider;

/**
 * What a visitor looks at to decide whether to trust a specialist, besides the rating.
 *
 * @param verified          the phone number was confirmed with a code or by Telegram
 * @param completedProjects bids of this specialist that a customer accepted on the project board
 * @param startingPrice     the lowest price on the price menu, in tomans; null without a menu
 * @param coverItemId       the first photo of the portfolio, null without one
 */
public record ProviderTrust(boolean verified, long completedProjects, Long startingPrice, Long coverItemId) {

    public static final ProviderTrust NONE = new ProviderTrust(false, 0, null, null);
}
