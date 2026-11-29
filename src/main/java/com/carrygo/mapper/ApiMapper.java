package com.carrygo.mapper;

import com.carrygo.dto.ApiDtos.*;
import com.carrygo.entity.*;
import java.util.List;

public final class ApiMapper {
    private ApiMapper() { }

    public static UserResponse user(User user) {
        return new UserResponse(user.getId(), user.getName(), user.getEmail(), user.getPhone(),
                user.getProfileImageUrl(), user.getRoleNames(), user.getCreatedAt(), null, 0);
    }

    public static TripResponse trip(Trip trip) {
        return new TripResponse(trip.getId(), user(trip.getTraveler()), trip.getSourceCity(), trip.getDestinationCity(),
                trip.getDepartureDate(), trip.getAvailableWeightKg(), trip.getDescription(), trip.getStatus(), trip.getCreatedAt());
    }

    public static PackageImageResponse image(PackageImage image) {
        return new PackageImageResponse(image.getId(), image.getImageUrl(), image.getPublicId(), image.getFormat(),
                image.getFileSize(), image.getDisplayOrder(), image.getCreatedAt());
    }

    public static PackageResponse packageRequest(PackageRequest request, List<PackageImage> images) {
        return new PackageResponse(request.getId(), user(request.getSender()), request.getSourceCity(),
                request.getDestinationCity(), request.getDescription(), request.getWeightKg(), request.getBudget(),
                request.getDeliveryDeadline(), request.getStatus(), request.getCreatedAt(),
                images.stream().map(ApiMapper::image).toList());
    }

    public static OfferResponse offer(Offer offer) {
        return new OfferResponse(offer.getId(), offer.getTrip().getId(), offer.getPackageRequest().getId(),
                user(offer.getTrip().getTraveler()), offer.getProposedPrice(), offer.getMessage(),
                offer.getStatus(), offer.getCreatedAt());
    }

    public static DeliveryHistoryResponse history(DeliveryStatusHistory history) {
        return new DeliveryHistoryResponse(history.getId(), history.getUpdatedBy().getId(),
                history.getUpdatedBy().getName(), history.getStatus(), history.getNotes(), history.getCreatedAt());
    }

    public static ReviewResponse review(Review review) {
        return new ReviewResponse(review.getId(), review.getDelivery().getId(), user(review.getReviewer()),
                user(review.getReviewee()), review.getRating(), review.getComment(), review.getCreatedAt());
    }
}
