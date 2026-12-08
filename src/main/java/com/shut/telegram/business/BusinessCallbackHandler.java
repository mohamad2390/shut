package com.shut.telegram.business;

import com.shut.telegram.account.TelegramAccountResolver;
import com.shut.telegram.client.TelegramApiClient;
import com.shut.telegram.config.TelegramBotEnabled;
import com.shut.telegram.conversation.ConversationService;
import com.shut.telegram.handler.CallbackContext;
import com.shut.telegram.handler.CallbackHandler;
import com.shut.telegram.membership.MembershipGate;
import com.shut.telegram.menu.MenuMode;
import com.shut.telegram.menu.MenuModes;
import com.shut.telegram.messaging.BotMessenger;
import com.shut.telegram.messaging.Screen;
import com.shut.user.entity.RoleCodes;
import com.shut.user.entity.User;
import com.shut.user.service.RoleService;
import com.shut.venue.VenueService;
import org.springframework.stereotype.Component;

/** Handles the business menu: entering it remembers the business mode, and the venue entry. */
@Component
@TelegramBotEnabled
class BusinessCallbackHandler extends CallbackHandler {

    private final BotMessenger messenger;
    private final ConversationService conversations;
    private final TelegramAccountResolver accounts;
    private final MenuModes modes;
    private final BusinessMenu menu;
    private final RoleService roles;
    private final VenueService venues;

    BusinessCallbackHandler(TelegramApiClient telegram, MembershipGate membershipGate, BotMessenger messenger,
                            ConversationService conversations, TelegramAccountResolver accounts,
                            RoleService roles, VenueService venues, MenuModes modes, BusinessMenu menu) {
        super(telegram, membershipGate);
        this.messenger = messenger;
        this.conversations = conversations;
        this.accounts = accounts;
        this.modes = modes;
        this.menu = menu;
        this.roles = roles;
        this.venues = venues;
    }

    @Override
    protected String prefix() {
        return BusinessCallbacks.PREFIX;
    }

    @Override
    protected void onCallback(CallbackContext context) {
        conversations.clear(context.user().id());
        User user = accounts.resolve(context.user());
        Screen screen = switch (context.arg(0)) {
            case "home" -> home(user, context.user().id());
            case "venue" -> venue(user);
            default -> null;
        };
        if (screen != null) {
            messenger.show(context.chatId(), context.messageId(), screen);
        }
    }

    private Screen home(User user, long telegramId) {
        modes.choose(telegramId, MenuMode.BUSINESS);
        return menu.home(user);
    }

    private Screen venue(User user) {
        roles.grant(user, RoleCodes.VENUE_OWNER);
        return BusinessScreens.venue(!venues.ownedBy(user.getId()).isEmpty());
    }
}
