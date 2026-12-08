package com.shut.api.me.studio;

import com.shut.api.NotFoundException;
import com.shut.studio.Studio;
import com.shut.studio.StudioMember;
import com.shut.studio.StudioMemberService;
import com.shut.studio.StudioService;
import com.shut.telegram.studio.StudioNotifier;
import com.shut.user.entity.User;
import com.shut.user.service.UserService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.util.List;

/** A specialist's side of the studio people list: invitations to answer and studios to leave. */
@Service
public class MyInvitationApiService {

    private final StudioService studios;
    private final StudioMemberService members;
    private final UserService users;
    private final ObjectProvider<StudioNotifier> notifier;

    public MyInvitationApiService(StudioService studios, StudioMemberService members, UserService users,
                                  ObjectProvider<StudioNotifier> notifier) {
        this.studios = studios;
        this.members = members;
        this.users = users;
        this.notifier = notifier;
    }

    public List<InvitationResponse> invitations(Long userId) {
        return members.invitationsFor(userId).stream().flatMap(member -> studios.find(member.getStudioId())
                .map(studio -> new InvitationResponse(member.getId(), studio.getId(), studio.getName(),
                        studio.getCity(), ownerName(studio))).stream()).toList();
    }

    /**
     * Accepts or declines; the owner is told through the bot.
     *
     * @throws NotFoundException if the invitation is not theirs or already answered
     */
    public void answer(Long userId, Long invitationId, boolean accept) {
        StudioMember member = members.respond(invitationId, userId, accept)
                .orElseThrow(() -> new NotFoundException("Invitation not found: " + invitationId));
        studios.find(member.getStudioId()).ifPresent(studio -> {
            StudioNotifier bot = notifier.getIfAvailable();
            if (bot != null) {
                bot.answered(studio, userId, accept);
            }
        });
    }

    public List<MembershipResponse> memberships(Long userId) {
        return members.membershipsOf(userId).stream().flatMap(member -> studios.find(member.getStudioId())
                .map(studio -> new MembershipResponse(studio.getId(), studio.getName(), studio.getCity(),
                        studios.isListed(studio))).stream()).toList();
    }

    /** @throws NotFoundException if they are not in that studio */
    public void leave(Long userId, Long studioId) {
        if (!members.leave(studioId, userId)) {
            throw new NotFoundException("You are not in that studio");
        }
    }

    private String ownerName(Studio studio) {
        User owner = users.findById(studio.getOwnerId());
        String name = ((owner.getFirstName() == null ? "" : owner.getFirstName()) + " "
                + (owner.getLastName() == null ? "" : owner.getLastName())).trim();
        return name.isEmpty() ? null : name;
    }
}
