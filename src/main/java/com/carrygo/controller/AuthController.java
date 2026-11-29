package com.carrygo.controller;

import com.carrygo.dto.ApiDtos.AuthResponse;
import com.carrygo.dto.ApiDtos.LoginRequest;
import com.carrygo.dto.ApiDtos.RegisterRequest;
import com.carrygo.service.AuthService;
import com.carrygo.service.ProfileService;
import com.carrygo.dto.ApiDtos.UserResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService auth;
    private final ProfileService profiles;
    public AuthController(AuthService auth, ProfileService profiles) {
        this.auth = auth;
        this.profiles = profiles;
    }
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(auth.register(request));
    }
    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) { return auth.login(request); }

    @org.springframework.web.bind.annotation.GetMapping("/me")
    public UserResponse me() { return profiles.me(); }
}
