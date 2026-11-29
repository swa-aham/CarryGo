package com.carrygo.controller;

import com.carrygo.dto.ApiDtos.ProfileUpdateRequest;
import com.carrygo.dto.ApiDtos.ReviewResponse;
import com.carrygo.dto.ApiDtos.UserResponse;
import com.carrygo.service.ProfileService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

@RestController
@RequestMapping("/api/profiles")
public class ProfileController {
    private final ProfileService profiles;
    public ProfileController(ProfileService profiles) { this.profiles = profiles; }
    @GetMapping("/me")
    public UserResponse me() { return profiles.me(); }
    @PutMapping("/me")
    public UserResponse update(@Valid @RequestBody ProfileUpdateRequest request) { return profiles.update(request); }
    @GetMapping("/{id}")
    public UserResponse get(@PathVariable Long id) { return profiles.get(id); }
    @GetMapping("/{id}/reviews")
    public List<ReviewResponse> reviews(@PathVariable Long id) { return profiles.reviews(id); }
}
