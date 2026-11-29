package com.carrygo.service;

import com.carrygo.dto.ApiDtos.ProfileUpdateRequest;
import com.carrygo.dto.ApiDtos.ReviewResponse;
import com.carrygo.dto.ApiDtos.UserResponse;
import com.carrygo.entity.User;
import com.carrygo.exception.ApiException;
import com.carrygo.mapper.ApiMapper;
import com.carrygo.repository.ReviewRepository;
import com.carrygo.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class ProfileService {
    private final UserRepository users;
    private final ReviewRepository reviews;
    private final CurrentUserService currentUser;

    public ProfileService(UserRepository users, ReviewRepository reviews, CurrentUserService currentUser) {
        this.users = users;
        this.reviews = reviews;
        this.currentUser = currentUser;
    }

    public UserResponse me() { return profile(currentUser.require()); }

    @Transactional
    public UserResponse update(ProfileUpdateRequest request) {
        User user = currentUser.require();
        if (request.email() != null && !request.email().isBlank()) {
            String email = request.email().trim().toLowerCase();
            if (!email.equalsIgnoreCase(user.getEmail()) && users.existsByEmailIgnoreCase(email)) {
                throw ApiException.conflict("An account with this email already exists");
            }
            user.setEmail(email);
        }
        user.setName(request.name().trim());
        user.setPhone(request.phone());
        user.setProfileImageUrl(request.profileImageUrl());
        return profile(users.save(user));
    }

    public UserResponse get(Long id) {
        User user = users.findById(id).orElseThrow(() -> ApiException.notFound("Profile not found"));
        return profile(user);
    }

    public List<ReviewResponse> reviews(Long id) {
        if (!users.existsById(id)) throw ApiException.notFound("Profile not found");
        return reviews.findByRevieweeIdOrderByCreatedAtDesc(id).stream().map(ApiMapper::review).toList();
    }

    private UserResponse profile(User user) {
        List<com.carrygo.entity.Review> received = reviews.findByRevieweeIdOrderByCreatedAtDesc(user.getId());
        Double average = received.isEmpty() ? null : received.stream().mapToInt(com.carrygo.entity.Review::getRating).average().orElseThrow();
        return new UserResponse(user.getId(), user.getName(), user.getEmail(), user.getPhone(), user.getProfileImageUrl(),
                user.getRoleNames(), user.getCreatedAt(), average, received.size());
    }
}
