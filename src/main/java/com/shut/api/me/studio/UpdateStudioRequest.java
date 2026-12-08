package com.shut.api.me.studio;

/** Only the fields that are sent change. An empty description clears it; the other texts cannot be empty. */
public record UpdateStudioRequest(String name, String managerName, String phone, String city, String address,
                                  String description, Boolean active) {
}
