package com.carrygo.dto;

import com.carrygo.enums.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.Set;

public final class ApiDtos {
    private ApiDtos() { }

    public record RegisterRequest(@NotBlank @Size(max = 100) String name,
            @NotBlank @Email @Size(max = 150) String email,
            @NotBlank @Size(min = 8, max = 72) String password,
            @Size(max = 20) String phone, RoleName role, Set<RoleName> roles) { }
    public record LoginRequest(@NotBlank @Email String email, @NotBlank String password) { }
    public record ProfileUpdateRequest(@NotBlank @Size(max = 100) String name,
            @Email @Size(max = 150) String email, @Size(max = 20) String phone,
            @Size(max = 2048) String profileImageUrl) { }
    public record TripRequest(@NotBlank @Size(max = 100) String sourceCity,
            @NotBlank @Size(max = 100) String destinationCity, @NotNull @FutureOrPresent LocalDate departureDate,
            @NotNull @DecimalMin(value = "0.01") @Digits(integer = 6, fraction = 2) BigDecimal availableWeightKg,
            @Size(max = 5000) String description) { }
    public record PackageRequestDto(@NotBlank @Size(max = 100) String sourceCity,
            @NotBlank @Size(max = 100) String destinationCity, @NotBlank @Size(max = 5000) String description,
            @NotNull @DecimalMin(value = "0.01") @Digits(integer = 6, fraction = 2) BigDecimal weightKg,
            @NotNull @DecimalMin(value = "0.00") @Digits(integer = 8, fraction = 2) BigDecimal budget,
            @NotNull @FutureOrPresent LocalDate deliveryDeadline) { }
    public record OfferRequest(@NotNull Long tripId, @NotNull @DecimalMin(value = "0.00")
            @Digits(integer = 8, fraction = 2) BigDecimal proposedPrice, @Size(max = 2000) String message) { }
    public record DeliveryStatusRequest(@NotNull DeliveryStatus status, @Size(max = 2000) String notes) { }
    public record ReviewRequest(@NotNull @Min(1) @Max(5) Integer rating, @Size(max = 5000) String comment) { }
    public record UserResponse(Long id, String name, String email, String phone, String profileImageUrl,
            Set<RoleName> roles, LocalDateTime createdAt, Double averageRating, long reviewCount) { }
    public record AuthResponse(String token, String tokenType, long expiresInMs, UserResponse user) { }
    public record TripResponse(Long id, UserResponse traveler, String sourceCity, String destinationCity,
            LocalDate departureDate, BigDecimal availableWeightKg, String description, TripStatus status,
            LocalDateTime createdAt) { }
    public record PackageImageResponse(Long id, String imageUrl, String publicId, String format,
            Long fileSize, Integer displayOrder, LocalDateTime createdAt) { }
    public record PackageResponse(Long id, UserResponse sender, String sourceCity, String destinationCity,
            String description, BigDecimal weightKg, BigDecimal budget, LocalDate deliveryDeadline,
            PackageStatus status, LocalDateTime createdAt, List<PackageImageResponse> images) { }
    public record OfferResponse(Long id, Long tripId, Long packageId, UserResponse traveler,
            BigDecimal proposedPrice, String message, OfferStatus status, LocalDateTime createdAt) { }
    public record DeliveryHistoryResponse(Long id, Long updatedBy, String updatedByName,
            DeliveryStatus status, String notes, LocalDateTime createdAt) { }
    public record DeliveryResponse(Long id, Long offerId, Long packageId, TripResponse trip,
            PackageResponse packageRequest, DeliveryStatus status, LocalDateTime createdAt,
            LocalDateTime updatedAt, List<DeliveryHistoryResponse> history) { }
    public record ReviewResponse(Long id, Long deliveryId, UserResponse reviewer, UserResponse reviewee,
            Integer rating, String comment, LocalDateTime createdAt) { }
    public record MatchResponse(TripResponse trip, PackageResponse packageRequest) { }
    public record MessageResponse(String message) { }
}
