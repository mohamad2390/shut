package com.shut.api.me.studio;

import com.shut.api.BadRequestException;
import com.shut.api.ConflictException;
import com.shut.api.NotFoundException;
import com.shut.api.me.ApiText;
import com.shut.api.studio.StudioOfferingResponse;
import com.shut.pricing.PricingService;
import com.shut.studio.Studio;
import com.shut.studio.StudioMember;
import com.shut.studio.StudioMemberService;
import com.shut.studio.StudioOffering;
import com.shut.studio.StudioService;
import com.shut.telegram.studio.StudioNotifier;
import com.shut.user.entity.User;
import com.shut.user.service.UserService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/**
 * A studio owner's own studio for the web app, under the bot's rules: details, packages built from the service
 * catalog, and the people list. Sample work and deleting the studio are only possible in the Telegram bot.
 */
@Service
public class MyStudioApiService {

    private final StudioService studios;
    private final StudioMemberService members;
    private final UserService users;
    private final ObjectProvider<StudioNotifier> notifier;

    public MyStudioApiService(StudioService studios, StudioMemberService members, UserService users,
                              ObjectProvider<StudioNotifier> notifier) {
        this.studios = studios;
        this.members = members;
        this.users = users;
        this.notifier = notifier;
    }

    /** @throws NotFoundException if the member has no studio yet */
    public MyStudioDetails get(Long ownerId) {
        return details(owned(ownerId));
    }

    /** @throws ConflictException if the member already has a studio */
    public MyStudioDetails create(Long ownerId, CreateStudioRequest request) {
        String name = ApiText.required(request.name(), 120, "The name");
        Studio studio = studios.create(users.findById(ownerId), name)
                .orElseThrow(() -> new ConflictException("STUDIO_EXISTS", "You already have a studio"));
        return details(studio);
    }

    /** @throws BadRequestException if a value is not valid; then nothing is changed */
    public MyStudioDetails update(Long ownerId, UpdateStudioRequest request) {
        owned(ownerId);
        String name = request.name() == null ? null : ApiText.required(request.name(), 120, "The name");
        String manager = request.managerName() == null ? null : ApiText.required(request.managerName(), 100, "The manager");
        String phone = request.phone() == null ? null : ApiText.mobile(request.phone());
        String city = request.city() == null ? null : ApiText.required(request.city(), 100, "The city");
        String address = request.address() == null ? null : ApiText.required(request.address(), 300, "The address");
        String description = ApiText.optional(request.description(), 2000, "The description");
        Studio studio = studios.update(ownerId, found -> {
            if (name != null) found.setName(name);
            if (manager != null) found.setManagerName(manager);
            if (phone != null) found.setPhone(phone);
            if (city != null) found.setCity(city);
            if (address != null) found.setAddress(address);
            if (request.description() != null) found.setDescription(description);
            if (request.active() != null) found.setActive(request.active());
        }).orElseThrow(() -> new NotFoundException("You have no studio yet"));
        return details(studio);
    }

    /** The catalog services a package can include. */
    public List<ServiceOptionResponse> services() {
        return studios.selectableServices().stream()
                .map(service -> new ServiceOptionResponse(service.getId(), service.getIcon(), service.getName()))
                .toList();
    }

    /**
     * @throws BadRequestException if the title, price or services are not valid
     * @throws ConflictException   if the studio already has the maximum number of packages
     */
    public MyStudioDetails addOffering(Long ownerId, OfferingRequest request) {
        Studio studio = owned(ownerId);
        String title = ApiText.required(request.title(), 120, "The title");
        Long price = request.price();
        if (price != null && (price <= 0 || price > PricingService.MAX_AMOUNT)) {
            throw new BadRequestException("The price is not valid");
        }
        if (request.serviceIds() == null || request.serviceIds().isEmpty()) {
            throw new BadRequestException("Choose at least one service");
        }
        if (studios.offeringCount(studio.getId()) >= StudioService.MAX_OFFERINGS) {
            throw new ConflictException("OFFERING_LIMIT_REACHED",
                    "A studio can have at most " + StudioService.MAX_OFFERINGS + " packages");
        }
        studios.addOffering(ownerId, title, new LinkedHashSet<>(request.serviceIds()), price)
                .orElseThrow(() -> new BadRequestException("None of the chosen services exists"));
        return details(studio);
    }

    /** @throws NotFoundException if the package is not the member's */
    public MyStudioDetails removeOffering(Long ownerId, Long offeringId) {
        Studio studio = owned(ownerId);
        if (!studios.removeOffering(ownerId, offeringId)) {
            throw new NotFoundException("Package not found: " + offeringId);
        }
        return details(studio);
    }

    /**
     * Invites a registered specialist; they join once they accept (in the bot).
     *
     * @throws NotFoundException if nobody matches; ConflictException for the other refusals
     */
    public MyStudioDetails invite(Long ownerId, InviteRequest request) {
        Studio studio = owned(ownerId);
        var invitation = members.invite(studio, request.query());
        switch (invitation.result()) {
            case INVITED -> {
                StudioNotifier bot = notifier.getIfAvailable();
                if (bot != null) {
                    bot.invited(studio, invitation.member());
                }
            }
            case NOT_FOUND -> throw new NotFoundException("Nobody is registered with that number or username");
            default -> throw new ConflictException(invitation.result().name(), switch (invitation.result()) {
                case NOT_SPECIALIST -> "They have no specialist profile";
                case SELF -> "You cannot invite yourself";
                case ALREADY_IN -> "They are already in the list";
                case ALREADY_INVITED -> "They are already invited";
                default -> "The list is full";
            });
        }
        return details(studio);
    }

    /** Takes a person or a pending invitation off the list. @throws NotFoundException if they are not on it */
    public MyStudioDetails removePerson(Long ownerId, Long userId) {
        Studio studio = owned(ownerId);
        if (!members.remove(studio, userId)) {
            throw new NotFoundException("They are not in the list");
        }
        return details(studio);
    }

    private Studio owned(Long ownerId) {
        return studios.ownedBy(ownerId).orElseThrow(() -> new NotFoundException("You have no studio yet"));
    }

    private MyStudioDetails details(Studio studio) {
        Long id = studio.getId();
        List<StudioOffering> offerings = studios.offerings(id);
        Map<Long, String> labels = studios.serviceLabels(offerings);
        List<String> missing = new ArrayList<>();
        if (studio.getManagerName() == null) missing.add("MANAGER");
        if (studio.getPhone() == null) missing.add("PHONE");
        if (studio.getCity() == null) missing.add("CITY");
        if (studio.getAddress() == null) missing.add("ADDRESS");
        if (offerings.isEmpty()) missing.add("OFFERING");
        return new MyStudioDetails(id, studio.getName(), studio.getManagerName(), studio.getPhone(), studio.getCity(),
                studio.getAddress(), studio.getDescription(), studio.isActive(), studios.isListed(studio), missing,
                offerings.stream().map(offering -> new StudioOfferingResponse(offering.getId(), offering.getTitle(),
                        offering.getServiceIds().stream().sorted()
                                .map(serviceId -> labels.getOrDefault(serviceId, "")).filter(label -> !label.isEmpty())
                                .toList(), offering.getPrice())).toList(),
                studios.mediaCount(id), people(members.people(id)), people(members.pending(id)),
                StudioService.MAX_OFFERINGS, StudioMemberService.MAX_PEOPLE);
    }

    private List<MyStudioDetails.Person> people(List<StudioMember> list) {
        return list.stream().map(member -> {
            User user = users.findById(member.getUserId());
            String name = ((user.getFirstName() == null ? "" : user.getFirstName()) + " "
                    + (user.getLastName() == null ? "" : user.getLastName())).trim();
            return new MyStudioDetails.Person(user.getId(), name.isEmpty() ? "یک متخصص" : name,
                    user.getTelegramUsername());
        }).toList();
    }
}
