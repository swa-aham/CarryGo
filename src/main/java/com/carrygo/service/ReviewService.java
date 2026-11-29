package com.carrygo.service;

import com.carrygo.dto.ApiDtos.ReviewRequest;
import com.carrygo.dto.ApiDtos.ReviewResponse;
import com.carrygo.entity.Delivery;
import com.carrygo.entity.Review;
import com.carrygo.entity.User;
import com.carrygo.enums.DeliveryStatus;
import com.carrygo.exception.ApiException;
import com.carrygo.mapper.ApiMapper;
import com.carrygo.repository.DeliveryRepository;
import com.carrygo.repository.ReviewRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class ReviewService {
    private final ReviewRepository reviews;
    private final DeliveryRepository deliveries;
    private final CurrentUserService currentUser;

    public ReviewService(ReviewRepository reviews, DeliveryRepository deliveries, CurrentUserService currentUser) {
        this.reviews = reviews;
        this.deliveries = deliveries;
        this.currentUser = currentUser;
    }

    @Transactional
    public ReviewResponse create(Long deliveryId, ReviewRequest request) {
        Delivery delivery = deliveries.findById(deliveryId).orElseThrow(() -> ApiException.notFound("Delivery not found"));
        if (delivery.getStatus() != DeliveryStatus.DELIVERED) throw ApiException.conflict("Reviews are available after delivery is complete");
        User reviewer = currentUser.require();
        User sender = delivery.getPackageRequest().getSender();
        User traveler = delivery.getOffer().getTrip().getTraveler();
        User reviewee;
        if (reviewer.getId().equals(sender.getId())) reviewee = traveler;
        else if (reviewer.getId().equals(traveler.getId())) reviewee = sender;
        else throw ApiException.forbidden("Only delivery participants can submit a review");
        if (reviews.existsByDeliveryIdAndReviewerId(deliveryId, reviewer.getId())) {
            throw ApiException.conflict("You have already reviewed this delivery");
        }
        Review review = new Review();
        review.setDelivery(delivery);
        review.setReviewer(reviewer);
        review.setReviewee(reviewee);
        review.setRating(request.rating());
        review.setComment(request.comment());
        return ApiMapper.review(reviews.save(review));
    }

    @Transactional(readOnly = true)
    public List<ReviewResponse> forDelivery(Long deliveryId) {
        Delivery delivery = deliveries.findById(deliveryId).orElseThrow(() -> ApiException.notFound("Delivery not found"));
        User actor = currentUser.require();
        if (!actor.getId().equals(delivery.getPackageRequest().getSender().getId()) &&
                !actor.getId().equals(delivery.getOffer().getTrip().getTraveler().getId())) {
            throw ApiException.forbidden("You are not a participant in this delivery");
        }
        return reviews.findByDeliveryIdOrderByCreatedAtAsc(deliveryId).stream().map(ApiMapper::review).toList();
    }
}
