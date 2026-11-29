package com.carrygo.controller;

import com.carrygo.dto.ApiDtos.ReviewRequest;
import com.carrygo.dto.ApiDtos.ReviewResponse;
import com.carrygo.service.ReviewService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

@RestController
@RequestMapping("/api/deliveries/{deliveryId}/reviews")
public class ReviewController {
    private final ReviewService reviews;
    public ReviewController(ReviewService reviews) { this.reviews = reviews; }
    @GetMapping
    public List<ReviewResponse> forDelivery(@PathVariable Long deliveryId) { return reviews.forDelivery(deliveryId); }
    @PostMapping
    public ResponseEntity<ReviewResponse> create(@PathVariable Long deliveryId, @Valid @RequestBody ReviewRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reviews.create(deliveryId, request));
    }
}
