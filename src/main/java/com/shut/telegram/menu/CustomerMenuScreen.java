package com.shut.telegram.menu;

import com.shut.telegram.browse.BrowseCallbacks;
import com.shut.telegram.market.MarketCallbacks;
import com.shut.telegram.messaging.KeyboardBuilder;
import com.shut.telegram.messaging.Screen;
import com.shut.telegram.model.InlineKeyboardButton;
import com.shut.telegram.project.ProjectCallbacks;
import com.shut.telegram.rental.RentalCallbacks;
import com.shut.telegram.studio.StudioCallbacks;
import com.shut.telegram.venue.VenueCallbacks;

/** The menu of an ordinary customer: only the public features. */
public final class CustomerMenuScreen {

    private CustomerMenuScreen() {
    }

    public static Screen build(String intro) {
        return new Screen(intro + "\n\nیکی از بخش‌ها رو انتخاب کن.",
                new KeyboardBuilder()
                        .row(InlineKeyboardButton.callback("🔎 جستجوی متخصص", BrowseCallbacks.START))
                        .row(InlineKeyboardButton.callback("📋 ایجاد پروژه مناقصه‌ای", ProjectCallbacks.HOME))
                        .row(InlineKeyboardButton.callback("📍 مکان‌های عکاسی", VenueCallbacks.HOME))
                        .row(InlineKeyboardButton.callback("🏢 جستجوی استودیو", StudioCallbacks.HOME))
                        .row(InlineKeyboardButton.callback("🎒 اجارهٔ تجهیزات", RentalCallbacks.HOME))
                        .row(InlineKeyboardButton.callback("🛒 بازار تجهیزات", MarketCallbacks.HOME))
                        .row(InlineKeyboardButton.callback("🔁 تغییر نوع ورود", MenuCallbacks.SWITCH))
                        .build());
    }
}
