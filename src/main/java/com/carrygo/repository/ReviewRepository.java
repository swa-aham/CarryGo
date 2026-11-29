package com.carrygo.repository;

import com.carrygo.entity.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ReviewRepository extends JpaRepository<Review, Long> {
    List<Review> findByRevieweeIdOrderByCreatedAtDesc(Long revieweeId);
    boolean existsByDeliveryIdAndReviewerId(Long deliveryId, Long reviewerId);
    List<Review> findByDeliveryIdOrderByCreatedAtAsc(Long deliveryId);
}
