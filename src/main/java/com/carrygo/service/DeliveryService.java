package com.carrygo.service;

import com.carrygo.dto.ApiDtos.DeliveryHistoryResponse;
import com.carrygo.dto.ApiDtos.DeliveryResponse;
import com.carrygo.dto.ApiDtos.DeliveryStatusRequest;
import com.carrygo.entity.Delivery;
import com.carrygo.entity.DeliveryStatusHistory;
import com.carrygo.entity.PackageRequest;
import com.carrygo.enums.DeliveryStatus;
import com.carrygo.enums.PackageStatus;
import com.carrygo.exception.ApiException;
import com.carrygo.mapper.ApiMapper;
import com.carrygo.repository.DeliveryRepository;
import com.carrygo.repository.DeliveryStatusHistoryRepository;
import com.carrygo.repository.PackageImageRepository;
import com.carrygo.repository.TripRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.ArrayList;
import java.util.List;

@Service
public class DeliveryService {
    private final DeliveryRepository deliveries;
    private final DeliveryStatusHistoryRepository history;
    private final PackageImageRepository images;
    private final TripRepository trips;
    private final CurrentUserService currentUser;

    public DeliveryService(DeliveryRepository deliveries, DeliveryStatusHistoryRepository history,
                           PackageImageRepository images, TripRepository trips, CurrentUserService currentUser) {
        this.deliveries = deliveries;
        this.history = history;
        this.images = images;
        this.trips = trips;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public DeliveryResponse get(Long id) {
        Delivery delivery = requireDelivery(id);
        requireParticipant(delivery);
        return response(delivery);
    }

    @Transactional(readOnly = true)
    public List<DeliveryHistoryResponse> history(Long id) {
        Delivery delivery = requireDelivery(id);
        requireParticipant(delivery);
        return history.findByDeliveryIdOrderByCreatedAtAsc(id).stream().map(ApiMapper::history).toList();
    }

    @Transactional(readOnly = true)
    public List<DeliveryResponse> mine() {
        Long userId = currentUser.require().getId();
        List<Delivery> found = new ArrayList<>(deliveries.findByPackageRequestSenderIdOrderByUpdatedAtDesc(userId));
        deliveries.findByOfferTripTravelerIdOrderByUpdatedAtDesc(userId).stream()
                .filter(d -> found.stream().noneMatch(existing -> existing.getId().equals(d.getId()))).forEach(found::add);
        return found.stream().map(this::response).toList();
    }

    @Transactional
    public DeliveryResponse updateStatus(Long id, DeliveryStatusRequest request) {
        Delivery delivery = deliveries.findByIdForUpdate(id)
                .orElseThrow(() -> ApiException.notFound("Delivery not found"));
        var actor = currentUser.require();
        requireParticipant(delivery, actor.getId());
        DeliveryStatus next = request.status();
        if (next == DeliveryStatus.CANCELLED) throw ApiException.conflict("Accepted deliveries cannot be cancelled");
        boolean sender = delivery.getPackageRequest().getSender().getId().equals(actor.getId());
        boolean traveler = delivery.getOffer().getTrip().getTraveler().getId().equals(actor.getId());
        if ((next == DeliveryStatus.PICKED_UP || next == DeliveryStatus.IN_TRANSIT) && !traveler) {
            throw ApiException.forbidden("Only the traveler can update pickup and transit status");
        }
        if (next == DeliveryStatus.DELIVERED && !sender) {
            throw ApiException.forbidden("Only the sender can confirm delivery");
        }
        if (!isNext(delivery.getStatus(), next)) throw ApiException.conflict("Delivery status must advance one step at a time");
        delivery.setStatus(next);
        if (next == DeliveryStatus.DELIVERED) delivery.getPackageRequest().setStatus(PackageStatus.DELIVERED);
        deliveries.save(delivery);
        DeliveryStatusHistory entry = new DeliveryStatusHistory();
        entry.setDelivery(delivery);
        entry.setUpdatedBy(actor);
        entry.setStatus(next);
        entry.setNotes(request.notes());
        history.save(entry);
        return response(delivery);
    }

    private boolean isNext(DeliveryStatus current, DeliveryStatus next) {
        return (current == DeliveryStatus.ACCEPTED && next == DeliveryStatus.PICKED_UP) ||
                (current == DeliveryStatus.PICKED_UP && next == DeliveryStatus.IN_TRANSIT) ||
                (current == DeliveryStatus.IN_TRANSIT && next == DeliveryStatus.DELIVERED);
    }

    private Delivery requireDelivery(Long id) {
        return deliveries.findById(id).orElseThrow(() -> ApiException.notFound("Delivery not found"));
    }

    private void requireParticipant(Delivery delivery) {
        requireParticipant(delivery, currentUser.require().getId());
    }

    private void requireParticipant(Delivery delivery, Long userId) {
        boolean sender = delivery.getPackageRequest().getSender().getId().equals(userId);
        boolean traveler = delivery.getOffer().getTrip().getTraveler().getId().equals(userId);
        if (!sender && !traveler) throw ApiException.forbidden("You are not a participant in this delivery");
    }

    private DeliveryResponse response(Delivery delivery) {
        List<DeliveryHistoryResponse> events = history.findByDeliveryIdOrderByCreatedAtAsc(delivery.getId()).stream()
                .map(ApiMapper::history).toList();
        PackageRequest packageRequest = delivery.getPackageRequest();
        return new DeliveryResponse(delivery.getId(), delivery.getOffer().getId(), packageRequest.getId(),
                ApiMapper.trip(delivery.getOffer().getTrip()),
                ApiMapper.packageRequest(packageRequest, images.findByPackageRequestIdOrderByDisplayOrderAsc(packageRequest.getId())),
                delivery.getStatus(), delivery.getCreatedAt(), delivery.getUpdatedAt(), events);
    }
}
