package com.shut.api.me.studio;

/** A studio the specialist has joined. */
public record MembershipResponse(Long studioId, String studioName, String city, boolean listed) {
}
