package com.carrygo.service;

import com.carrygo.dto.ApiDtos.OfferRequest;
import com.carrygo.dto.ApiDtos.OfferResponse;
import com.carrygo.entity.Delivery;
import com.carrygo.entity.DeliveryStatusHistory;
import com.carrygo.entity.Offer;
import com.carrygo.entity.PackageRequest;
import com.carrygo.entity.Trip;
import com.carrygo.entity.User;
import com.carrygo.enums.DeliveryStatus;
import com.carrygo.enums.OfferStatus;
import com.carrygo.enums.PackageStatus;
import com.carrygo.enums.RoleName;
import com.carrygo.enums.TripStatus;
import com.carrygo.exception.ApiException;
import com.carrygo.mapper.ApiMapper;
import com.carrygo.repository.DeliveryRepository;
import com.carrygo.repository.DeliveryStatusHistoryRepository;
import com.carrygo.repository.OfferRepository;
import com.carrygo.repository.PackageRequestRepository;
import com.carrygo.repository.TripRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.List;

@Service
public class OfferService {
    private final OfferRepository offers;
    private final TripRepository trips;
    private final PackageRequestRepository packages;
    private final DeliveryRepository deliveries;
    private final DeliveryStatusHistoryRepository history;
    private final CurrentUserService currentUser;

    public OfferService(OfferRepository offers, TripRepository trips, PackageRequestRepository packages,
                        DeliveryRepository deliveries, DeliveryStatusHistoryRepository history,
                        CurrentUserService currentUser) {
        this.offers = offers;
        this.trips = trips;
        this.packages = packages;
        this.deliveries = deliveries;
        this.history = history;
        this.currentUser = currentUser;
    }

    @Transactional
    public OfferResponse create(Long packageId, OfferRequest request) {
        User actor = currentUser.requireRole(RoleName.TRAVELER);
        PackageRequest packageRequest = packages.findByIdForUpdate(packageId)
                .orElseThrow(() -> ApiException.notFound("Package request not found"));
        Trip trip = trips.findByIdForUpdate(request.tripId())
                .orElseThrow(() -> ApiException.notFound("Trip not found"));
        if (!trip.getTraveler().getId().equals(actor.getId())) throw ApiException.forbidden("Only the trip owner can make an offer");
        if (packageRequest.getSender().getId().equals(actor.getId())) throw ApiException.forbidden("You cannot offer to deliver your own package");
        if (packageRequest.getStatus() != PackageStatus.OPEN && packageRequest.getStatus() != PackageStatus.OFFER_RECEIVED) {
            throw ApiException.conflict("This package is not accepting offers");
        }
        if (trip.getStatus() != TripStatus.ACTIVE) throw ApiException.conflict("This trip is not accepting offers");
        if (!trip.getSourceCity().equalsIgnoreCase(packageRequest.getSourceCity()) ||
                !trip.getDestinationCity().equalsIgnoreCase(packageRequest.getDestinationCity())) {
            throw ApiException.badRequest("Trip route does not match the package route");
        }
        if (trip.getDepartureDate().isBefore(java.time.LocalDate.now())
                || trip.getDepartureDate().isAfter(packageRequest.getDeliveryDeadline()) ||
                trip.getAvailableWeightKg().compareTo(packageRequest.getWeightKg()) < 0) {
            throw ApiException.badRequest("Trip date or capacity does not match this package");
        }
        if (offers.existsByTripIdAndPackageRequestId(trip.getId(), packageRequest.getId())) {
            throw ApiException.conflict("An offer already exists for this trip and package");
        }
        Offer offer = new Offer();
        offer.setTrip(trip);
        offer.setPackageRequest(packageRequest);
        offer.setProposedPrice(request.proposedPrice());
        offer.setMessage(request.message());
        offer.setStatus(OfferStatus.PENDING);
        packageRequest.setStatus(PackageStatus.OFFER_RECEIVED);
        return ApiMapper.offer(offers.save(offer));
    }

    @Transactional(readOnly = true)
    public List<OfferResponse> forPackage(Long packageId) {
        PackageRequest request = packages.findById(packageId).orElseThrow(() -> ApiException.notFound("Package request not found"));
        currentUser.requireOwner(request.getSender());
        return offers.findByPackageRequestIdOrderByCreatedAtDesc(packageId).stream().map(ApiMapper::offer).toList();
    }

    @Transactional(readOnly = true)
    public List<OfferResponse> mine() {
        return offers.findByTripTravelerIdOrderByCreatedAtDesc(currentUser.require().getId()).stream().map(ApiMapper::offer).toList();
    }

    @Transactional(readOnly = true)
    public List<OfferResponse> received() {
        return offers.findByPackageRequestSenderIdOrderByCreatedAtDesc(currentUser.require().getId())
                .stream().map(ApiMapper::offer).toList();
    }

    @Transactional(readOnly = true)
    public OfferResponse get(Long offerId) {
        Offer offer = offers.findById(offerId).orElseThrow(() -> ApiException.notFound("Offer not found"));
        Long actorId = currentUser.require().getId();
        boolean sender = offer.getPackageRequest().getSender().getId().equals(actorId);
        boolean traveler = offer.getTrip().getTraveler().getId().equals(actorId);
        if (!sender && !traveler) throw ApiException.forbidden("You cannot view this offer");
        return ApiMapper.offer(offer);
    }

    @Transactional
    public OfferResponse withdraw(Long offerId) {
        Long packageId = offers.findPackageIdByOfferId(offerId)
                .orElseThrow(() -> ApiException.notFound("Offer not found"));
        PackageRequest packageRequest = packages.findByIdForUpdate(packageId)
                .orElseThrow(() -> ApiException.notFound("Package request not found"));
        Offer offer = offers.findByIdForUpdate(offerId)
                .orElseThrow(() -> ApiException.notFound("Offer not found"));
        currentUser.requireOwner(offer.getTrip().getTraveler());
        if (offer.getStatus() != OfferStatus.PENDING) throw ApiException.conflict("Only pending offers can be withdrawn");
        offer.setStatus(OfferStatus.WITHDRAWN);
        boolean anotherPending = offers.findByPackageRequestIdOrderByCreatedAtDesc(packageId).stream()
                .anyMatch(other -> !other.getId().equals(offerId) && other.getStatus() == OfferStatus.PENDING);
        if (!anotherPending && packageRequest.getStatus() == PackageStatus.OFFER_RECEIVED) {
            packageRequest.setStatus(PackageStatus.OPEN);
        }
        return ApiMapper.offer(offer);
    }

    @Transactional
    public OfferResponse decide(Long offerId, boolean accept) {
        Long packageId = offers.findPackageIdByOfferId(offerId)
                .orElseThrow(() -> ApiException.notFound("Offer not found"));
        PackageRequest packageRequest = packages.findByIdForUpdate(packageId)
                .orElseThrow(() -> ApiException.notFound("Package request not found"));
        Offer offer = offers.findByIdForUpdate(offerId)
                .orElseThrow(() -> ApiException.notFound("Offer not found"));
        User actor = currentUser.require();
        currentUser.requireOwner(packageRequest.getSender());
        if (!offer.getPackageRequest().getId().equals(packageRequest.getId())) {
            throw ApiException.conflict("Offer package changed while processing");
        }
        if (offer.getStatus() != OfferStatus.PENDING) throw ApiException.conflict("This offer has already been decided");
        if (packageRequest.getStatus() != PackageStatus.OPEN && packageRequest.getStatus() != PackageStatus.OFFER_RECEIVED) {
            throw ApiException.conflict("This package is no longer available");
        }
        if (!accept) {
            offer.setStatus(OfferStatus.REJECTED);
            boolean anotherPending = offers.findByPackageRequestIdOrderByCreatedAtDesc(packageRequest.getId()).stream()
                    .anyMatch(other -> !other.getId().equals(offerId) && other.getStatus() == OfferStatus.PENDING);
            if (!anotherPending) packageRequest.setStatus(PackageStatus.OPEN);
            return ApiMapper.offer(offer);
        }

        Trip trip = trips.findByIdForUpdate(offer.getTrip().getId())
                .orElseThrow(() -> ApiException.notFound("Trip not found"));
        if (trip.getStatus() != TripStatus.ACTIVE || trip.getAvailableWeightKg().compareTo(packageRequest.getWeightKg()) < 0) {
            throw ApiException.conflict("The trip no longer has enough capacity");
        }
        BigDecimal remaining = trip.getAvailableWeightKg().subtract(packageRequest.getWeightKg());
        if (remaining.compareTo(new BigDecimal("0.01")) < 0) {
            trip.setAvailableWeightKg(new BigDecimal("0.01"));
            trip.setStatus(TripStatus.FULL);
        } else {
            trip.setAvailableWeightKg(remaining);
        }
        offer.setStatus(OfferStatus.ACCEPTED);
        for (Offer other : offers.findByPackageRequestIdOrderByCreatedAtDesc(packageRequest.getId())) {
            if (!other.getId().equals(offerId) && other.getStatus() == OfferStatus.PENDING) other.setStatus(OfferStatus.REJECTED);
        }
        Delivery delivery = new Delivery();
        delivery.setOffer(offer);
        delivery.setPackageRequest(packageRequest);
        delivery.setStatus(DeliveryStatus.ACCEPTED);
        delivery = deliveries.save(delivery);
        packageRequest.setStatus(PackageStatus.IN_DELIVERY);
        DeliveryStatusHistory initial = new DeliveryStatusHistory();
        initial.setDelivery(delivery);
        initial.setUpdatedBy(actor);
        initial.setStatus(DeliveryStatus.ACCEPTED);
        initial.setNotes("Offer accepted");
        history.save(initial);
        return ApiMapper.offer(offer);
    }
}
