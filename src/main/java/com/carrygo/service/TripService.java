package com.carrygo.service;

import com.carrygo.dto.ApiDtos.MatchResponse;
import com.carrygo.dto.ApiDtos.PackageResponse;
import com.carrygo.dto.ApiDtos.TripRequest;
import com.carrygo.dto.ApiDtos.TripResponse;
import com.carrygo.entity.PackageRequest;
import com.carrygo.entity.Trip;
import com.carrygo.enums.PackageStatus;
import com.carrygo.enums.RoleName;
import com.carrygo.enums.TripStatus;
import com.carrygo.exception.ApiException;
import com.carrygo.mapper.ApiMapper;
import com.carrygo.repository.PackageImageRepository;
import com.carrygo.repository.PackageRequestRepository;
import com.carrygo.repository.TripRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class TripService {
    private final TripRepository trips;
    private final PackageRequestRepository packages;
    private final PackageImageRepository images;
    private final CurrentUserService currentUser;

    public TripService(TripRepository trips, PackageRequestRepository packages,
                       PackageImageRepository images, CurrentUserService currentUser) {
        this.trips = trips;
        this.packages = packages;
        this.images = images;
        this.currentUser = currentUser;
    }

    @Transactional
    public TripResponse create(TripRequest request) {
        Trip trip = new Trip();
        trip.setTraveler(currentUser.requireRole(RoleName.TRAVELER));
        apply(trip, request);
        trip.setStatus(TripStatus.ACTIVE);
        return ApiMapper.trip(trips.save(trip));
    }

    @Transactional
    public TripResponse update(Long id, TripRequest request) {
        Trip trip = trips.findByIdForUpdate(id).orElseThrow(() -> ApiException.notFound("Trip not found"));
        currentUser.requireOwner(trip.getTraveler());
        if (trip.getStatus() != TripStatus.ACTIVE) throw ApiException.conflict("Only active trips can be edited");
        apply(trip, request);
        return ApiMapper.trip(trips.save(trip));
    }

    @Transactional(readOnly = true)
    public TripResponse get(Long id) { return ApiMapper.trip(requireTrip(id)); }

    @Transactional(readOnly = true)
    public Page<TripResponse> list(String source, String destination, LocalDate from, Pageable pageable) {
        LocalDate start = from == null ? LocalDate.now() : from;
        String normalizedSource = normalize(source);
        String normalizedDestination = normalize(destination);
        Specification<Trip> filters = (root, query, criteria) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(criteria.equal(root.get("status"), TripStatus.ACTIVE));
            predicates.add(criteria.greaterThanOrEqualTo(root.get("departureDate"), start));
            if (normalizedSource != null) {
                predicates.add(criteria.equal(criteria.lower(root.get("sourceCity")),
                        normalizedSource.toLowerCase(Locale.ROOT)));
            }
            if (normalizedDestination != null) {
                predicates.add(criteria.equal(criteria.lower(root.get("destinationCity")),
                        normalizedDestination.toLowerCase(Locale.ROOT)));
            }
            return criteria.and(predicates.toArray(Predicate[]::new));
        };
        return trips.findAll(filters, pageable).map(ApiMapper::trip);
    }

    @Transactional(readOnly = true)
    public Page<TripResponse> mine(Pageable pageable) {
        return trips.findByTravelerIdOrderByDepartureDateAsc(currentUser.require().getId(), pageable)
                .map(ApiMapper::trip);
    }

    @Transactional
    public TripResponse cancel(Long id) {
        Trip trip = trips.findByIdForUpdate(id).orElseThrow(() -> ApiException.notFound("Trip not found"));
        currentUser.requireOwner(trip.getTraveler());
        if (trip.getStatus() != TripStatus.ACTIVE) throw ApiException.conflict("Only active trips can be cancelled");
        trip.setStatus(TripStatus.CANCELLED);
        return ApiMapper.trip(trips.save(trip));
    }

    @Transactional(readOnly = true)
    public List<MatchResponse> matches(Long tripId) {
        Trip trip = requireTrip(tripId);
        if (trip.getStatus() != TripStatus.ACTIVE || trip.getDepartureDate().isBefore(LocalDate.now())) return List.of();
        return packages.findMatches(List.of(PackageStatus.OPEN, PackageStatus.OFFER_RECEIVED), trip.getDepartureDate(),
                        trip.getSourceCity(), trip.getDestinationCity()).stream()
                .filter(p -> p.getWeightKg().compareTo(trip.getAvailableWeightKg()) <= 0)
                .map(p -> new MatchResponse(ApiMapper.trip(trip), packageResponse(p))).toList();
    }

    Trip requireTrip(Long id) {
        return trips.findById(id).orElseThrow(() -> ApiException.notFound("Trip not found"));
    }

    private PackageResponse packageResponse(PackageRequest request) {
        return ApiMapper.packageRequest(request, images.findByPackageRequestIdOrderByDisplayOrderAsc(request.getId()));
    }

    private void apply(Trip trip, TripRequest request) {
        trip.setSourceCity(request.sourceCity().trim());
        trip.setDestinationCity(request.destinationCity().trim());
        trip.setDepartureDate(request.departureDate());
        trip.setAvailableWeightKg(request.availableWeightKg());
        trip.setDescription(request.description());
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
