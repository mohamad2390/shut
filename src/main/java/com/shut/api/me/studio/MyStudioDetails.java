package com.shut.api.me.studio;

import com.shut.api.studio.StudioOfferingResponse;

import java.util.List;

/**
 * The member's studio. {@code listed}: others can see it. {@code missing} names what is still needed to be listed:
 * MANAGER, PHONE, CITY, ADDRESS, OFFERING. Sample work can only be added in the bot.
 */
public record MyStudioDetails(Long id, String name, String managerName, String phone, String city, String address,
                              String description, boolean active, boolean listed, List<String> missing,
                              List<StudioOfferingResponse> offerings, long mediaCount, List<Person> people,
                              List<Person> pending, int maxOfferings, int maxPeople) {

    /** A specialist in the list or invited to it. */
    public record Person(Long userId, String name, String telegramUsername) {
    }
}
