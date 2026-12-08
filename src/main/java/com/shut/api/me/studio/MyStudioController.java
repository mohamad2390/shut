package com.shut.api.me.studio;

import com.shut.api.me.MemberAccess;
import com.shut.common.web.ApiPaths;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** The signed-in member's own studio. Sample work and deleting the studio are only possible in the bot. */
@RestController
@RequestMapping(ApiPaths.Me.BASE)
public class MyStudioController {

    private static final String AUTH = "Authorization";

    private final MemberAccess access;
    private final MyStudioApiService studio;

    public MyStudioController(MemberAccess access, MyStudioApiService studio) {
        this.access = access;
        this.studio = studio;
    }

    @GetMapping(ApiPaths.Me.STUDIO)
    public MyStudioDetails get(@RequestHeader(value = AUTH, required = false) String authorization) {
        return studio.get(access.userId(authorization));
    }

    @PostMapping(ApiPaths.Me.STUDIO)
    @ResponseStatus(HttpStatus.CREATED)
    public MyStudioDetails create(@RequestHeader(value = AUTH, required = false) String authorization,
                                  @RequestBody CreateStudioRequest request) {
        return studio.create(access.userId(authorization), request);
    }

    @PutMapping(ApiPaths.Me.STUDIO)
    public MyStudioDetails update(@RequestHeader(value = AUTH, required = false) String authorization,
                                  @RequestBody UpdateStudioRequest request) {
        return studio.update(access.userId(authorization), request);
    }

    @GetMapping(ApiPaths.Me.STUDIO_SERVICES)
    public List<ServiceOptionResponse> services(
            @RequestHeader(value = AUTH, required = false) String authorization) {
        access.userId(authorization);
        return studio.services();
    }

    @PostMapping(ApiPaths.Me.STUDIO_OFFERINGS)
    @ResponseStatus(HttpStatus.CREATED)
    public MyStudioDetails addOffering(@RequestHeader(value = AUTH, required = false) String authorization,
                                       @RequestBody OfferingRequest request) {
        return studio.addOffering(access.userId(authorization), request);
    }

    @DeleteMapping(ApiPaths.Me.STUDIO_OFFERING)
    public MyStudioDetails removeOffering(@RequestHeader(value = AUTH, required = false) String authorization,
                                          @PathVariable Long id) {
        return studio.removeOffering(access.userId(authorization), id);
    }

    @PostMapping(ApiPaths.Me.STUDIO_PEOPLE)
    @ResponseStatus(HttpStatus.CREATED)
    public MyStudioDetails invite(@RequestHeader(value = AUTH, required = false) String authorization,
                                  @RequestBody InviteRequest request) {
        return studio.invite(access.userId(authorization), request);
    }

    @DeleteMapping(ApiPaths.Me.STUDIO_PERSON)
    public MyStudioDetails removePerson(@RequestHeader(value = AUTH, required = false) String authorization,
                                        @PathVariable Long userId) {
        return studio.removePerson(access.userId(authorization), userId);
    }
}
