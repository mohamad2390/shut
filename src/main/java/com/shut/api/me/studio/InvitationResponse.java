package com.shut.api.me.studio;

/** An invitation to join a studio, waiting for the specialist's answer. {@code id} is what they answer by. */
public record InvitationResponse(Long id, Long studioId, String studioName, String city, String ownerName) {
}
