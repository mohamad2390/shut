package com.shut.telegram.business;

import com.shut.telegram.config.TelegramBotEnabled;
import com.shut.telegram.messaging.Screen;
import com.shut.user.entity.RoleCodes;
import com.shut.user.entity.User;
import com.shut.user.service.RoleService;
import com.shut.venue.VenueService;
import org.springframework.stereotype.Component;

/** Builds the business menu for a member, with a check mark on each category they already work in. */
@Component
@TelegramBotEnabled
public class BusinessMenu {

    private final RoleService roles;
    private final VenueService venues;

    BusinessMenu(RoleService roles, VenueService venues) {
        this.roles = roles;
        this.venues = venues;
    }

    public Screen home(User user) {
        return BusinessScreens.home(new BusinessScreens.Held(user.hasRole(RoleCodes.PROVIDER), venueOwner(user),
                user.hasRole(RoleCodes.STUDIO_OWNER), user.hasRole(RoleCodes.EQUIPMENT_RENTER)));
    }

    /** Venues can also be created on the web, so owning one counts as the role even if it was never granted. */
    private boolean venueOwner(User user) {
        boolean owns = !venues.ownedBy(user.getId()).isEmpty();
        if (owns && !user.hasRole(RoleCodes.VENUE_OWNER)) {
            roles.grant(user, RoleCodes.VENUE_OWNER);
        }
        return owns || user.hasRole(RoleCodes.VENUE_OWNER);
    }
}
