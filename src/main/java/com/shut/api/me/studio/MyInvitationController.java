package com.shut.api.me.studio;

import com.shut.api.me.MemberAccess;
import com.shut.common.web.ApiPaths;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** The signed-in specialist's studio invitations and the studios they have joined. */
@RestController
@RequestMapping(ApiPaths.Me.BASE)
public class MyInvitationController {

    private static final String AUTH = "Authorization";

    private final MemberAccess access;
    private final MyInvitationApiService invitations;

    public MyInvitationController(MemberAccess access, MyInvitationApiService invitations) {
        this.access = access;
        this.invitations = invitations;
    }

    @GetMapping(ApiPaths.Me.STUDIO_INVITATIONS)
    public List<InvitationResponse> list(@RequestHeader(value = AUTH, required = false) String authorization) {
        return invitations.invitations(access.userId(authorization));
    }

    @PutMapping(ApiPaths.Me.STUDIO_INVITATION)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void answer(@RequestHeader(value = AUTH, required = false) String authorization, @PathVariable Long id,
                       @RequestBody InvitationAnswerRequest request) {
        invitations.answer(access.userId(authorization), id, request.accept());
    }

    @GetMapping(ApiPaths.Me.STUDIO_MEMBERSHIPS)
    public List<MembershipResponse> memberships(
            @RequestHeader(value = AUTH, required = false) String authorization) {
        return invitations.memberships(access.userId(authorization));
    }

    @DeleteMapping(ApiPaths.Me.STUDIO_MEMBERSHIP)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void leave(@RequestHeader(value = AUTH, required = false) String authorization,
                      @PathVariable Long studioId) {
        invitations.leave(access.userId(authorization), studioId);
    }
}
